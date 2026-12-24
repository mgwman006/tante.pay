package pay.tante.tz.services.gateways.helpers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import pay.tante.tz.enums.PaymentCallbackOutcome;
import pay.tante.tz.enums.PaymentProviderType;
import pay.tante.tz.models.dtos.providers.ProviderCallbackDTO;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCallbackRequest;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class AzamPayCallbackMapper {
  private final ObjectMapper objectMapper;

  public AzamPayCallbackMapper(ObjectMapper objectMapper)
  {
    this.objectMapper = objectMapper;
  }

  public ProviderCallbackDTO map(AzamPayCallbackRequest callback)
  {
    String providerTransactionId = callback.transid();
    if (providerTransactionId == null || providerTransactionId.isBlank())
    {
      providerTransactionId = "UNKNOWN-AZAM-" + UUID.randomUUID();
    }

    String reference = callback.externalreference();
    String merchantReference = callback.reference();

    return new ProviderCallbackDTO(
      PaymentProviderType.AZAM_PESA,
      providerTransactionId,
      reference,
      merchantReference,
      mapOutcome(callback.transactionstatus()),
      parseAmount(callback.amount()),
      callback.msisdn(),
      callback.message(),
      serialize(callback)
    );
  }

  private PaymentCallbackOutcome mapOutcome(String status)
  {
    if (status == null) {
      return PaymentCallbackOutcome.UNKNOWN;
    }

    return switch (status.trim().toLowerCase()) {
      case "success", "successful", "completed", "paid" -> PaymentCallbackOutcome.SUCCESS;
      case "failure", "failed", "rejected", "cancelled", "canceled" -> PaymentCallbackOutcome.FAILED;
      case "pending", "processing" -> PaymentCallbackOutcome.PENDING;
      default -> PaymentCallbackOutcome.UNKNOWN;
    };
  }

  private BigDecimal parseAmount(String amount) {
    if (amount == null || amount.isBlank()) {
      return null;
    }

    try {
      return new BigDecimal(amount);
    } catch (NumberFormatException exception) {
      return null;
    }
  }

  private String serialize(AzamPayCallbackRequest callback)
  {
    try
    {
      return objectMapper.writeValueAsString(callback);
    }
    catch (JsonProcessingException exception) {
      throw new IllegalStateException("Could not serialize AzamPay callback", exception);
    }
  }
}
