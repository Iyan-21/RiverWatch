package com.riverwatch.threshold;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RainfallThresholdRepository extends JpaRepository<RainfallThreshold, Long> {
    List<RainfallThreshold> findByBarangayIdOrderByRainfallMmAscNameAsc(Long barangayId);
    List<RainfallThreshold> findByBarangayIdAndActiveTrue(Long barangayId);
    Optional<RainfallThreshold> findByThresholdIdAndBarangayId(Long thresholdId, Long barangayId);
    boolean existsByBarangayIdAndNameIgnoreCase(Long barangayId, String name);
    boolean existsByBarangayIdAndNameIgnoreCaseAndThresholdIdNot(Long barangayId, String name, Long thresholdId);
    long countByBarangayId(Long barangayId);
}
