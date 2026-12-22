package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.PaymentIntentStatus;
import pay.tante.tz.enums.PaymentTransactionChannel;
import pay.tante.tz.enums.PaymentTransactionStatus;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.exceptions.InsufficientBalanceException;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;
import pay.tante.tz.models.dtos.requests.InitiatePaymentDTO;
import pay.tante.tz.models.dtos.requests.VirtualAccountTransactionDTO;
import pay.tante.tz.models.dtos.responses.PaymentIntentDetailsDTO;
import pay.tante.tz.models.dtos.responses.PaymentTransactionDetailsDTO;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.enums.VirtualAccountEntryType;
import pay.tante.tz.providers.azampay.AzamPayCheckoutClient;
import pay.tante.tz.repositories.PaymentIntentRepository;
import pay.tante.tz.repositories.PaymentTransactionRepository;
import pay.tante.tz.utilities.Utility;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class PaymentTransactionService
{
  /**
   * Constants
   */
  private static final String SUCCESS = "success";
  private static final String FAILURE = "failure";
  private static final Logger LOGGER = LoggerFactory.getLogger(PaymentTransactionService.class);
  
  private final PaymentTransactionRepository paymentTransactionRepository;
  private final PaymentIntentRepository paymentIntentRepository;
  private final AzamPayCheckoutClient azamPayCheckoutClient;
  private final VirtualAccountService virtualAccountService;
  private final pay.tante.tz.repositories.VirtualAccountRepository virtualAccountRepository;
  private final VirtualAccountEntryService virtualAccountEntryService;

  /**
   * Initiate payment by validating intent and creating transaction record for async processing
   * @param paymentDTO The payment initiation request (intentId, accountNumber, provider)
   * @return Created payment transaction record
   * @throws TantePayException if validation fails
   * @throws ResourceNotFoundException if intent not found
   */
  @Transactional
  public PaymentTransaction initiatePayment(InitiatePaymentDTO paymentDTO)
  {
    // Fetch the payment intent
    PaymentIntent intent = paymentIntentRepository.findById(paymentDTO.intentId())
      .orElseThrow(() -> new ResourceNotFoundException(
        "Payment intent with ID " + paymentDTO.intentId() + " not found"
      ));
    
    // Validation 1: Check if intent has already been paid
    validateIntentNotPaid(intent);
    
    // Validation 2: Check if intent has expired
    validateIntentNotExpired(intent);
    
    // Validation 3: Check for duplicate payments using serviceReferenceNumber
    validateNoDuplicatePayment(intent);
    
    // Create transaction record with PENDING status for async processing
    PaymentTransaction transaction = new PaymentTransaction();
    transaction.setChannel(PaymentTransactionChannel.PAYMENT_GATEWAY);
    transaction.setProvider(paymentDTO.provider());
    transaction.setAmount(intent.getAmount());
    transaction.setCurrency(intent.getCurrency());
    transaction.setStatus(PaymentTransactionStatus.PENDING);
    transaction.setInitiatedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    transaction.setAccountNumber(paymentDTO.accountNumber());
    transaction.setExternalTransactionId(intent.getServiceReferenceNumber());
    
    // Add transaction to payment-intent's list of transactions
    intent.addPaymentTransaction(transaction);
    
    // Save and return transaction
    PaymentTransaction savedTransaction = paymentTransactionRepository.save(transaction);
    
    LOGGER.info(
      "Payment initiated for intent {} with transaction {} using provider {}",
      intent.getId(),
      savedTransaction.getId(),
      paymentDTO.provider()
    );
    
    return savedTransaction;
  }

  @Scheduled(fixedDelayString = "${payment.transaction.processing.interval.in.ms}")
  @Transactional
  public void processPendingTransactions()
  {
    List<PaymentTransaction> pendingTransactions = paymentTransactionRepository
      .findByStatus(PaymentTransactionStatus.PENDING);

    for (PaymentTransaction transaction : pendingTransactions)
    {
      try
      {
        LOGGER.info("Processing pending transaction {}", transaction.getId());
        processAzamPayCheckout(transaction);
      }
      catch (Exception e)
      {
        LOGGER.error("Error processing transaction {}", transaction.getId(), e);
      }
    }
  }

  /**
   * Process payment through AzamPay for transaction record (called by scheduled processor)
   * @param transaction The payment transaction to process
   */
  @Transactional
  public void processAzamPayCheckout(PaymentTransaction transaction)
  {
    PaymentIntent intent = transaction.getPaymentIntent();
    try
    {
      LOGGER.info("Processing AzamPay checkout for transaction {}", transaction.getId());
      
      // Create checkout request using accountNumber (external ID) from transaction
      AzamPayCheckoutRequest checkoutRequest = new AzamPayCheckoutRequest(
        transaction.getAccountNumber(),
        transaction.getAmount(),
        transaction.getCurrency().name(),
        transaction.getExternalTransactionId(),
        transaction.getProvider().name(),
        null
      );
      
      // Send request to AzamPay
      AzamPayCheckoutResponse response = azamPayCheckoutClient.checkout(checkoutRequest);
      
      if (response.success())
      {
        transaction.setStatus(PaymentTransactionStatus.PROCESSING);
        transaction.setMessage(response.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
        intent.setStatus(PaymentIntentStatus.SENT);
        LOGGER.info("AzamPay checkout successful for transaction {}: {}", transaction.getId(), response.transactionId());
      }
      else
      {
        transaction.setStatus(PaymentTransactionStatus.FAILED);
        transaction.setFailureReason(response.message());
        transaction.setMessage(response.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
        LOGGER.warn("AzamPay checkout failed for transaction {}: {}", transaction.getId(), response.message());
      }
      
      paymentTransactionRepository.save(transaction);
    }
    catch (Exception e)
    {
      LOGGER.error("Error processing AzamPay checkout for transaction {}", transaction.getId(), e);
      
      transaction.setStatus(PaymentTransactionStatus.FAILED);
      transaction.setFailureReason(e.getMessage());
      transaction.setMessage("Error: " + e.getMessage());
      transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
      
      paymentTransactionRepository.save(transaction);
    }
  }

  /**
   * Validate that intent has not already been paid
   * @param intent The payment intent to validate
   * @throws TantePayException if intent is already paid
   */
  private void validateIntentNotPaid(PaymentIntent intent)
  {
    if (intent.getStatus() == PaymentIntentStatus.PAID)
    {
      throw new TantePayException("Payment intent " + intent.getId() + " has already been paid");
    }
  }

  /**
   * Validate that intent has not expired
   * @param intent The payment intent to validate
   * @throws TantePayException if intent is expired
   */
  private void validateIntentNotExpired(PaymentIntent intent)
  {
    LocalDateTime now = LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE));
    
    if (now.isAfter(intent.getExpiresAt()))
    {
      throw new TantePayException("Payment intent " + intent.getId() + " has expired");
    }
  }

  /**
   * Validate that no duplicate payment exists for this serviceReferenceNumber
   * @param intent The payment intent to validate
   * @throws TantePayException if duplicate payment exists
   */
  private void validateNoDuplicatePayment(PaymentIntent intent)
  {
    List<PaymentTransaction> existingTransactions = paymentTransactionRepository
      .findByPaymentIntentAndStatusNot(intent, PaymentTransactionStatus.FAILED);
    
    if (!existingTransactions.isEmpty())
    {
      throw new TantePayException(
        "Duplicate payment detected for serviceReferenceNumber: " + intent.getServiceReferenceNumber()
      );
    }
  }

  /**
   * Get payment transaction by ID
   * @param transactionId The transaction ID
   * @return Payment transaction details
   */
  public Optional<PaymentTransactionDetailsDTO> getTransactionById(Long transactionId)
  {
    return paymentTransactionRepository.findById(transactionId)
      .map(PaymentTransactionDetailsDTO::fromEntity);
  }

  /**
   * Get payment transaction by external transaction ID
   * @param externalTransactionId The external transaction ID (account number)
   * @return Payment transaction details
   */
  public Optional<PaymentTransactionDetailsDTO> getTransactionByExternalId(String externalTransactionId)
  {
    return paymentTransactionRepository.findByExternalTransactionId(externalTransactionId)
      .map(PaymentTransactionDetailsDTO::fromEntity);
  }

  /**
   * Get all payment transactions for a payment-intent
   * @param paymentIntentId The payment intent ID
   * @return List of payment transaction details
   */
  public List<PaymentTransactionDetailsDTO> getTransactionsByPaymentIntent(Long paymentIntentId)
  {
    return paymentTransactionRepository
      .findByPaymentIntentIdOrderByInitiatedAtDesc(paymentIntentId)
      .stream()
      .map(PaymentTransactionDetailsDTO::fromEntity)
      .toList();
  }

  /**
   * Handle callback from AzamPay payment provider
   * Updates transaction status based on a payment outcome
   * @param callback The callback request from AzamPay
   */
  @Transactional
  public void handleAzamPayCallback(AzamPayCallbackRequest callback)
  {
    try
    {
      LOGGER.info("Received AzamPay callback for transaction: {}", callback.transid());

      PaymentTransaction transaction = paymentTransactionRepository.findByExternalTransactionId(callback.transid())
        .orElseThrow(() -> new ResourceNotFoundException("Transaction " + callback.transid() + " not found"));

      PaymentIntent intent = transaction.getPaymentIntent();

      if (SUCCESS.equalsIgnoreCase(callback.transactionstatus()))
      {
        LOGGER.info("Payment successful for transaction {}", callback.transid());
        transaction.setStatus(PaymentTransactionStatus.SUCCESSFUL);
        transaction.setMessage("Payment completed: " + callback.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));

        intent.setStatus(PaymentIntentStatus.PAID);
        intent.setPaidAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));

        paymentTransactionRepository.save(transaction);
        paymentIntentRepository.save(intent);

        LOGGER.info("Transaction {} marked as SUCCESSFUL", callback.transid());
      }
      else if (FAILURE.equalsIgnoreCase(callback.transactionstatus()))
      {
        LOGGER.warn("Payment failed for transaction {}: {}", callback.transid(), callback.message());
        transaction.setStatus(PaymentTransactionStatus.FAILED);
        transaction.setFailureReason(callback.message());
        transaction.setMessage("Payment failed: " + callback.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));

        paymentTransactionRepository.save(transaction);

        LOGGER.info("Transaction {} marked as FAILED", callback.transid());
      }
      else
      {
        LOGGER.warn("Unknown transaction status for transaction {}: {}", callback.transid(), callback.transactionstatus());
        transaction.setMessage("Unknown status: " + callback.transactionstatus());
        paymentTransactionRepository.save(transaction);
      }
    }
    catch (NumberFormatException e)
    {
      LOGGER.error("Invalid transaction ID format in callback: {}", callback.transid(), e);
    }
    catch (Exception e)
    {
      LOGGER.error("Error handling AzamPay callback for transaction: {}", callback.transid(), e);
    }
  }

  /**
   * Process payment using virtual account
   * Creates a PaymentTransaction record with SUCCESSFUL status immediately
   * @param serviceReferenceNumber The payment intent service reference number
   * @return Payment intent details after successful payment
   */
  @Transactional
  public PaymentIntentDetailsDTO payWithVirtualAccount(String serviceReferenceNumber)
  {
    PaymentIntent intent = paymentIntentRepository.findByServiceReferenceNumber(serviceReferenceNumber)
      .orElseThrow(() -> new ResourceNotFoundException("Payment intent not found: " + serviceReferenceNumber));
    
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
      .anyMatch(txn -> txn.getStatus() == PaymentTransactionStatus.PENDING || 
                       txn.getStatus() == PaymentTransactionStatus.PROCESSING);
    
    if (hasPendingPayment)
    {
      throw new TantePayException("Payment is already in progress for intent " + serviceReferenceNumber);
    }
    
    Long userAccountId = intent.getUserAccountId();
    VirtualAccount account = virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for user ID " + userAccountId + " not found"));

    // Process virtual account debit (subtract from balance)
    if (account.getBalance().compareTo(intent.getAmount()) < 0)
    {
      throw new pay.tante.tz.exceptions.InsufficientBalanceException("Insufficient virtual account balance");
    }
    
    account.setBalance(account.getBalance().subtract(intent.getAmount()));
    virtualAccountRepository.save(account);
    virtualAccountEntryService.recordEntry(account, VirtualAccountEntryType.PAYOUT, intent.getAmount(), intent.getId());

    // Update intent as paid
    intent.setPaidAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    intent.setStatus(PaymentIntentStatus.PAID);
    paymentIntentRepository.save(intent);

    // Create PaymentTransaction record with SUCCESSFUL status for this virtual account payment
    PaymentTransaction transaction = new PaymentTransaction();
    transaction.setPaymentIntent(intent);
    transaction.setStatus(PaymentTransactionStatus.SUCCESSFUL);
    transaction.setChannel(PaymentTransactionChannel.VIRTUAL_ACCOUNT);
    transaction.setMessage("Virtual account payment successful");
    transaction.setInitiatedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    
    paymentTransactionRepository.save(transaction);
    
    LOGGER.info("Virtual account payment processed successfully for intent {}", serviceReferenceNumber);
    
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
}
