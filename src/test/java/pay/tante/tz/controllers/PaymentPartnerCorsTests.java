package pay.tante.tz.controllers;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pay.tante.tz.configs.CorsConfig;
import pay.tante.tz.services.gateways.AzamPayCheckoutService;
import pay.tante.tz.services.PaymentTransactionService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentTransactionController.class)
@Import(CorsConfig.class)
@TestPropertySource(properties = "tantepay.cors.allowed-origins=https://checkout.example")
class PaymentPartnerCorsTests {
  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private PaymentTransactionService paymentTransactionService;

  @MockitoBean
  private AzamPayCheckoutService azamPayCheckoutService;

  @Test
  void allowsConfiguredCheckoutOriginToFetchPartners() throws Exception {
    when(azamPayCheckoutService.getPaymentPartners()).thenReturn(List.of());

    mvc.perform(options("/api/v1/payment/transactions/partners")
        .header(HttpHeaders.ORIGIN, "https://checkout.example")
        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
      .andExpect(status().isOk())
      .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://checkout.example"));

    mvc.perform(get("/api/v1/payment/transactions/partners")
        .header(HttpHeaders.ORIGIN, "https://checkout.example"))
      .andExpect(status().isOk())
      .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://checkout.example"));
  }

  @Test
  void rejectsUnconfiguredOrigins() throws Exception {
    mvc.perform(get("/api/v1/payment/transactions/partners")
        .header(HttpHeaders.ORIGIN, "https://other.example"))
      .andExpect(status().isForbidden());
  }
}
