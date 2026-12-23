package pay.tante.tz.providers.tigopesa;

import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.providers.PaymentProvider;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;
import pay.tante.tz.services.gateways.AzamPayCheckoutService;

@Component
public class TigoPesa implements PaymentProvider
{
  private final AzamPayCheckoutService checkoutClient;

  protected TigoPesa(
    AzamPayCheckoutService checkoutClient
  )
  {
    this.checkoutClient = checkoutClient;
  }

  @Override
  public PaymentProviderType getProviderType()
  {
    return PaymentProviderType.TIGO_PESA;
  }

  @Override
  public PaymentProviderResponse initiatePayment(PaymentProviderCheckOutRequest request)
  {
    return null;
  }
}
