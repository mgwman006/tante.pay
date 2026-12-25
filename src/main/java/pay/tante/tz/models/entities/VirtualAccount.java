package pay.tante.tz.models.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pay.tante.tz.enums.Currency;
import pay.tante.tz.enums.VirtualAccountType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "virtual_accounts")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "account_type", discriminatorType = DiscriminatorType.STRING, length = 30)
public abstract class VirtualAccount extends BaseEntity {
  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal balance = BigDecimal.ZERO;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 5)
  private Currency currency = Currency.TZS;

  @Column(nullable = false)
  private boolean active = true;

  @OneToMany(mappedBy = "virtualAccount", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<VirtualAccountEntry> entries = new ArrayList<>();

  @Transient
  public abstract VirtualAccountType getAccountType();
}
