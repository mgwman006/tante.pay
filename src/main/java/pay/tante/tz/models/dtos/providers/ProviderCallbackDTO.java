package pay.tante.tz.models.dtos.providers;

import pay.tante.tz.enums.PaymentCallbackOutcome;
import pay.tante.tz.enums.PaymentProviderType;

import java.math.BigDecimal;

public record ProviderCallbackDTO(
  PaymentProviderType provider,
  String providerTransactionId,
  String reference,
  String merchantReference,
  PaymentCallbackOutcome outcome,
  BigDecimal amount,
  String accountNumber,
  String message,
  String rawPayload
) {
}
