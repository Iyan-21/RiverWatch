package com.riverwatch.alert;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AlertDeliveryRepository extends JpaRepository<AlertDelivery, Long> {
    List<AlertDelivery> findByAlertIdOrderByDeliveryIdAsc(Long alertId);
    List<AlertDelivery> findByStatus(String status);
    long countByAlertIdAndStatus(Long alertId, String status);
    long countByAlertId(Long alertId);
    List<AlertDelivery> findByAlertIdInAndHouseholdId(List<Long> alertIds, Long householdId);
}
