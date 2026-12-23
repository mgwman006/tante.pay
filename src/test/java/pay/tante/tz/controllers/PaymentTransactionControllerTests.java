package pay.tante.tz.controllers;

import jakarta.servlet.ServletException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayPaymentPartner;
import pay.tante.tz.services.gateways.AzamPayCheckoutService;
import pay.tante.tz.services.PaymentTransactionService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentTransactionControllerTests {

  private final PaymentTransactionService paymentTransactionService = mock(PaymentTransactionService.class);
  private final AzamPayCheckoutService azamPayCheckoutService = mock(AzamPayCheckoutService.class);
  private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
    new PaymentTransactionController(paymentTransactionService, azamPayCheckoutService)
  ).build();

  @Test
  void returnsPartnersInApiResponseRatherThanLookingUpATransaction() throws Exception {
    AzamPayPaymentPartner partner = new AzamPayPaymentPartner(
      "1", "logo", "Partner", 5, "Vendor", "2", "3", "", "TZS", "1", "seller", "mno"
    );
    when(azamPayCheckoutService.getPaymentPartners()).thenReturn(List.of(partner));

    mvc.perform(get("/api/v1/payment/transactions/partners"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.statusCode").value(200))
      .andExpect(content().json("""
        {"data":[{"id":"1","logoUrl":"logo","partnerName":"Partner","provider":5,
         "vendorName":"Vendor","paymentVendorId":"2","paymentPartnerId":"3",
         "paymentAcknowledgmentRoute":"","currency":"TZS","status":"1",
         "vendorType":"seller","partnerType":"mno"}]}
        """));
    verifyNoInteractions(paymentTransactionService);
  }

  @Test
  void doesNotHideProviderFailures() {
    when(azamPayCheckoutService.getPaymentPartners()).thenThrow(new IllegalStateException("provider failed"));

    assertThatThrownBy(() -> mvc.perform(get("/api/v1/payment/transactions/partners")))
      .isInstanceOf(ServletException.class)
      .hasRootCauseInstanceOf(IllegalStateException.class);
  }
}
