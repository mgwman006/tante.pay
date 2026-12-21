package pay.tante.tz.providers.azampay;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pay.tante.tz.configs.azampay.AzamPayProperties;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenResponse;

@Component
public class AzamPayAuthenticationClient {

  private final RestClient authClient;
  private final AzamPayProperties properties;

  public AzamPayAuthenticationClient(
    RestClient azamPayAuthClient,
    AzamPayProperties properties
  ) {
    this.authClient = azamPayAuthClient;
    this.properties = properties;
  }

  public AzamPayTokenResponse generateToken() {

    AzamPayTokenRequest request = new AzamPayTokenRequest(
      properties.appName(),
      properties.clientId(),
      properties.clientSecret()
    );

    return authClient.post()
      .uri("/AppRegistration/GenerateToken")
      .body(request)
      .retrieve()
      .body(AzamPayTokenResponse.class);
  }
}
