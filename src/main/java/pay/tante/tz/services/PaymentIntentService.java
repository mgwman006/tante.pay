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

import pay.tante.tz.enums.*;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.models.dtos.requests.CreateGenericPaymentIntentDTO;
import pay.tante.tz.models.dtos.responses.PaymentIntentDetailsDTO;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.repositories.PaymentIntentRepository;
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
  private final PaymentIntentRepository paymentIntentRepository;
  private final VirtualAccountRepository virtualAccountRepository;
  private final VirtualAccountEntryService virtualAccountEntryService;
  private final String tantePayUiBaseUrl;

  public PaymentIntentService(
    @Value("${tante.pay.ui.base.url}")
    String tantePayUiBaseUrl,
    PaymentIntentRepository paymentIntentRepository,
    VirtualAccountRepository virtualAccountRepository,
    VirtualAccountEntryService virtualAccountEntryService
  )
  {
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

  public void refund(String serviceReferenceNumber, Long tenantId, String reason)
  {
    PaymentIntent intent = findIntentByServiceReferenceNumber(serviceReferenceNumber);

    if (intent.getStatus() != PaymentIntentStatus.PAID)
    {
      throw new TantePayException("Payment intent " + serviceReferenceNumber + " is not paid and cannot be refunded.");
    }

    if (intent.getStatus() == PaymentIntentStatus.REFUNDED)
    {
      throw new TantePayException("Payment intent " + serviceReferenceNumber + " has already been refunded.");
    }

    VirtualAccount virtualAccount = virtualAccountRepository.findByTenantId(tenantId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for tenant " + tenantId + NOT_FOUND));


    // Add the amount to the virtual account
    virtualAccount.setBalance(virtualAccount.getBalance().add(intent.getAmount()));
    virtualAccountRepository.save(virtualAccount);

    // Record the refund entry
    virtualAccountEntryService.recordEntry(
      virtualAccount,
      VirtualAccountEntryType.CREDIT,
      intent.getAmount(),
      intent.getId(),
      reason
    );

    PaymentTransaction transaction = new PaymentTransaction();
    transaction.setReference("REFUND-" + intent.getServiceReferenceNumber());
    transaction.setProviderTransactionId("REFUND-" + intent.getServiceReferenceNumber());
    transaction.setProvider(PaymentProviderType.VIRTUAL_ACCOUNT);
    transaction.setChannel(PaymentTransactionChannel.VIRTUAL_ACCOUNT);
    transaction.setAmount(intent.getAmount());
    transaction.setPaymentIntent(intent);
    transaction.setAmount(intent.getAmount());
    transaction.setCurrency(intent.getCurrency());
    transaction.setStatus(PaymentTransactionStatus.SUCCESSFUL);
    transaction.setMessage("Refund processed: " + reason);
    transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));

    intent.addPaymentTransaction(transaction);
    intent.setStatus(PaymentIntentStatus.REFUNDED);
    intent.setRefundedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    paymentIntentRepository.save(intent);
  }


}
