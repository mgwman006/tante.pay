package pay.tante.tz.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pay.tante.tz.models.entities.VirtualAccount;
import pay.tante.tz.models.entities.UserVirtualAccount;
import pay.tante.tz.models.entities.RentalProfileVirtualAccount;
import pay.tante.tz.models.entities.TenantVirtualAccount;

import java.util.Optional;

@Repository
public interface VirtualAccountRepository extends JpaRepository<VirtualAccount, Long> {
  @Query("select va from UserVirtualAccount va where va.userAccountId = :userAccountId")
  Optional<UserVirtualAccount> findByUserAccountId(@Param("userAccountId") Long userAccountId);

  @Query("select va from RentalProfileVirtualAccount va where va.rentalProfileId = :rentalProfileId")
  Optional<RentalProfileVirtualAccount> findByRentalProfileId(@Param("rentalProfileId") Long rentalProfileId);

  @Query("select va from TenantVirtualAccount va where va.tenantId = :tenantId")
  Optional<TenantVirtualAccount> findByTenantId(@Param("tenantId") Long tenantId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select va from VirtualAccount va where va.id = :id")
  Optional<VirtualAccount> findByIdForUpdate(@Param("id") Long id);
}
