package pay.tante.tz.providers.azampay;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import pay.tante.tz.configs.azampay.AzamPayFeignConfiguration;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;

@FeignClient(
  name = "azamPayCheckout",
  url = "${payment.provider.azampay.api.base.url}",
  configuration = AzamPayFeignConfiguration.class
)
public interface AzamPayCheckoutFeignClient {

  @PostMapping(value = "/azampay/mno/checkout", consumes = MediaType.APPLICATION_JSON_VALUE)
  AzamPayCheckoutResponse checkout(
    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
    @RequestHeader("X-API-Key") String apiKey,
    @RequestBody AzamPayCheckoutRequest request
  );
}
