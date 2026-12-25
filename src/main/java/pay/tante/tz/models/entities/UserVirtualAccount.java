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
@DiscriminatorValue("USER")
public class UserVirtualAccount extends VirtualAccount {
  @Column(name = "user_account_id", unique = true)
  private Long userAccountId;

  @Override
  public VirtualAccountType getAccountType()
  {
    return VirtualAccountType.USER;
  }
}
