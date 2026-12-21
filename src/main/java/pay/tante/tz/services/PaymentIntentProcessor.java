package pay.tante.tz.services;

import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentIntentStatus;
import pay.tante.tz.models.entities.PaymentIntent;
import pay.tante.tz.repositories.PaymentIntentRepository;

import java.util.List;

@Component
@AllArgsConstructor
public class PaymentIntentProcessor
{
  private final PaymentIntentRepository paymentIntentRepository;

  @Scheduled(fixedDelayString = "${payment.processor.timer.delay.in.ms}")
  public void processPendingIntents()
  {
    List<PaymentIntent> paymentIntents = paymentIntentRepository.findByStatus(PaymentIntentStatus.PENDING);
  }
}
