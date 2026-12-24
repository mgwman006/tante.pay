package pay.tante.tz.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pay.tante.tz.models.dtos.ApiResponse;
import pay.tante.tz.models.dtos.providers.ProviderCallbackDTO;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;
import pay.tante.tz.services.gateways.helpers.AzamPayCallbackMapper;
import pay.tante.tz.services.PaymentCallbackService;

@RestController
@RequestMapping("/v1/payment/callbacks")
@RequiredArgsConstructor
public class PaymentCallbackController {
  private final PaymentCallbackService paymentCallbackService;
  private final AzamPayCallbackMapper azamPayCallbackMapper;

  @PostMapping("/azampay")
  public ResponseEntity<ApiResponse<Void>> handleAzamPayCallback(
    @RequestBody AzamPayCallbackRequest callback
  )
  {
    ProviderCallbackDTO providerCallbackDTO = azamPayCallbackMapper.map(callback);
    paymentCallbackService.recordCallback(providerCallbackDTO);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(null, HttpStatus.OK.value()));
  }
}
