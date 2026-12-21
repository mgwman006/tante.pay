package pay.tante.tz.models.dtos.providers.azampay;



public record AzamPayTokenResponse(
  AzamPayTokenData data,
  String message,
  boolean success,
  Integer messageCode,
  Integer statusCode
) {
}
