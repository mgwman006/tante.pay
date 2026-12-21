package pay.tante.tz.models.dtos.providers.azampay;

public record AzamPayCheckoutResponse(
  String transactionId,
  String message,
  boolean success
) {
}
