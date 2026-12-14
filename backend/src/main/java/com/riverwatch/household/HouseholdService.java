package com.riverwatch.household;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.common.ApiException;
import com.riverwatch.common.AuditService;
import com.riverwatch.telegram.TelegramClient;
import com.riverwatch.user.UserAccountRepository;
import com.riverwatch.zone.FloodZone;
import com.riverwatch.zone.FloodZoneRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-016 to FR-019: a resident's household profile and Telegram link. One household per resident account. */
@Service
public class HouseholdService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RNG = new SecureRandom();

    private final HouseholdRepository repo;
    private final FloodZoneRepository zones;
    private final UserAccountRepository users;
    private final TelegramClient telegram;
    private final AuditService audit;

    public HouseholdService(HouseholdRepository repo, FloodZoneRepository zones, UserAccountRepository users,
                            TelegramClient telegram, AuditService audit) {
        this.repo = repo;
        this.zones = zones;
        this.users = users;
        this.telegram = telegram;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public HouseholdResponse get(AuthUser me) {
        Household h = repo.findByUserId(me.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "You have not registered your household yet."));
        return toResponse(h);
    }

    /** Create or update the caller's own household. The zone must belong to the resident's barangay. */
    @Transactional
    public HouseholdResponse save(AuthUser me, HouseholdRequest req) {
        FloodZone zone = zones.findByZoneIdAndBarangayId(req.zoneId(), me.barangayId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Please correct the highlighted fields.",
                        Map.of("zoneId", "Choose a zone from your barangay.")));
        Household h = repo.findByUserId(me.userId()).orElseGet(() -> new Household(me.userId(), me.barangayId()));
        boolean isNew = h.getHouseholdId() == null;
        h.setHouseholdName(req.householdName().trim());
        h.setAddressDescription(req.addressDescription().trim());
        h.setZoneId(zone.getZoneId());
        h.setMemberCount(req.memberCount());
        h.setContactNumber(req.contactNumber().trim());
        if (req.notifyEnabled() != null) h.setNotifyEnabled(req.notifyEnabled());
        h.touch();
        h = repo.save(h);
        audit.record(me.userId(), isNew ? "HOUSEHOLD_REGISTERED" : "HOUSEHOLD_UPDATED", h.getHouseholdName());
        return toResponse(h);
    }

    public record LinkInfo(String code, Instant expiresAt, String botUsername, String deepLink, boolean telegramConfigured) {}

    /** FR-018: issue a fresh one-time code (valid 10 minutes). Any older code stops working. */
    @Transactional
    public LinkInfo createLinkCode(AuthUser me) {
        Household h = repo.findByUserId(me.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Register your household first."));
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(CODE_CHARS.charAt(RNG.nextInt(CODE_CHARS.length())));
            code = sb.toString();
        } while (repo.existsByLinkCode(code));
        Instant exp = Instant.now().plus(10, ChronoUnit.MINUTES);
        h.setLinkCode(code);
        h.setLinkCodeExpiresAt(exp);
        repo.save(h);
        String bot = telegram.botUsername();
        return new LinkInfo(code, exp, bot, bot == null ? null : "https://t.me/" + bot + "?start=" + code, telegram.enabled());
    }

    @Transactional
    public HouseholdResponse unlink(AuthUser me) {
        Household h = repo.findByUserId(me.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "You have not registered your household yet."));
        h.setTelegramChatId(null);
        h.setLinkCode(null);
        h.setLinkCodeExpiresAt(null);
        h.touch();
        audit.record(me.userId(), "TELEGRAM_UNLINKED", h.getHouseholdName());
        return toResponse(repo.save(h));
    }

    /** Officer view of the barangay's households (FR-020). Read-only. */
    @Transactional(readOnly = true)
    public OfficerHouseholdPage officerList(AuthUser me, int page, int size) {
        int pageNumber = Math.max(0, page);
        int pageSize = Math.min(100, Math.max(1, size));
        Map<Long, String> zoneNames = new java.util.HashMap<>();
        zones.findByBarangayIdOrderByNameAsc(me.barangayId()).forEach(z -> zoneNames.put(z.getZoneId(), z.getName()));
        Page<Household> result = repo.findByBarangayId(me.barangayId(),
                PageRequest.of(pageNumber, pageSize, Sort.by("householdName").ascending()));
        List<OfficerHouseholdRow> items = result.getContent().stream().map(h -> officerRow(h, zoneNames)).toList();
        return new OfficerHouseholdPage(items, result.getNumber(), result.getSize(), result.getTotalElements(),
                repo.countRecipients(me.barangayId()));
    }

    /** FR-016: an officer verifies or rejects a household of their own barangay. */
    @Transactional
    public OfficerHouseholdRow verify(AuthUser me, Long householdId, String status) {
        if (!"VERIFIED".equals(status) && !"REJECTED".equals(status) && !"PENDING".equals(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Status must be VERIFIED, REJECTED or PENDING.");
        }
        Household h = repo.findById(householdId).filter(x -> x.getBarangayId().equals(me.barangayId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Household not found."));
        h.setVerificationStatus(status);
        h.touch();
        repo.save(h);
        audit.record(me.userId(), "HOUSEHOLD_" + status, h.getHouseholdName());
        Map<Long, String> zoneNames = new java.util.HashMap<>();
        zones.findByBarangayIdOrderByNameAsc(me.barangayId()).forEach(z -> zoneNames.put(z.getZoneId(), z.getName()));
        return officerRow(h, zoneNames);
    }

    /** Called by the Telegram poller when a user sends "/start CODE". Returns the household name or null. */
    @Transactional
    public String completeLink(String code, long chatId) {
        Household h = repo.findByLinkCode(code.trim().toUpperCase()).orElse(null);
        if (h == null || h.getLinkCodeExpiresAt() == null || h.getLinkCodeExpiresAt().isBefore(Instant.now())) return null;
        repo.findByTelegramChatId(chatId).ifPresent(other -> {
            if (!other.getHouseholdId().equals(h.getHouseholdId())) {
                other.setTelegramChatId(null); // a chat can serve only one household
                repo.saveAndFlush(other);
            }
        });
        h.setTelegramChatId(chatId);
        h.setLinkCode(null);
        h.setLinkCodeExpiresAt(null);
        h.touch();
        repo.save(h);
        audit.record(h.getUserId(), "TELEGRAM_LINKED", h.getHouseholdName());
        return h.getHouseholdName();
    }

    private HouseholdResponse toResponse(Household h) {
        String zoneName = zones.findById(h.getZoneId()).map(FloodZone::getName).orElse("-");
        return new HouseholdResponse(h.getHouseholdId(), h.getHouseholdName(), h.getAddressDescription(), h.getZoneId(),
                zoneName, h.getMemberCount(), h.getContactNumber(), h.isNotifyEnabled(),
                h.getTelegramChatId() != null, h.getVerificationStatus(), h.getUpdatedAt());
    }

    private OfficerHouseholdRow officerRow(Household h, Map<Long, String> zoneNames) {
        return new OfficerHouseholdRow(h.getHouseholdId(), h.getHouseholdName(),
                users.findById(h.getUserId()).map(u -> u.getFullName()).orElse("-"),
                h.getAddressDescription(), zoneNames.getOrDefault(h.getZoneId(), "-"), h.getMemberCount(),
                h.getContactNumber(), h.getTelegramChatId() != null, h.isNotifyEnabled(), h.getVerificationStatus());
    }
}
