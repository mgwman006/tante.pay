package pay.tante.tz.providers.azampay;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pay.tante.tz.configs.azampay.AzamPayProperties;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;

@Component
public class AzamPayCheckoutClient {

  private final RestClient client;
  private final AzamPayProperties properties;
  private final AzamPayTokenManager tokenManager;

  public AzamPayCheckoutClient(
    RestClient azamPayClient,
    AzamPayProperties properties,
    AzamPayTokenManager tokenManager
  ) {
    this.client = azamPayClient;
    this.properties = properties;
    this.tokenManager = tokenManager;
  }

  public AzamPayCheckoutResponse checkout(AzamPayCheckoutRequest request)
  {
    String token = tokenManager.getAccessToken();

    return client.post()
      .uri("/azampay/mno/checkout")
      .contentType(MediaType.APPLICATION_JSON)
      .header("Authorization", "Bearer " + token)
      .header("X-API-Key", properties.apiKey())
      .body(request)
      .retrieve()
      .body(AzamPayCheckoutResponse.class);
  }
}
