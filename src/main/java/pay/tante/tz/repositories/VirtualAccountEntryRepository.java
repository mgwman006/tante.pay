package pay.tante.tz.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import pay.tante.tz.models.entities.VirtualAccountEntry;

import java.util.List;
import java.util.Optional;

@Repository
public interface VirtualAccountEntryRepository extends JpaRepository<VirtualAccountEntry, Long> {
  // A locking read sees the latest committed entry even under MySQL REPEATABLE READ.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<VirtualAccountEntry> findByReference(String reference);

  List<VirtualAccountEntry> findByVirtualAccountIdOrderByEntryDateDesc(Long virtualAccountId);
}
