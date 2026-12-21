package pay.tante.tz.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pay.tante.tz.models.dtos.requests.InitiatePaymentDTO;
import pay.tante.tz.models.entities.PaymentTransaction;
import pay.tante.tz.repositories.PaymentTransactionRepository;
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
  public ResponseEntity<PaymentTransaction> getTransaction(@PathVariable Long transactionId)
  {
     paymentTransactionService.findById(transactionId)
      .map(ResponseEntity::ok)
      .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Get payment transaction history by external transaction ID
   * @param externalTransactionId The external transaction ID (from payment provider)
   * @return Payment transaction details
   */
  @GetMapping("/external/{externalTransactionId}")
  public ResponseEntity<PaymentTransaction> getTransactionByExternalId(@PathVariable String externalTransactionId)
  {
    return paymentTransactionService.findByExternalTransactionId(externalTransactionId)
      .map(ResponseEntity::ok)
      .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Get all payment transactions for a payment intent
   * @param paymentIntentId The payment intent ID
   * @return List of payment transactions
   */
  @GetMapping("/intent/{paymentIntentId}")
  public ResponseEntity<List<PaymentTransaction>> getTransactionsByPaymentIntent(@PathVariable Long paymentIntentId)
  {
    List<PaymentTransaction> transactions = paymentTransactionService.findByPaymentIntentIdOrderByInitiatedAtDesc(paymentIntentId);
    return ResponseEntity.ok(transactions);
  }
}
