package pay.tante.tz.controllers;

import lombok.AllArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pay.tante.tz.models.dtos.ApiResponse;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;
import pay.tante.tz.models.dtos.requests.InitiatePaymentDTO;
import pay.tante.tz.models.dtos.responses.PaymentTransactionDetailsDTO;
import pay.tante.tz.services.PaymentTransactionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payment/transactions")
@AllArgsConstructor
public class PaymentTransactionController
{
  private final PaymentTransactionService paymentTransactionService;

  /**
   * Initiate a payment transaction
   * @param paymentDTO The payment initiation request
   * @return Created payment transaction
   */
  @PostMapping("/initiate")
  public ResponseEntity<ApiResponse<PaymentTransactionDetailsDTO>> initiatePayment(@Valid @RequestBody InitiatePaymentDTO paymentDTO)
  {
    PaymentTransactionDetailsDTO transaction = paymentTransactionService.initiatePayment(paymentDTO);
    return ResponseEntity.status(HttpStatus.CREATED)
      .body(ApiResponse.success(transaction, HttpStatus.CREATED.value()));
  }

  /**
   * Get payment transaction details by ID
   * @param transactionId The payment transaction ID
   * @return Payment transaction details
   */
  @GetMapping("/{transactionId}")
  public ResponseEntity<ApiResponse<PaymentTransactionDetailsDTO>> getTransaction(@PathVariable Long transactionId)
  {
    PaymentTransactionDetailsDTO paymentTransactionDetailsDTO = paymentTransactionService.getTransactionById(transactionId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(paymentTransactionDetailsDTO, HttpStatus.OK.value()));
  }

  /**
   * Get payment transaction history by external transaction ID
   * @param externalTransactionId The external transaction ID (from payment provider)
   * @return Payment transaction details
   */
  @GetMapping("/external/{externalTransactionId}")
  public ResponseEntity<ApiResponse<PaymentTransactionDetailsDTO>> getTransactionByExternalId(@PathVariable String externalTransactionId)
  {
    PaymentTransactionDetailsDTO paymentTransactionDetailsDTO = paymentTransactionService.getTransactionByExternalId(externalTransactionId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(paymentTransactionDetailsDTO, HttpStatus.OK.value()));
  }

  /**
   * Get all payment transactions for payment intent
   * @param paymentIntentId The payment intent ID
   * @return List of payment transactions
   */
  @GetMapping("/intent/{paymentIntentId}")
  public ResponseEntity<ApiResponse<List<PaymentTransactionDetailsDTO>>> getTransactionsByPaymentIntent(@PathVariable Long paymentIntentId)
  {
    List<PaymentTransactionDetailsDTO> transactions = paymentTransactionService.getTransactionsByPaymentIntent(paymentIntentId);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(transactions, HttpStatus.OK.value()));
  }

  /**
   * Handle AzamPay callback for payment confirmation
   * @param callbackRequest The callback request from AzamPay
   */
  @PostMapping("/callback/azampay")
  public ResponseEntity<ApiResponse<Void>> handleAzamPayCallback(@RequestBody AzamPayCallbackRequest callbackRequest)
  {
    paymentTransactionService.handleAzamPayCallback(callbackRequest);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(null, HttpStatus.OK.value()));
  }

  /**
   * Process payment using a virtual account
   * @param serviceReferenceNumber The payment intent service reference number
   * @return Payment transaction details after successful payment
   */
  @PostMapping("/virtual-account/pay/{serviceReferenceNumber}")
  public ResponseEntity<ApiResponse<PaymentTransactionDetailsDTO>> payWithVirtualAccount(@PathVariable String serviceReferenceNumber)
  {
    PaymentTransactionDetailsDTO response = paymentTransactionService.payWithVirtualAccount(serviceReferenceNumber);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }
}
