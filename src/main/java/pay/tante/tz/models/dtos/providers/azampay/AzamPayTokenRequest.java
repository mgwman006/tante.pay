package pay.tante.tz.models.dtos.providers.azampay;

public record AzamPayTokenRequest(
  String appName,
  String clientId,
  String clientSecret
) {
}
