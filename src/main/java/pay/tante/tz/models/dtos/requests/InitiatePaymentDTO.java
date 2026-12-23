package pay.tante.tz.models.dtos.requests;

import pay.tante.tz.enums.PaymentProviderType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record InitiatePaymentDTO(
  @NotNull @Positive Long intentId,
  @NotBlank @Size(max = 255) String accountNumber,
  @NotNull PaymentProviderType provider
) {
}
