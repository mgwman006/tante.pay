package pay.tante.tz.models.dtos.responses;

import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.VirtualAccountType;

import java.math.BigDecimal;

@Schema(
  oneOf = {UserVirtualAccountDetailsDTO.class, RentalProfileVirtualAccountDetailsDTO.class},
  discriminatorProperty = "accountType",
  discriminatorMapping = {
    @DiscriminatorMapping(value = "USER", schema = UserVirtualAccountDetailsDTO.class),
    @DiscriminatorMapping(value = "RENTAL_PROFILE", schema = RentalProfileVirtualAccountDetailsDTO.class)
  }
)
public interface VirtualAccountDetailsDTO {
  Long id();
  BigDecimal balance();
  Currency currency();
  boolean active();
  VirtualAccountType accountType();
}
