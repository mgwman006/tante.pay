package pay.tante.tz.providers;

import java.util.Map;
import org.springframework.stereotype.Component;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.providers.airtelmoney.AirtelMoney;
import pay.tante.tz.providers.azampesa.AzamPesa;
import pay.tante.tz.providers.halopesa.HaloPesa;
import pay.tante.tz.providers.mpesa.MPesa;
import pay.tante.tz.providers.tigopesa.TigoPesa;
import pay.tante.tz.enums.PaymentProviderType;

@Component
public class PaymentProviderRegistry
{
  private final Map<PaymentProviderType, PaymentProvider> providers;

  public PaymentProviderRegistry(
    AzamPesa azamPesa,
    TigoPesa tigoPesa,
    MPesa mPesa,
    HaloPesa haloPesa,
    AirtelMoney airtelMoney
  )
  {
    providers = Map.of(
      PaymentProviderType.AZAM_PESA, azamPesa,
      PaymentProviderType.TIGO_PESA, tigoPesa,
      PaymentProviderType.M_PESA, mPesa,
      PaymentProviderType.HALO_PESA, haloPesa,
      PaymentProviderType.AIRTEL_MONEY, airtelMoney
    );
  }

  public PaymentProvider getProvider(PaymentProviderType providerType)
  {
    PaymentProvider paymentProvider = providerType == null ? null : providers.get(providerType);
    if (paymentProvider == null)
    {
      throw new TantePayException("Unsupported payment provider: " + providerType);
    }
    return paymentProvider;
  }
}
