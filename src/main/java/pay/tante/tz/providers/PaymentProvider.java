package pay.tante.tz.providers;

import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.PaymentProviderCheckOutRequest;
import pay.tante.tz.models.dtos.providers.PaymentProviderResponse;

public interface PaymentProvider
{
  PaymentProviderType getProviderType();
  PaymentProviderResponse initiatePayment(PaymentProviderCheckOutRequest request);
}
