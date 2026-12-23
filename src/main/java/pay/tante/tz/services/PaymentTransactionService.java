package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.*;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;
import pay.tante.tz.models.dtos.requests.InitiatePaymentDTO;
import pay.tante.tz.models.dtos.responses.PaymentTransactionDetailsDTO;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.providers.PaymentProviderRegistry;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;
import pay.tante.tz.repositories.PaymentIntentRepository;
import pay.tante.tz.repositories.PaymentTransactionRepository;
import pay.tante.tz.repositories.VirtualAccountRepository;
import pay.tante.tz.utilities.Utility;
import pay.tante.tz.providers.PaymentProvider;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@AllArgsConstructor
public class PaymentTransactionService
{
  /**
   * Constants
   */
  private static final String NOT_FOUND = "not found";
  private static final String SUCCESS = "success";
  private static final String FAILURE = "failure";
  private static final Logger LOGGER = LoggerFactory.getLogger(PaymentTransactionService.class);
  
  private final PaymentTransactionRepository paymentTransactionRepository;
  private final PaymentIntentRepository paymentIntentRepository;
  private final PaymentProviderRegistry paymentProviderRegistry;
  private final VirtualAccountRepository virtualAccountRepository;
  private final VirtualAccountEntryService virtualAccountEntryService;

  /**
   * Initiate payment by validating intent and creating transaction record for async processing
   * @param paymentDTO The payment initiation request (intentId, accountNumber, provider)
   * @return Created payment transaction record
   * @throws TantePayException if validation fails
   * @throws ResourceNotFoundException if intent not found
   */
  @Transactional
  public PaymentTransactionDetailsDTO initiatePayment(InitiatePaymentDTO paymentDTO)
  {
    // Fetch the payment intent
    PaymentIntent intent = paymentIntentRepository.findById(paymentDTO.intentId())
      .orElseThrow(() ->
        new ResourceNotFoundException("Payment intent with ID " + paymentDTO.intentId() + NOT_FOUND));
    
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
    transaction.setReference("EXT-" + paymentDTO.accountNumber() + "-" + intent.getId());
    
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
    
    return PaymentTransactionDetailsDTO.fromEntity(savedTransaction);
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
        processProviderCheckout(transaction);
      }
      catch (Exception e)
      {
        LOGGER.error("Error processing transaction {}", transaction.getId(), e);
      }
    }
  }

  /**
   * Process payment through the selected provider (called by scheduled processor)
   * @param transaction The payment transaction to process
   */
  @Transactional
  public void processProviderCheckout(PaymentTransaction transaction)
  {
    PaymentIntent intent = transaction.getPaymentIntent();
    try
    {
      LOGGER.info("Processing {} checkout for transaction {}", transaction.getProvider(), transaction.getId());
      
      // Create checkout request using accountNumber (external ID) from transaction
      PaymentProviderCheckOutRequest checkoutRequest = new PaymentProviderCheckOutRequest(
        transaction.getAccountNumber(),
        transaction.getAmount(),
        transaction.getCurrency().name(),
        intent.getServiceReferenceNumber()
      );
      
      PaymentProvider paymentProvider = paymentProviderRegistry.getProvider(transaction.getProvider());
      PaymentProviderResponse response = paymentProvider.initiatePayment(checkoutRequest);
      
      if (response.success())
      {
        transaction.setStatus(PaymentTransactionStatus.PROCESSING);
        transaction.setMessage(response.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
        transaction.setExternalTransactionId(response.transactionId());
        intent.setStatus(PaymentIntentStatus.SENT);
        LOGGER.info("Provider checkout accepted for transaction {}: {}", transaction.getId(), response.transactionId());
      }
      else
      {
        transaction.setStatus(PaymentTransactionStatus.FAILED);
        transaction.setFailureReason(response.message());
        transaction.setMessage(response.message());
        transaction.setProcessedAt(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
        LOGGER.warn("Provider checkout failed for transaction {}: {}", transaction.getId(), response.message());
      }
      
      paymentTransactionRepository.save(transaction);
    }
    catch (Exception e)
    {
      LOGGER.error("Error processing provider checkout for transaction {}", transaction.getId(), e);
      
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
  public PaymentTransactionDetailsDTO getTransactionById(Long transactionId)
  {
    PaymentTransaction transaction = paymentTransactionRepository.findById(transactionId)
      .orElseThrow(() -> new ResourceNotFoundException("Payment transaction with ID " + transactionId + NOT_FOUND));
    return PaymentTransactionDetailsDTO.fromEntity(transaction);
  }

  /**
   * Get payment transaction by external transaction ID
   * @param externalTransactionId The external transaction ID (account number)
   * @return Payment transaction details
   */
  public PaymentTransactionDetailsDTO getTransactionByExternalId(String externalTransactionId)
  {
    PaymentTransaction transaction= paymentTransactionRepository.findByExternalTransactionId(externalTransactionId)
      .orElseThrow(() -> new ResourceNotFoundException("Payment transaction with external ID " + externalTransactionId + NOT_FOUND));

    return PaymentTransactionDetailsDTO.fromEntity(transaction);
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
  public PaymentTransactionDetailsDTO payWithVirtualAccount(String serviceReferenceNumber)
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
    transaction.setReference("VA-" + account.getId() + "-" + intent.getId());
    transaction.setExternalTransactionId("VA-" + account.getId() + "-" + intent.getId());
    
    paymentTransactionRepository.save(transaction);
    
    LOGGER.info("Virtual account payment processed successfully for intent {}", serviceReferenceNumber);
    
    return PaymentTransactionDetailsDTO.fromEntity(transaction);
  }
}
