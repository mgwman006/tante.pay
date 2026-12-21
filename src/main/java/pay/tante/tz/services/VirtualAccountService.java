package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pay.tante.tz.enums.TanteService;
import pay.tante.tz.exceptions.InsufficientBalanceException;
import pay.tante.tz.exceptions.ResourceNotFoundException;
import pay.tante.tz.exceptions.TantePayException;
import pay.tante.tz.models.dtos.requests.CreateGenericPaymentIntentDTO;
import pay.tante.tz.models.dtos.requests.VirtualAccountTransactionDTO;
import pay.tante.tz.models.dtos.responses.VirtualAccountDetailsDTO;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.repositories.VirtualAccountRepository;
import pay.tante.tz.utilities.Utility;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VirtualAccountService {
  private static final String NOT_FOUND = " not found.";

  private final VirtualAccountRepository virtualAccountRepository;
  private final PaymentIntentService paymentIntentService;
  private final VirtualAccountEntryService virtualAccountEntryService;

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

  @Transactional
  public VirtualAccountDetailsDTO deposit(Long id, VirtualAccountTransactionDTO request)
  {
    Utility.validateAmount(request.amount());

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
    Utility.validateAmount(request.amount());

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
  public VirtualAccountDetailsDTO credit(Long id, Long paymentIntentId, VirtualAccountTransactionDTO request)
  {
    Utility.validateAmount(request.amount());

    VirtualAccount account = lockAccount(id);
    account.setBalance(account.getBalance().add(request.amount()));
    account = virtualAccountRepository.save(account);
    virtualAccountEntryService.recordEntry(account, Utility.resolveType(request.type()), request.amount(), paymentIntentId);
    return toAccountDetails(account);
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

  private String generateReference()
  {
    return "VA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
  }
}
