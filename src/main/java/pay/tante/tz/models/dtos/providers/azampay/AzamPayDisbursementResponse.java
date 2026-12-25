package pay.tante.tz.models.dtos.providers.azampay;

public record AzamPayDisbursementResponse(
  String pgReferenceId,
  String message,
  boolean success,
  int statusCode
) {
}
