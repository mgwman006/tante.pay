package pay.tante.tz.models.dtos.providers;

import java.math.BigDecimal;

public record PaymentProviderCheckOutRequest(
  String accountNumber,
  BigDecimal amount,
  String currency,
  String externalId
) {
}
