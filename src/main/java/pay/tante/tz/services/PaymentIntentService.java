package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import pay.tante.tz.enums.PaymentIntentStatus;
import pay.tante.tz.enums.PaymentTransactionStatus;
import pay.tante.tz.enums.VirtualAccountEntryType;
import pay.tante.tz.exceptions.InsufficientBalanceException;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.models.dtos.requests.CreateGenericPaymentIntentDTO;
import pay.tante.tz.models.dtos.requests.VirtualAccountTransactionDTO;
import pay.tante.tz.models.dtos.responses.PaymentIntentDetailsDTO;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.repositories.PaymentIntentRepository;
import pay.tante.tz.repositories.PaymentTransactionRepository;
import pay.tante.tz.repositories.VirtualAccountRepository;
import pay.tante.tz.utilities.Utility;


@Service
public class PaymentIntentService {

  /**
   * Constants
   */
  private static final Logger LOGGER = LoggerFactory.getLogger(PaymentIntentService.class);
  private static final String NOT_FOUND = " not found.";

  /**
   * Variables
   */
  private final PaymentTransactionRepository paymentTransactionRepository;
  private final PaymentIntentRepository paymentIntentRepository;
  private final VirtualAccountRepository virtualAccountRepository;
  private final VirtualAccountEntryService virtualAccountEntryService;
  private final String tantePayUiBaseUrl;

  public PaymentIntentService(
    PaymentTransactionRepository paymentTransactionRepository, @Value("${tante.pay.ui.base.url}")
    String tantePayUiBaseUrl,
    PaymentIntentRepository paymentIntentRepository,
    VirtualAccountRepository virtualAccountRepository,
    VirtualAccountEntryService virtualAccountEntryService
  )
  {
    this.paymentTransactionRepository = paymentTransactionRepository;
    this.tantePayUiBaseUrl = tantePayUiBaseUrl;
    this.paymentIntentRepository = paymentIntentRepository;
    this.virtualAccountRepository = virtualAccountRepository;
    this.virtualAccountEntryService = virtualAccountEntryService;
  }

  @Scheduled(fixedDelayString = "${payment.intent.processing.interval.in.ms}")
  @Transactional
  public void processPendingIntents()
  {
    List<PaymentIntent> paymentIntents = paymentIntentRepository.findByStatus(PaymentIntentStatus.PENDING);

    for (PaymentIntent intent : paymentIntents)
    {
      try
      {
        LocalDateTime now = LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE));

        // Check if intent has expired
        if (now.isAfter(intent.getExpiresAt()))
        {
          LOGGER.info("Payment intent {} has expired, marking as EXPIRED", intent.getId());
          intent.setStatus(PaymentIntentStatus.EXPIRED);
          paymentIntentRepository.save(intent);
        }

      }
      catch (Exception e)
      {
        LOGGER.error("Error processing payment intent {}", intent.getId(), e);
      }
    }
  }

  @Transactional
  public PaymentIntentDetailsDTO createPaymentIntent(CreateGenericPaymentIntentDTO request)
  {
    PaymentIntent pendingIntent = paymentIntentRepository
      .findByServiceReferenceNumber(request.serviceReferenceNumber())
      .orElse(null);

    if (pendingIntent != null)
    {
      return toDetails(pendingIntent);
    }

    PaymentIntent intent = new PaymentIntent();
    intent.setUserAccountId(request.userAccountId());
    intent.setService(request.service());
    intent.setServiceReferenceNumber(request.serviceReferenceNumber());
    intent.setAmount(request.amount());
    intent.setCurrency(request.currency());
    intent.setCallbackUrl(request.callbackUrl());
    intent.setPaymentLink(generatePaymentLink(request.serviceReferenceNumber()));
    intent.setStatus(PaymentIntentStatus.PENDING);
    intent.setCreatedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    intent.setExpiresAt(intent.getCreatedAt().plusMinutes(request.expiryMinutes()));
    intent = paymentIntentRepository.save(intent);
    return toDetails(intent);
  }

  @Transactional
  public PaymentIntentDetailsDTO payWithVirtualAccount(String serviceReferenceNumber)
  {
    PaymentIntent intent = findIntentByServiceReferenceNumber(serviceReferenceNumber);
    
    // Check if already paid
    if (intent.getStatus() == PaymentIntentStatus.PAID)
    {
      throw new TantePayException("Payment intent " + serviceReferenceNumber + " is already paid");
    }
    
    // Check if expired
    if (LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)).isAfter(intent.getExpiresAt()))
    {
      throw new TantePayException("Payment intent " + serviceReferenceNumber + " has expired");
    }
    
    // Check for already pending/processing payment
    boolean hasPendingPayment = paymentTransactionRepository
      .findByPaymentIntentAndStatusNot(intent, PaymentTransactionStatus.FAILED)
      .stream()
      .anyMatch(txn -> txn.getStatus() == PaymentTransactionStatus.PROCESSING);
    
    if (hasPendingPayment)
    {
      throw new TantePayException("Payment is already in progress for intent " + serviceReferenceNumber);
    }

    Long userAccountId = intent.getUserAccountId();

    VirtualAccount account = virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for user ID " + userAccountId + NOT_FOUND));

    VirtualAccountTransactionDTO transaction = new VirtualAccountTransactionDTO(
      intent.getAmount(),
      intent.getCurrency(),
      VirtualAccountEntryType.PAYOUT
    );

    debit(account.getId(), intent.getId(), transaction);

    intent.setPaidAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    intent.setStatus(PaymentIntentStatus.PAID);
    intent = paymentIntentRepository.save(intent);

    return toDetails(intent);
  }

  @Transactional
  public void debit(Long id, Long paymentIntentId, VirtualAccountTransactionDTO request)
  {
    Utility.validateAmount(request.amount());

    VirtualAccount account = virtualAccountRepository.findByIdForUpdate(id)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account with ID " + id + NOT_FOUND));

    if (!account.isActive())
    {
      throw new TantePayException("This virtual account is not active.");
    }

    if (account.getBalance().compareTo(request.amount()) < 0)
    {
      throw new InsufficientBalanceException("Insufficient virtual account balance. Please top up before proceeding.");
    }

    account.setBalance(account.getBalance().subtract(request.amount()));
    account = virtualAccountRepository.save(account);
    virtualAccountEntryService.recordEntry(account, Utility.resolveType(request.type()), request.amount().negate(), paymentIntentId);
  }

  private void notifyCallingService(PaymentIntent intent)
  {
    if (StringUtils.hasText(intent.getCallbackUrl()))
    {
      PaymentIntentDetailsDTO details = toDetails(intent);
      try
      {
        String callbackUrl = intent.getCallbackUrl();
        // Add http:// if no scheme is present
        if (!callbackUrl.startsWith("http://") && !callbackUrl.startsWith("https://"))
        {
          callbackUrl = "http://" + callbackUrl;
        }
        
        RestClient.create()
          .post()
          .uri(callbackUrl)
          .body(details)
          .retrieve()
          .toBodilessEntity();
      }
      catch (Exception ex)
      {
        throw new TantePayException(ex.getMessage());
      }
    }
    else
    {
      throw new TantePayException("No callback URL provided for payment intent " + intent.getServiceReferenceNumber());
    }
  }

  /**
   * Scheduled job to notify calling services about paid intents
   * Searches for paid intents that haven't been notified yet and sends them a notification
   */
  @Scheduled(fixedDelayString = "${payment.intent.notification.interval.in.ms:5000}")
  @Transactional
  public void notifyPaidIntents()
  {
    List<PaymentIntent> unnotifiedPaidIntents = paymentIntentRepository
      .findByStatusAndIsInitiatorServiceNotified(PaymentIntentStatus.PAID, false);

    for (PaymentIntent intent : unnotifiedPaidIntents)
    {
      try
      {
        LOGGER.info("Notifying calling service for paid intent {}", intent.getServiceReferenceNumber());
        notifyCallingService(intent);
        intent.setInitiatorServiceNotified(true);
        paymentIntentRepository.save(intent);
        LOGGER.info("Successfully notified calling service for intent {}", intent.getServiceReferenceNumber());
      }
      catch (Exception e)
      {
        throw new TantePayException("Error notifying calling service for intent " + intent.getServiceReferenceNumber()+ ": " + e.getMessage());
      }
    }
  }

  public PaymentIntentDetailsDTO getIntent(String serviceReferenceNumber) {
    PaymentIntent intent = findIntentByServiceReferenceNumber(serviceReferenceNumber);
    return toDetails(intent);
  }

  public PaymentIntent findIntentByServiceReferenceNumber(String serviceReferenceNumber)
  {
    return paymentIntentRepository.findByServiceReferenceNumber(serviceReferenceNumber)
      .orElseThrow(() -> new ResourceNotFoundException("Payment intent " + serviceReferenceNumber + NOT_FOUND));
  }

  private PaymentIntentDetailsDTO toDetails(PaymentIntent intent)
  {
    return new PaymentIntentDetailsDTO(
      intent.getId(),
      intent.getUserAccountId(),
      intent.getService(),
      intent.getServiceReferenceNumber(),
      intent.getAmount(),
      intent.getCurrency(),
      intent.getCallbackUrl(),
      intent.getPaymentLink(),
      intent.getStatus(),
      intent.getCreatedAt(),
      intent.getExpiresAt(),
      intent.getPaidAt(),
      intent.getRefundedAt()
    );
  }

  private String generatePaymentLink(String serviceReferenceNumber)
  {
    return tantePayUiBaseUrl + "/"+  serviceReferenceNumber+"/checkout";
  }
}
