package pay.tante.tz.models.dtos.providers.azampay;

import java.math.BigDecimal;
import java.util.Map;

public record AzamPayCheckoutRequest(
  String accountNumber,
  BigDecimal amount,
  String currency,
  String externalId,
  String provider,
  Map<String, Object> additionalProperties
) {
}
