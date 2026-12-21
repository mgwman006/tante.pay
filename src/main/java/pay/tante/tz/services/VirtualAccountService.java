package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.TanteService;
import pay.tante.tz.enums.VirtualAccountEntryType;
import pay.tante.tz.exceptions.InsufficientBalanceException;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.models.dtos.requests.CreateGenericPaymentIntentDTO;
import pay.tante.tz.models.dtos.requests.VirtualAccountTransactionDTO;
import pay.tante.tz.models.dtos.responses.VirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.VirtualAccountEntryDetailsDTO;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.models.entities.VirtualAccountEntry;
import pay.tante.tz.repositories.VirtualAccountEntryRepository;
import pay.tante.tz.repositories.VirtualAccountRepository;
import pay.tante.tz.utilities.Utility;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VirtualAccountService {
  private static final String NOT_FOUND = " not found.";

  private final VirtualAccountRepository virtualAccountRepository;
  private final VirtualAccountEntryRepository virtualAccountEntryRepository;
  private final PaymentIntentService paymentIntentService;

  @Transactional
  public VirtualAccountDetailsDTO getOrCreateAccount(Long userAccountId)
  {
    if (userAccountId == null)
    {
      throw new TantePayException("User ID is required to resolve a virtual account.");
    }

    VirtualAccount account = virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseGet(() -> {
        VirtualAccount newAccount = new VirtualAccount();
        newAccount.setUserAccountId(userAccountId);
        newAccount.setBalance(BigDecimal.ZERO);
        return virtualAccountRepository.save(newAccount);
      });

    return toAccountDetails(account);
  }

  public VirtualAccountDetailsDTO getAccount(Long userAccountId) {
    VirtualAccount account = findAccount(userAccountId);
    return toAccountDetails(account);
  }

  public List<VirtualAccountEntryDetailsDTO> getEntries(Long id)
  {
    VirtualAccount account = findAccountById(id);
    return virtualAccountEntryRepository.findByVirtualAccountIdOrderByEntryDateDesc(account.getId())
      .stream()
      .map(this::toEntryDetails)
      .toList();
  }

  @Transactional
  public VirtualAccountDetailsDTO deposit(Long id, VirtualAccountTransactionDTO request)
  {
    validateAmount(request.amount());

    VirtualAccount account = findAccountById(id);
    if (!account.isActive())
    {
      throw new TantePayException("This virtual account is not active.");
    }

    CreateGenericPaymentIntentDTO intent = getCreateGenericPaymentIntentDTO(account.getUserAccountId(), request, TanteService.VIRTUAL_ACCOUNT_DEPOSIT);
    paymentIntentService.createPaymentIntent(intent);
    return toAccountDetails(account);
  }

  @Transactional
  public VirtualAccountDetailsDTO withdraw(Long id, VirtualAccountTransactionDTO request)
  {
    validateAmount(request.amount());

    VirtualAccount account = findAccountById(id);
    if (!account.isActive())
    {
      throw new TantePayException("This virtual account is not active.");
    }

    if (account.getBalance().compareTo(request.amount()) < 0)
    {
      throw new InsufficientBalanceException("Insufficient virtual account balance. Please top up before proceeding.");
    }

    CreateGenericPaymentIntentDTO intent = getCreateGenericPaymentIntentDTO(account.getUserAccountId(), request, TanteService.VIRTUAL_ACCOUNT_WITHDRAW);
    paymentIntentService.createPaymentIntent(intent);
    return toAccountDetails(account);
  }

  private CreateGenericPaymentIntentDTO getCreateGenericPaymentIntentDTO(Long userAccountId, VirtualAccountTransactionDTO request, TanteService service)
  {
    return new CreateGenericPaymentIntentDTO(
      userAccountId,
      request.amount(),
      request.currency(),
      service,
      generateReference(),
      "",
      60 // Expiration time in minutes
    );
  }

  @Transactional
  public void debit(Long id, Long paymentIntentId, VirtualAccountTransactionDTO request)
  {
    validateAmount(request.amount());

    VirtualAccount account = lockAccount(id);
    if (!account.isActive())
    {
      throw new TantePayException("This virtual account is not active.");
    }

    if (account.getBalance().compareTo(request.amount()) < 0)
    {
      throw new InsufficientBalanceException("Insufficient virtual account balance. Please top up before proceeding.");
    }

    account.setBalance(account.getBalance().subtract(request.amount()));
    account = virtualAccountRepository.save(account);
    recordEntry(account, resolveType(request.type()), request.amount().negate(), paymentIntentId);
  }

  @Transactional
  public VirtualAccountDetailsDTO credit(Long id, Long paymentIntentId, VirtualAccountTransactionDTO request)
  {
    validateAmount(request.amount());

    VirtualAccount account = lockAccount(id);
    account.setBalance(account.getBalance().add(request.amount()));
    account = virtualAccountRepository.save(account);
    recordEntry(account, resolveType(request.type()), request.amount(), paymentIntentId);
    return toAccountDetails(account);
  }

  private VirtualAccountEntryType resolveType(VirtualAccountEntryType type)
  {
    return type != null ? type : VirtualAccountEntryType.ADJUSTMENT;
  }

  private VirtualAccount findAccount(Long userAccountId) {
    return virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for user account " + userAccountId + NOT_FOUND));
  }

  private VirtualAccount findAccountById(Long accountId)
  {
    return virtualAccountRepository.findById(accountId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account with ID " + accountId + NOT_FOUND));
  }

  private VirtualAccount lockAccount(Long id)
  {
    return virtualAccountRepository.findByIdForUpdate(id)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account with ID " + id + NOT_FOUND));
  }
  private void validateAmount(BigDecimal amount)
  {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
    {
      throw new TantePayException("Virtual account amount must be greater than zero.");
    }
  }

  private void recordEntry(VirtualAccount account, VirtualAccountEntryType type, BigDecimal amount, Long paymentIntentId)
  {
    VirtualAccountEntry entry = new VirtualAccountEntry();
    entry.setVirtualAccount(account);
    entry.setType(type);
    entry.setAmount(amount);
    entry.setBalanceAfter(account.getBalance());
    entry.setPaymentIntentId(paymentIntentId);
    entry.setEntryDate(LocalDateTime.now(ZoneId.of(Utility.UTC_TIMEZONE)));
    virtualAccountEntryRepository.save(entry);
  }

  private VirtualAccountDetailsDTO toAccountDetails(VirtualAccount account)
  {
    return new VirtualAccountDetailsDTO(
      account.getId(),
      account.getUserAccountId(),
      account.getBalance(),
      account.getCurrency(),
      account.isActive()
    );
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

  private String generateReference()
  {
    return "VA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
  }
}
