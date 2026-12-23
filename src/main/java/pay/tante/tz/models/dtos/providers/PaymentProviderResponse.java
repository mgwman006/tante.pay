package pay.tante.tz.models.dtos.providers;

public record PaymentProviderResponse(
  String transactionId,
  String message,
  boolean success
) {
}
