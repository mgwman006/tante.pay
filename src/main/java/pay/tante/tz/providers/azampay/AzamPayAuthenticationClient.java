package pay.tante.tz.providers.azampay;

import org.springframework.stereotype.Component;
import pay.tante.tz.configs.azampay.AzamPayProperties;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenResponse;

@Component
public class AzamPayAuthenticationClient {

  private final AzamPayAuthenticationFeignClient authClient;
  private final AzamPayProperties properties;

  public AzamPayAuthenticationClient(
    AzamPayAuthenticationFeignClient authClient,
    AzamPayProperties properties)
  {
    this.authClient = authClient;
    this.properties = properties;
  }

  public AzamPayTokenResponse generateToken()
  {
    AzamPayTokenRequest request = new AzamPayTokenRequest(
      properties.app().name(),
      properties.api().client().id(),
      properties.api().client().secret()
    );

    return authClient.generateToken(request);
  }
}
