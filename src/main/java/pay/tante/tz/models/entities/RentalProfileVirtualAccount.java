package pay.tante.tz.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;
import pay.tante.tz.enums.VirtualAccountType;

@Getter
@Setter
@Entity
@DiscriminatorValue("RENTAL_PROFILE")
public class RentalProfileVirtualAccount extends VirtualAccount {
  @Column(name = "rental_profile_id", unique = true)
  private Long rentalProfileId;

  @Override
  public VirtualAccountType getAccountType()
  {
    return VirtualAccountType.RENTAL_PROFILE;
  }
}
