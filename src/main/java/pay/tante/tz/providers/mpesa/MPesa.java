package pay.tante.tz.providers.mpesa;

import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.providers.PaymentProvider;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;

@Component
public class MPesa implements PaymentProvider
{
  @Override
  public PaymentProviderType getProviderType()
  {
    return PaymentProviderType.M_PESA;
  }

  @Override
  public PaymentProviderResponse initiatePayment(PaymentProviderCheckOutRequest request)
  {
    return null;
  }
}
