package pay.tante.tz.enums;

public enum TanteService
{
  INVALID,
  VIEWING_BOOKING,
  RENT_PAYMENT,
  RENT_DEPOSIT,
  RENT_RENEWAL,
  RENT_REFUND,
  LEASE_APPLICATION,
  VIRTUAL_ACCOUNT_DEPOSIT,
  VIRTUAL_ACCOUNT_WITHDRAW;

  public static TanteService get(String value)
  {
    if (value == null || value.trim().isEmpty())
    {
      return INVALID;
    }

    try
    {
      return TanteService.valueOf(value);
    }
    catch (IllegalArgumentException e)
    {
      return INVALID;
    }
  }
}
