package pay.tante.tz.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pay.tante.tz.enums.PaymentCallbackOutcome;
import pay.tante.tz.enums.PaymentCallbackStatus;
import pay.tante.tz.enums.PaymentProviderType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment_callbacks")
public class PaymentCallback extends BaseEntity {
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PaymentProviderType provider;

  @Column(name = "provider_transaction_id", nullable = false, length = 255)
  private String providerTransactionId;

  @Column(length = 255)
  private String reference;

  @Column(length = 255)
  private String merchantReference;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PaymentCallbackOutcome outcome;

  @Column(precision = 12, scale = 2)
  private BigDecimal amount;

  @Column(length = 100)
  private String accountNumber;

  @Column(length = 1000)
  private String message;

  @Lob
  @Column(nullable = false, columnDefinition = "LONGTEXT")
  private String rawPayload;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PaymentCallbackStatus status = PaymentCallbackStatus.PENDING;

  @Column(nullable = false)
  private LocalDateTime receivedAt;

  @Column(nullable = false)
  private LocalDateTime expiresAt;

  private LocalDateTime processedAt;

  @Column(nullable = false)
  private int attemptCount;

  @Column(length = 1000)
  private String processingError;
}
