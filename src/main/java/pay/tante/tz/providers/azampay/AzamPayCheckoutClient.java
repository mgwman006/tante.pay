package pay.tante.tz.providers.azampay;

import org.springframework.stereotype.Component;
import pay.tante.tz.configs.azampay.AzamPayProperties;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;

@Component
public class AzamPayCheckoutClient {

  private final AzamPayCheckoutFeignClient client;
  private final AzamPayProperties properties;
  private final AzamPayTokenManager tokenManager;

  public AzamPayCheckoutClient(
    AzamPayCheckoutFeignClient client,
    AzamPayProperties properties,
    AzamPayTokenManager tokenManager
  ) {
    this.client = client;
    this.properties = properties;
    this.tokenManager = tokenManager;
  }

  public AzamPayCheckoutResponse checkout(AzamPayCheckoutRequest request)
  {
    String token = tokenManager.getAccessToken();

    return client.checkout("Bearer " + token, properties.api().key(), request);
  }
}
