package pay.tante.tz.clients.gateways.azampay;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import pay.tante.tz.configs.azampay.AzamPayFeignConfiguration;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenResponse;

@FeignClient(
  name = "azamPayAuthentication",
  url = "${payment.provider.azampay.api.auth.url}",
  configuration = AzamPayFeignConfiguration.class
)
public interface AzamPayAuthenticationFeignClient {

  @PostMapping(value = "/AppRegistration/GenerateToken", consumes = MediaType.APPLICATION_JSON_VALUE)
  AzamPayTokenResponse generateToken(@RequestBody AzamPayTokenRequest request);
}
