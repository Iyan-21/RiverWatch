package com.riverwatch.forecast;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ForecastSnapshotRepository extends JpaRepository<ForecastSnapshot, Long> {
    Optional<ForecastSnapshot> findFirstByBarangayIdOrderByFetchedAtDesc(Long barangayId);

    /** Old snapshots are not needed once alerts have copied what they use. Alerts keep snapshot_id, so keep referenced rows. */
    @Modifying
    @Query("delete from ForecastSnapshot s where s.fetchedAt < :before and s.snapshotId not in "
            + "(select a.snapshotId from Alert a where a.snapshotId is not null)")
    int deleteOlderThan(Instant before);
}
