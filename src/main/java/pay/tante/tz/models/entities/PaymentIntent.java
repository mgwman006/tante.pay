package pay.tante.tz.models.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.PaymentIntentStatus;
import pay.tante.tz.enums.TanteService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment_intents")
public class PaymentIntent extends BaseEntity {

  @Column(nullable = false)
  Long userAccountId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 100)
  TanteService service = TanteService.INVALID;

  @Column(nullable = false)
  private String serviceReferenceNumber;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 5)
  private Currency currency = Currency.TZS;

  @Column(nullable = false)
  private String callbackUrl;

  @Column(nullable = false)
  private String paymentLink;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  PaymentIntentStatus status = PaymentIntentStatus.PENDING;

  @Column(nullable = false)
  LocalDateTime createdAt;

  @Column(nullable = false)
  LocalDateTime expiresAt;

  LocalDateTime paidAt;

  LocalDateTime refundedAt;

  private boolean isInitiatorServiceNotified = false;

  @OneToMany(mappedBy = "paymentIntent", cascade = CascadeType.ALL, orphanRemoval = true)
  public List<PaymentTransaction> paymentTransactions = new ArrayList<>();

  public void addPaymentTransaction(PaymentTransaction paymentTransaction)
  {
    paymentTransactions.add(paymentTransaction);
    paymentTransaction.setPaymentIntent(this);
  }
}