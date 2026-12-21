package pay.tante.tz.configs.azampay;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "azampay")
public record AzamPayProperties(
  String baseUrl,
  String authUrl,
  String appName,
  String clientId,
  String clientSecret,
  String apiKey,
  String currency
) {
}
