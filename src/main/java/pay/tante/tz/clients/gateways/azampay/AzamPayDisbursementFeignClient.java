package pay.tante.tz.clients.gateways.azampay;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import pay.tante.tz.configs.azampay.AzamPayFeignConfiguration;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayDisbursementRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayDisbursementResponse;

@FeignClient(
  name = "azamPayDisbursement",
  url = "${payment.provider.azampay.api.disbursement.url}",
  configuration = AzamPayFeignConfiguration.class
)
public interface AzamPayDisbursementFeignClient {

  @PostMapping(value = "/api/v1/azampay/disburse", consumes = MediaType.APPLICATION_JSON_VALUE)
  AzamPayDisbursementResponse disburse(
    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
    @RequestBody AzamPayDisbursementRequest request
  );

  @GetMapping("/api/v1/azampay/transactionstatus")
  AzamPayDisbursementResponse getTransactionStatus(
    @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
    @RequestParam("pgReferenceId") String pgReferenceId,
    @RequestParam("bankName") String bankName
  );
}
