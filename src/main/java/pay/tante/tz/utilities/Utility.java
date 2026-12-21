package pay.tante.tz.utilities;

import pay.tante.tz.enums.VirtualAccountEntryType;
import pay.tante.tz.exceptions.TantePayException;

import java.math.BigDecimal;

public class Utility
{
  public static final String UTC_TIMEZONE = "UTC";

  public static void validateAmount(BigDecimal amount)
  {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
    {
      throw new TantePayException("Virtual account amount must be greater than zero.");
    }
  }

  public static VirtualAccountEntryType resolveType(VirtualAccountEntryType type)
  {
    return type != null ? type : VirtualAccountEntryType.ADJUSTMENT;
  }
}
