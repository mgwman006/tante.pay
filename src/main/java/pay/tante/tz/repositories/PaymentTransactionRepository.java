package pay.tante.tz.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pay.tante.tz.enums.PaymentTransactionStatus;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.models.entities.PaymentTransaction;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
  Optional<PaymentTransaction> findByExternalTransactionId(String externalTransactionId);
  List<PaymentTransaction> findByPaymentIntentIdOrderByInitiatedAtDesc(Long paymentIntentId);
  List<PaymentTransaction> findByPaymentIntentAndStatusNot(PaymentIntent paymentIntent, PaymentTransactionStatus status);
  List<PaymentTransaction> findByStatus(PaymentTransactionStatus status);
}
