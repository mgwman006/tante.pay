package pay.tante.tz.models.dtos.responses;

import java.math.BigDecimal;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.VirtualAccountType;

public record TenantVirtualAccountDetailsDTO(
  Long id,
  Long tenantId,
  BigDecimal balance,
  Currency currency,
  boolean active,
  VirtualAccountType accountType
) implements VirtualAccountDetailsDTO {
}
