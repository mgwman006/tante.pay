package pay.tante.tz.services;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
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
import pay.tante.tz.models.dtos.responses.UserVirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.RentalProfileVirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.TenantVirtualAccountDetailsDTO;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.models.entities.UserVirtualAccount;
import pay.tante.tz.models.entities.RentalProfileVirtualAccount;
import pay.tante.tz.models.entities.TenantVirtualAccount;
import pay.tante.tz.repositories.VirtualAccountRepository;
import pay.tante.tz.repositories.VirtualAccountEntryRepository;
import pay.tante.tz.utilities.Utility;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VirtualAccountService {
  private static final String NOT_FOUND = " not found.";

  private final VirtualAccountRepository virtualAccountRepository;
  private final PaymentIntentService paymentIntentService;
  private final VirtualAccountEntryService virtualAccountEntryService;
  private final VirtualAccountEntryRepository virtualAccountEntryRepository;

  @Transactional
  public UserVirtualAccountDetailsDTO getOrCreateUserVirtualAccount(Long userAccountId)
  {
    if (userAccountId == null)
    {
      throw new TantePayException("User ID is required to resolve a virtual account.");
    }

    UserVirtualAccount account = virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseGet(() -> {
        UserVirtualAccount newAccount = new UserVirtualAccount();
        newAccount.setUserAccountId(userAccountId);
        newAccount.setBalance(BigDecimal.ZERO);
        return virtualAccountRepository.save(newAccount);
      });

    return toAccountDetails(account);
  }

  @Transactional
  public RentalProfileVirtualAccountDetailsDTO getOrCreateRentalProfileAccount(Long rentalProfileId)
  {
    if (rentalProfileId == null)
    {
      throw new TantePayException("Rental profile ID is required to resolve a virtual account.");
    }

    RentalProfileVirtualAccount account = virtualAccountRepository.findByRentalProfileId(rentalProfileId)
      .orElseGet(() -> {
        RentalProfileVirtualAccount newAccount = new RentalProfileVirtualAccount();
        newAccount.setRentalProfileId(rentalProfileId);
        newAccount.setBalance(BigDecimal.ZERO);
        return virtualAccountRepository.save(newAccount);
      });

    return toAccountDetails(account);
  }

  @Transactional
  public TenantVirtualAccountDetailsDTO getOrCreateTenantAccount(Long tenantId)
  {
    if (tenantId == null)
    {
      throw new TantePayException("Tenant ID is required to resolve a virtual account.");
    }

    TenantVirtualAccount account = virtualAccountRepository.findByTenantId(tenantId)
      .orElseGet(() -> {
        TenantVirtualAccount newAccount = new TenantVirtualAccount();
        newAccount.setTenantId(tenantId);
        newAccount.setBalance(BigDecimal.ZERO);
        return virtualAccountRepository.save(newAccount);
      });

    return toAccountDetails(account);
  }

  public UserVirtualAccountDetailsDTO getAccountByUserAccountId(Long userAccountId)
  {
    UserVirtualAccount account = virtualAccountRepository.findByUserAccountId(userAccountId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for user ID " + userAccountId + NOT_FOUND));
    return toAccountDetails(account);
  }

  public RentalProfileVirtualAccountDetailsDTO getAccountByRentalProfileId(Long rentalProfileId)
  {
    RentalProfileVirtualAccount account = virtualAccountRepository.findByRentalProfileId(rentalProfileId)
      .orElseThrow(() -> new ResourceNotFoundException(
        "Virtual account for rental profile ID " + rentalProfileId + NOT_FOUND));
    return toAccountDetails(account);
  }

  public TenantVirtualAccountDetailsDTO getAccountByTenantId(Long tenantId)
  {
    TenantVirtualAccount account = virtualAccountRepository.findByTenantId(tenantId)
      .orElseThrow(() -> new ResourceNotFoundException("Virtual account for tenant ID " + tenantId + NOT_FOUND));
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
    validateCurrency(account, request);

    CreateGenericPaymentIntentDTO intent = getCreateGenericPaymentIntentDTO(request, TanteService.VIRTUAL_ACCOUNT_DEPOSIT);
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
    validateCurrency(account, request);

    if (account.getBalance().compareTo(request.amount()) < 0)
    {
      throw new InsufficientBalanceException("Insufficient virtual account balance. Please top up before proceeding.");
    }

    CreateGenericPaymentIntentDTO intent = getCreateGenericPaymentIntentDTO(request, TanteService.VIRTUAL_ACCOUNT_WITHDRAW);
    paymentIntentService.createPaymentIntent(intent);
    return toAccountDetails(account);
  }

  private CreateGenericPaymentIntentDTO getCreateGenericPaymentIntentDTO(VirtualAccountTransactionDTO request, TanteService service)
  {
    return new CreateGenericPaymentIntentDTO(
      request.amount(),
      request.currency(),
      service,
      generateReference(),
      "",
      60 // Expiration time in minutes
    );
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

  private void validateCurrency(VirtualAccount account, VirtualAccountTransactionDTO request)
  {
    if (request.currency() == null || request.currency() != account.getCurrency())
    {
      throw new TantePayException("Transaction currency must match the virtual account currency.");
    }
  }

  private VirtualAccountDetailsDTO toAccountDetails(VirtualAccount account)
  {
    if (account instanceof UserVirtualAccount userAccount)
    {
      return toAccountDetails(userAccount);
    }
    if (account instanceof RentalProfileVirtualAccount rentalAccount)
    {
      return toAccountDetails(rentalAccount);
    }
    if (account instanceof TenantVirtualAccount tenantAccount)
    {
      return toAccountDetails(tenantAccount);
    }
    throw new IllegalStateException("Unsupported virtual account type: " + account.getClass().getName());
  }

  private UserVirtualAccountDetailsDTO toAccountDetails(UserVirtualAccount account)
  {
    return new UserVirtualAccountDetailsDTO(
      account.getId(),
      account.getUserAccountId(),
      account.getBalance(),
      account.getCurrency(),
      account.isActive(),
      account.getAccountType()
    );
  }

  private RentalProfileVirtualAccountDetailsDTO toAccountDetails(RentalProfileVirtualAccount account)
  {
    return new RentalProfileVirtualAccountDetailsDTO(
      account.getId(),
      account.getRentalProfileId(),
      account.getBalance(),
      account.getCurrency(),
      account.isActive(),
      account.getAccountType()
    );
  }

  private TenantVirtualAccountDetailsDTO toAccountDetails(TenantVirtualAccount account)
  {
    return new TenantVirtualAccountDetailsDTO(
      account.getId(),
      account.getTenantId(),
      account.getBalance(),
      account.getCurrency(),
      account.isActive(),
      account.getAccountType()
    );
  }

  private String generateReference()
  {
    return "VA-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
  }

  @Transactional
  public VirtualAccountDetailsDTO creditRentalProfileVirtualAccount(Long id, Long rentalProfileId, @Valid VirtualAccountTransactionDTO request, String reference)
  {
    if (reference == null || reference.isBlank())
    {
      throw new TantePayException("Credit reference is required.");
    }
    if (request.type() != VirtualAccountEntryType.CREDIT)
    {
      throw new TantePayException("Rental profile credit requires transaction type CREDIT.");
    }

    Utility.validateAmount(request.amount());

    VirtualAccount account = lockAccount(id);
    if (account instanceof RentalProfileVirtualAccount rentalAccount)
    {
      if (!rentalAccount.getRentalProfileId().equals(rentalProfileId))
      {
        throw new TantePayException("The provided rental profile ID does not match the virtual account's associated rental profile.");
      }
      if (!account.isActive())
      {
        throw new TantePayException("This virtual account is not active.");
      }
      validateCurrency(account, request);

      var existingEntry = virtualAccountEntryRepository.findByReference(reference);
      if (existingEntry.isPresent())
      {
        var entry = existingEntry.get();
        if (account.getId().equals(entry.getVirtualAccount().getId()) && entry.getType() == VirtualAccountEntryType.CREDIT)
        {
          throw new TantePayException("A credit entry with the provided reference already exists for this virtual account.");
        }
      }

      account.setBalance(account.getBalance().add(request.amount()));
      account = virtualAccountRepository.save(account);
      virtualAccountEntryService.recordEntry(account, VirtualAccountEntryType.CREDIT, request.amount(), null, reference);

      return toAccountDetails(account);
    }
    else
    {
      throw new TantePayException("The specified virtual account is not associated with a rental profile.");
    }
  }
}
