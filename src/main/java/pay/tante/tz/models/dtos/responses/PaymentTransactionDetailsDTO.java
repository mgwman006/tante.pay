package pay.tante.tz.models.dtos.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.enums.PaymentTransactionStatus;
import pay.tante.tz.models.entities.PaymentTransaction;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentTransactionDetailsDTO(
  Long id,
  Long paymentIntentId,
  BigDecimal amount,
  String providerTransactionId,
  PaymentProviderType provider,
  PaymentTransactionStatus status,
  LocalDateTime initiatedAt,
  LocalDateTime processedAt,
  String failureReason
) implements Serializable
{
  public static PaymentTransactionDetailsDTO fromEntity(PaymentTransaction transaction)
  {
    return new PaymentTransactionDetailsDTO(
      transaction.getId(),
      transaction.getPaymentIntent().getId(),
      transaction.getAmount(),
      transaction.getProviderTransactionId(),
      transaction.getProvider(),
      transaction.getStatus(),
      transaction.getInitiatedAt(),
      transaction.getProcessedAt(),
      transaction.getFailureReason()
    );
  }
}
