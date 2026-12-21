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
import pay.tante.tz.services.VirtualAccountService;

import java.util.List;

@RestController
@RequestMapping("/v1/virtual-accounts")
@AllArgsConstructor
public class VirtualAccountController {
  private final VirtualAccountService virtualAccountService;

  @PostMapping("/{userAccountId}")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> createVirtualAccount(@PathVariable Long userAccountId)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.getOrCreateAccount(userAccountId);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(response, HttpStatus.CREATED.value()));
  }

  @GetMapping("/{userAccountId}")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> getVirtualAccount(@PathVariable Long userAccountId)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.getAccount(userAccountId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @GetMapping("/{id}/entries")
  public ResponseEntity<ApiResponse<List<VirtualAccountEntryDetailsDTO>>> getVirtualAccountEntries(@PathVariable Long id)
  {
    List<VirtualAccountEntryDetailsDTO> response = virtualAccountService.getEntries(id);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/top-up")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> topUpVirtualAccount(
    @PathVariable Long id,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.topUp(id, request);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/debit")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> debitVirtualAccount(
    @PathVariable Long id,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.debit(id, request);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }

  @PostMapping("/{id}/credit")
  public ResponseEntity<ApiResponse<VirtualAccountDetailsDTO>> creditVirtualAccount(
    @PathVariable Long id,
    @Valid @RequestBody VirtualAccountTransactionDTO request)
  {
    VirtualAccountDetailsDTO response = virtualAccountService.credit(id, request);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }
}
