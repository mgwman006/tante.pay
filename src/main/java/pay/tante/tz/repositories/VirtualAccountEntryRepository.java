package pay.tante.tz.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pay.tante.tz.models.entities.VirtualAccountEntry;

import java.util.List;

@Repository
public interface VirtualAccountEntryRepository extends JpaRepository<VirtualAccountEntry, Long> {
  List<VirtualAccountEntry> findByVirtualAccountIdOrderByEntryDateDesc(Long virtualAccountId);
}
