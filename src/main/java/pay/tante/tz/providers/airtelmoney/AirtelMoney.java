package pay.tante.tz.providers.airtelmoney;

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
public class AirtelMoney implements PaymentProvider
{
  private final AzamPayCheckoutService checkoutClient;

  public AirtelMoney(AzamPayCheckoutService checkoutClient)
  {
    this.checkoutClient = checkoutClient;
  }

  @Override
  public PaymentProviderType getProviderType()
  {
    return PaymentProviderType.AIRTEL_MONEY;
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
