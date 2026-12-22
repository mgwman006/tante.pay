package pay.tante.tz.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pay.tante.tz.models.dtos.ApiResponse;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayPaymentPartner;
import pay.tante.tz.models.dtos.requests.InitiatePaymentDTO;
import pay.tante.tz.models.dtos.responses.PaymentIntentDetailsDTO;
import pay.tante.tz.models.dtos.responses.PaymentTransactionDetailsDTO;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.providers.azampay.AzamPayCheckoutClient;
import pay.tante.tz.services.PaymentTransactionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payment/transactions")
@AllArgsConstructor
public class PaymentTransactionController
{
  private final PaymentTransactionService paymentTransactionService;
  private final AzamPayCheckoutClient azamPayCheckoutClient;

  @GetMapping("/partners")
  public ResponseEntity<ApiResponse<List<AzamPayPaymentPartner>>> getPaymentPartners()
  {
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(azamPayCheckoutClient.getPaymentPartners(), HttpStatus.OK.value()));
  }

  /**
   * Initiate a payment transaction
   * @param paymentDTO The payment initiation request
   * @return Created payment transaction
   */
  @PostMapping("/initiate")
  public ResponseEntity<PaymentTransaction> initiatePayment(@RequestBody InitiatePaymentDTO paymentDTO)
  {
    PaymentTransaction transaction = paymentTransactionService.initiatePayment(paymentDTO);
    return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
  }

  /**
   * Get payment transaction details by ID
   * @param transactionId The payment transaction ID
   * @return Payment transaction details
   */
  @GetMapping("/{transactionId}")
  public ResponseEntity<PaymentTransactionDetailsDTO> getTransaction(@PathVariable Long transactionId)
  {
    return paymentTransactionService.getTransactionById(transactionId)
      .map(ResponseEntity::ok)
      .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Get payment transaction history by external transaction ID
   * @param externalTransactionId The external transaction ID (from payment provider)
   * @return Payment transaction details
   */
  @GetMapping("/external/{externalTransactionId}")
  public ResponseEntity<PaymentTransactionDetailsDTO> getTransactionByExternalId(@PathVariable String externalTransactionId)
  {
    return paymentTransactionService.getTransactionByExternalId(externalTransactionId)
      .map(ResponseEntity::ok)
      .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Get all payment transactions for payment intent
   * @param paymentIntentId The payment intent ID
   * @return List of payment transactions
   */
  @GetMapping("/intent/{paymentIntentId}")
  public ResponseEntity<List<PaymentTransactionDetailsDTO>> getTransactionsByPaymentIntent(@PathVariable Long paymentIntentId)
  {
    List<PaymentTransactionDetailsDTO> transactions = paymentTransactionService.getTransactionsByPaymentIntent(paymentIntentId);
    return ResponseEntity.ok(transactions);
  }

  /**
   * Handle AzamPay callback for payment confirmation
   * @param callbackRequest The callback request from AzamPay
   */
  @PostMapping("/callback/azampay")
  public ResponseEntity<Void> handleAzamPayCallback(@RequestBody AzamPayCallbackRequest callbackRequest)
  {
    paymentTransactionService.handleAzamPayCallback(callbackRequest);
    return ResponseEntity.ok().build();
  }

  /**
   * Process payment using virtual account
   * @param serviceReferenceNumber The payment intent service reference number
   * @return Payment intent details after successful payment
   */
  @PostMapping("/virtual-account/pay/{serviceReferenceNumber}")
  public ResponseEntity<ApiResponse<PaymentIntentDetailsDTO>> payWithVirtualAccount(@PathVariable String serviceReferenceNumber)
  {
    PaymentIntentDetailsDTO response = paymentTransactionService.payWithVirtualAccount(serviceReferenceNumber);
    return ResponseEntity.status(HttpStatus.OK)
      .body(ApiResponse.success(response, HttpStatus.OK.value()));
  }
}
