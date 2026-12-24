package pay.tante.tz.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.enums.PaymentTransactionChannel;
import pay.tante.tz.enums.PaymentTransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction extends BaseEntity {

  @Column(nullable = false)
  private String accountNumber;

  private String reference = "";

  @Column(nullable = false)
  private PaymentTransactionChannel channel;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PaymentProviderType provider;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 5)
  private Currency currency;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PaymentTransactionStatus status = PaymentTransactionStatus.PENDING;

  @Column(name = "provider_transaction_id")
  private String providerTransactionId;

  @Column(length = 1000)
  private String failureReason;

  @Column(length = 10000)
  private String message;

  @Column(nullable = false)
  private LocalDateTime initiatedAt;

  @Column
  private LocalDateTime processedAt;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "payment_intent_id", nullable = false)
  private PaymentIntent paymentIntent;
}
