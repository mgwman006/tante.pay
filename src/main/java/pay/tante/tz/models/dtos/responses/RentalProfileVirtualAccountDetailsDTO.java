package pay.tante.tz.models.dtos.responses;

import java.math.BigDecimal;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.VirtualAccountType;

public record RentalProfileVirtualAccountDetailsDTO(
  Long id,
  Long rentalProfileId,
  BigDecimal balance,
  Currency currency,
  boolean active,
  VirtualAccountType accountType
) implements VirtualAccountDetailsDTO {
}
