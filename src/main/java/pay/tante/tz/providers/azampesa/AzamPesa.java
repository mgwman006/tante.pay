package pay.tante.tz.providers.azampesa;

import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;
import pay.tante.tz.providers.PaymentProvider;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;
import pay.tante.tz.services.gateways.AzamPayCheckoutService;
import pay.tante.tz.services.gateways.helpers.AzamPayHelper;

@Component
public class AzamPesa implements PaymentProvider
{
  private final AzamPayCheckoutService checkoutClient;

  protected AzamPesa(
    AzamPayCheckoutService checkoutClient
  )
  {
    this.checkoutClient = checkoutClient;
  }

  @Override
  public PaymentProviderType getProviderType()
  {
    return PaymentProviderType.AZAM_PESA;
  }

  @Override
  public PaymentProviderResponse initiatePayment(PaymentProviderCheckOutRequest request)
  {
    AzamPayCheckoutResponse response = checkoutClient.checkout(new AzamPayCheckoutRequest(
      request.accountNumber(),
      request.amount(),
      request.currency(),
      request.externalId(),
      AzamPayHelper.getPaymentPartnerName(getProviderType()),
      null
    ));
    return new PaymentProviderResponse(response.transactionId(), response.message(), response.success());
  }
}
