package pay.tante.tz.models.dtos.requests;

import pay.tante.tz.enums.PaymentProvider;

public record InitiatePaymentDTO(
  Long intentId,
  String accountNumber,
  PaymentProvider provider
) {
}
