package pay.tante.tz.models.dtos.responses;

import java.math.BigDecimal;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.VirtualAccountType;

public record UserVirtualAccountDetailsDTO(
  Long id,
  Long userAccountId,
  BigDecimal balance,
  Currency currency,
  boolean active,
  VirtualAccountType accountType
) implements VirtualAccountDetailsDTO {
}
