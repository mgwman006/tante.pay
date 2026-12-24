package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.PaymentCallbackOutcome;
import pay.tante.tz.enums.PaymentCallbackStatus;
import pay.tante.tz.enums.PaymentIntentStatus;
import pay.tante.tz.enums.PaymentTransactionStatus;
import pay.tante.tz.models.dtos.providers.ProviderCallbackDTO;
import pay.tante.tz.models.entities.PaymentCallback;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.repositories.PaymentCallbackRepository;
import pay.tante.tz.repositories.PaymentIntentRepository;
import pay.tante.tz.repositories.PaymentTransactionRepository;
import pay.tante.tz.utilities.Utility;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class PaymentCallbackService {
  private static final Logger LOGGER = LoggerFactory.getLogger(PaymentCallbackService.class);

  private final PaymentCallbackRepository paymentCallbackRepository;
  private final PaymentTransactionRepository paymentTransactionRepository;
  private final PaymentIntentRepository paymentIntentRepository;
  private final long callbackTimeoutMinutes;

  public PaymentCallbackService(
    PaymentCallbackRepository paymentCallbackRepository,
    PaymentTransactionRepository paymentTransactionRepository,
    PaymentIntentRepository paymentIntentRepository,
    @Value("${payment.callback.timeout.in.minutes:3}") long callbackTimeoutMinutes
  ) {
    this.paymentCallbackRepository = paymentCallbackRepository;
    this.paymentTransactionRepository = paymentTransactionRepository;
    this.paymentIntentRepository = paymentIntentRepository;
    this.callbackTimeoutMinutes = callbackTimeoutMinutes;
  }

  public void recordCallback(ProviderCallbackDTO callback)
  {
    LocalDateTime now = LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE));

    PaymentCallback paymentCallback = paymentCallbackRepository
      .findByProviderAndProviderTransactionId(callback.provider(), callback.providerTransactionId())
      .orElseGet(PaymentCallback::new);

    paymentCallback.setProvider(callback.provider());
    paymentCallback.setProviderTransactionId(callback.providerTransactionId());
    paymentCallback.setReference(callback.reference());
    paymentCallback.setMerchantReference(callback.merchantReference());
    paymentCallback.setOutcome(callback.outcome());
    paymentCallback.setAmount(callback.amount());
    paymentCallback.setAccountNumber(callback.accountNumber());
    paymentCallback.setMessage(callback.message());
    paymentCallback.setRawPayload(callback.rawPayload());

    if (paymentCallback.getReceivedAt() == null)
    {
      paymentCallback.setReceivedAt(now);
      paymentCallback.setExpiresAt(now.plusMinutes(callbackTimeoutMinutes));
    }

    if (paymentCallback.getStatus() != PaymentCallbackStatus.COMPLETED
      && paymentCallback.getStatus() != PaymentCallbackStatus.EXPIRED)
    {
      paymentCallback.setStatus(PaymentCallbackStatus.PENDING);
    }

    paymentCallback.setProcessingError(null);
    paymentCallbackRepository.save(paymentCallback);
  }

  @Scheduled(fixedDelayString = "${payment.callback.processing.interval.in.ms:5000}")
  @Transactional
  public void processPendingCallbacks() {
    List<PaymentCallback> callbacks = paymentCallbackRepository.findByStatus(PaymentCallbackStatus.PENDING);
    LocalDateTime now = LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE));

    for (PaymentCallback callback : callbacks)
    {
      if (!now.isBefore(callback.getExpiresAt()))
      {
        callback.setStatus(PaymentCallbackStatus.EXPIRED);
        callback.setProcessedAt(now);
        callback.setProcessingError("Callback transaction was not matched within 3 minutes");
        paymentCallbackRepository.save(callback);
        LOGGER.warn("Payment callback expired: provider={} transactionId={}", callback.getProvider(), callback.getProviderTransactionId());
        continue;
      }

      callback.setAttemptCount(callback.getAttemptCount() + 1);

      try
      {
        PaymentTransaction transaction = paymentTransactionRepository
          .findByProviderTransactionId(callback.getProviderTransactionId())
          .orElse(null);

        if (transaction == null)
        {
          callback.setProcessingError("Transaction not available yet");
          paymentCallbackRepository.save(callback);
          continue;
        }

        processMatchedCallback(callback, transaction, now);
      }
      catch (Exception exception)
      {
        callback.setProcessingError(exception.getMessage());
        paymentCallbackRepository.save(callback);
        LOGGER.error("Error processing payment callback for transaction {}", callback.getProviderTransactionId(), exception);
      }
    }
  }

  private void processMatchedCallback(PaymentCallback callback, PaymentTransaction transaction, LocalDateTime now)
  {
    PaymentIntent intent = transaction.getPaymentIntent();
    String message = callback.getMessage() == null ? "Callback received" : callback.getMessage();

    if (callback.getOutcome() == PaymentCallbackOutcome.SUCCESS)
    {
      transaction.setStatus(PaymentTransactionStatus.SUCCESSFUL);
      transaction.setMessage("Payment completed: " + message);
      transaction.setProcessedAt(now);
      intent.setStatus(PaymentIntentStatus.PAID);
      intent.setPaidAt(now);
      paymentIntentRepository.save(intent);
    }
    else if (callback.getOutcome() == PaymentCallbackOutcome.FAILED)
    {
      transaction.setStatus(PaymentTransactionStatus.FAILED);
      transaction.setFailureReason(message);
      transaction.setMessage("Payment failed: " + message);
      transaction.setProcessedAt(now);
    }
    else
    {
      transaction.setMessage("Callback outcome: " + callback.getOutcome());
      transaction.setProcessedAt(now);
    }

    paymentTransactionRepository.save(transaction);
    callback.setStatus(PaymentCallbackStatus.COMPLETED);
    callback.setProcessedAt(now);
    callback.setProcessingError(null);
    paymentCallbackRepository.save(callback);
    LOGGER.info("Processed payment callback for transaction {}", callback.getProviderTransactionId());
  }
}
