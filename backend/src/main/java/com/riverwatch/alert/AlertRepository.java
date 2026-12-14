package com.riverwatch.alert;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    Optional<Alert> findFirstByBarangayIdOrderByTriggeredAtDesc(Long barangayId);
    Page<Alert> findByBarangayId(Long barangayId, Pageable page);
    Page<Alert> findByBarangayIdAndTriggeredAtAfter(Long barangayId, java.time.Instant after, Pageable page);
    Optional<Alert> findByAlertIdAndBarangayId(Long alertId, Long barangayId);
    List<Alert> findByStatus(String status);
    long countByBarangayId(Long barangayId);
}
