package com.riverwatch.zone;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FloodZoneRepository extends JpaRepository<FloodZone, Long> {
    List<FloodZone> findByBarangayIdOrderByNameAsc(Long barangayId);
    Optional<FloodZone> findByZoneIdAndBarangayId(Long zoneId, Long barangayId);
    boolean existsByBarangayIdAndNameIgnoreCase(Long barangayId, String name);
    boolean existsByBarangayIdAndNameIgnoreCaseAndZoneIdNot(Long barangayId, String name, Long zoneId);
}
