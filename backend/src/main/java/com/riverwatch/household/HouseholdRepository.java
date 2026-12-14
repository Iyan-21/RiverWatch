package com.riverwatch.household;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HouseholdRepository extends JpaRepository<Household, Long> {
    Optional<Household> findByUserId(Long userId);
    Optional<Household> findByLinkCode(String code);
    boolean existsByLinkCode(String code);
    long countByZoneId(Long zoneId);
    Page<Household> findByBarangayId(Long barangayId, Pageable pageable);

    /** Households that should receive Telegram alerts: verified by an officer, linked and notifications on (FR-023). */
    @Query("select h from Household h where h.barangayId = :barangayId and h.notifyEnabled = true "
            + "and h.telegramChatId is not null and h.verificationStatus = 'VERIFIED'")
    List<Household> findRecipients(Long barangayId);

    @Query("select count(h) from Household h where h.barangayId = :barangayId and h.notifyEnabled = true "
            + "and h.telegramChatId is not null and h.verificationStatus = 'VERIFIED'")
    long countRecipients(Long barangayId);

    Optional<Household> findByTelegramChatId(Long chatId);
}
