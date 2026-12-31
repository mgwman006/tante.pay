package pay.tante.tz.controllers;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pay.tante.tz.models.dtos.ApiResponse;
import pay.tante.tz.models.dtos.requests.VirtualAccountTransactionDTO;
import pay.tante.tz.models.dtos.responses.VirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.VirtualAccountEntryDetailsDTO;
import pay.tante.tz.models.dtos.responses.UserVirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.RentalProfileVirtualAccountDetailsDTO;
import pay.tante.tz.models.dtos.responses.TenantVirtualAccountDetailsDTO;
import pay.tante.tz.services.VirtualAccountEntryService;
import pay.tante.tz.services.VirtualAccountService;

import java.util.List;

@RestController
@RequestMapping("/v1/virtual-accounts")
@AllArgsConstructor
public class VirtualAccountController {
  private final VirtualAccountService virtualAccountService;
  private final VirtualAccountEntryService virtualAccountEntryService;

  @PostMapping("/user/{userAccountId}")
  public ResponseEntity<ApiResponse<UserVirtualAccountDetailsDTO>> createUserVirtualAccount(@PathVariable Long userAccountId)
  {
    UserVirtualAccountDetailsDTO response = virtualAccountService.getOrCreateUserVirtualAccount(userAccountId);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @GetMapping("/user/{userAccountId}")
  public ResponseEntity<ApiResponse<UserVirtualAccountDetailsDTO>> getUserVirtualAccount(@PathVariable Long userAccountId)
  {
    UserVirtualAccountDetailsDTO response = virtualAccountService.getAccountByUserAccountId(userAccountId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/rental-profile/{rentalProfileId}")
  public ResponseEntity<ApiResponse<RentalProfileVirtualAccountDetailsDTO>> createRentalProfileVirtualAccount(
    @PathVariable Long rentalProfileId)
  {
    RentalProfileVirtualAccountDetailsDTO response = virtualAccountService.getOrCreateRentalProfileAccount(rentalProfileId);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @GetMapping("/rental-profile/{rentalProfileId}")
  public ResponseEntity<ApiResponse<RentalProfileVirtualAccountDetailsDTO>> getRentalProfileVirtualAccount(
    @PathVariable Long rentalProfileId)
  {
    RentalProfileVirtualAccountDetailsDTO response = virtualAccountService.getAccountByRentalProfileId(rentalProfileId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/tenant/{tenantId}")
  public ResponseEntity<ApiResponse<TenantVirtualAccountDetailsDTO>> createTenantVirtualAccount(
    @PathVariable Long tenantId)
  {
    TenantVirtualAccountDetailsDTO response = virtualAccountService.getOrCreateTenantAccount(tenantId);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @GetMapping("/tenant/{tenantId}")
  public ResponseEntity<ApiResponse<TenantVirtualAccountDetailsDTO>> getTenantVirtualAccount(
    @PathVariable Long tenantId)
  {
    TenantVirtualAccountDetailsDTO response = virtualAccountService.getAccountByTenantId(tenantId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping("/{id}/entries")
  public ResponseEntity<ApiResponse<List<VirtualAccountEntryDetailsDTO>>> getVirtualAccountEntries(@PathVariable Long id)
  {
    List<VirtualAccountEntryDetailsDTO> response = virtualAccountEntryService.getEntriesByVirtualAccountId(id);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/deposit")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> depositVirtualAccount(
    @PathVariable Long id,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.deposit(id, request);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/withdraw")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> withdrawVirtualAccount(
    @PathVariable Long id,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.withdraw(id, request);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/credit/rental-profile/{rentalProfileId}")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> creditRentalProfileVirtualAccount(
    @PathVariable Long id,
    @PathVariable Long rentalProfileId,
    @RequestParam String reference,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.creditRentalProfileVirtualAccount(id, rentalProfileId, request, reference);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }
}
