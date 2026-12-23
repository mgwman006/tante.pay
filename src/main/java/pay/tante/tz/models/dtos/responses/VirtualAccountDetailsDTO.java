package pay.tante.tz.models.dtos.responses;

import pay.tante.tz.enums.Currency;

import java.math.BigDecimal;

public record VirtualAccountDetailsDTO(
  Long id,
  Long userId,
  BigDecimal balance,
  Currency currency,
  boolean active
) {
}
