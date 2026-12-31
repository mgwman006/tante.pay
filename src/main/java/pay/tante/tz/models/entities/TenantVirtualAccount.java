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
@DiscriminatorValue("TENANT")
public class TenantVirtualAccount extends VirtualAccount {
  @Column(name = "tenant_id", unique = true)
  private Long tenantId;

  @Override
  public VirtualAccountType getAccountType()
  {
    return VirtualAccountType.TENANT;
  }
}
