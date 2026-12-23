package pay.tante.tz.models.dtos.requests;

import pay.tante.tz.enums.PaymentProviderType;

public record InitiatePaymentDTO(
  Long intentId,
  String accountNumber,
  PaymentProviderType provider
) {
}
