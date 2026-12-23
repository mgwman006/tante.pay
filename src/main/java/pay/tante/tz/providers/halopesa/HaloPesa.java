package pay.tante.tz.providers.halopesa;

import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.providers.PaymentProvider;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;

@Component
public class HaloPesa implements PaymentProvider
{
  @Override
  public PaymentProviderType getProviderType()
  {
    return PaymentProviderType.HALO_PESA;
  }

  @Override
  public PaymentProviderResponse initiatePayment(PaymentProviderCheckOutRequest request)
  {
    return null;
  }
}
