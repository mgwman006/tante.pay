package pay.tante.tz.services.gateways.helpers;

import pay.tante.tz.enums.PaymentProviderType;

public class AzamPayHelper
{
  private AzamPayHelper()
  {
    /* This utility class should not be instantiated */
  }


  public static String getPaymentPartnerName(PaymentProviderType paymentProviderType)
  {
    return switch (paymentProviderType)
    {
      case AZAM_PESA -> "Azampesa";
      case HALO_PESA -> "HaloPesa";
      case VIRTUAL_ACCOUNT -> "Virtual Account";
      case M_PESA -> "Mpesa";
      case TIGO_PESA -> "Tigopesa";
      case AIRTEL_MONEY -> "Airtel";
      case CARD -> "CARD";
      case MANUAL -> "MANUAL";
    };
  }
}