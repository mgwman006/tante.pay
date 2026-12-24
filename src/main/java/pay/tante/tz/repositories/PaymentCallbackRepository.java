package pay.tante.tz.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pay.tante.tz.enums.PaymentCallbackStatus;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.entities.PaymentCallback;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentCallbackRepository extends JpaRepository<PaymentCallback, Long> {
  Optional<PaymentCallback> findByProviderAndProviderTransactionId(
    PaymentProviderType provider,
    String providerTransactionId
  );

  List<PaymentCallback> findByStatus(PaymentCallbackStatus status);
}
