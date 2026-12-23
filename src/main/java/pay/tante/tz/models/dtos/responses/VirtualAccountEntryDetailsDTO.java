package pay.tante.tz.models.dtos.responses;

import pay.tante.tz.enums.VirtualAccountEntryType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VirtualAccountEntryDetailsDTO(
  Long id,
  Long virtualAccountId,
  Long paymentIntentId,
  VirtualAccountEntryType type,
  BigDecimal amount,
  BigDecimal balanceAfter,
  LocalDateTime entryDate
)
{
}
