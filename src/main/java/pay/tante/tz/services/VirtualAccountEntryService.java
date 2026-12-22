package pay.tante.tz.services;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.VirtualAccountEntryType;
import pay.tante.tz.models.dtos.responses.VirtualAccountEntryDetailsDTO;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.models.entities.VirtualAccountEntry;
import pay.tante.tz.repositories.VirtualAccountEntryRepository;
import pay.tante.tz.utilities.Utility;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@AllArgsConstructor
public class VirtualAccountEntryService
{

  private final VirtualAccountEntryRepository virtualAccountEntryRepository;

  public void recordEntry(VirtualAccount account, VirtualAccountEntryType type, BigDecimal amount, Long paymentIntentId)
  {
    VirtualAccountEntry entry = new VirtualAccountEntry();
    entry.setVirtualAccount(account);
    entry.setType(type);
    entry.setAmount(amount);
    entry.setBalanceAfter(account.getBalance());
    entry.setPaymentIntentId(paymentIntentId);
    entry.setReference("INTENT_" + paymentIntentId);
    entry.setEntryDate(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    virtualAccountEntryRepository.save(entry);
  }

  public List<VirtualAccountEntryDetailsDTO> getEntriesByVirtualAccountId(Long virtualAccountId)
  {
    return virtualAccountEntryRepository.findByVirtualAccountIdOrderByEntryDateDesc(virtualAccountId)
      .stream()
      .map(this::toEntryDetails)
      .toList();
  }

  private VirtualAccountEntryDetailsDTO toEntryDetails(VirtualAccountEntry entry)
  {
    return new VirtualAccountEntryDetailsDTO(
      entry.getId(),
      entry.getVirtualAccount() != null ? entry.getVirtualAccount().getId() : null,
      entry.getPaymentIntentId(),
      entry.getType(),
      entry.getAmount(),
      entry.getBalanceAfter(),
      entry.getEntryDate()
    );
  }
}
