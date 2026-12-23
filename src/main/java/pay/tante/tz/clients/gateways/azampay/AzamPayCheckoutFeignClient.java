package pay.tante.tz.clients.gateways.azampay;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import pay.tante.tz.configs.azampay.AzamPayFeignConfiguration;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayPaymentPartner;

@FeignClient(
  name = "azamPayCheckout",
  url = "${payment.provider.azampay.api.base.url}",
  configuration = AzamPayFeignConfiguration.class
)
public interface AzamPayCheckoutFeignClient {

  @GetMapping("/api/v1/Partner/GetPaymentPartners")
  List<AzamPayPaymentPartner> getPaymentPartners(
    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
    @RequestHeader("X-API-Key") String apiKey
  );

  @PostMapping(value = "/azampay/mno/checkout", consumes = MediaType.APPLICATION_JSON_VALUE)
  AzamPayCheckoutResponse checkout(
    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
    @RequestHeader("X-API-Key") String apiKey,
    @RequestBody AzamPayCheckoutRequest request
  );
}
