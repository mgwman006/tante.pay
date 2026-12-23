package pay.tante.tz.services.gateways;

import org.springframework.stereotype.Component;
import pay.tante.tz.clients.gateways.azampay.AzamPayAuthenticationFeignClient;
import pay.tante.tz.configs.azampay.AzamPayProperties;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenResponse;

@Component
public class AzamPayAuthenticationService
{

  private final AzamPayAuthenticationFeignClient authClient;
  private final AzamPayProperties properties;

  public AzamPayAuthenticationService(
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
