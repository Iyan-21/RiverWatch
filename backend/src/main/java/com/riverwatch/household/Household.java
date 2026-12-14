package com.riverwatch.household;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "household")
public class Household {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "household_id")
    private Long householdId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "barangay_id", nullable = false)
    private Long barangayId;

    @Column(name = "zone_id", nullable = false)
    private Long zoneId;

    @Column(name = "household_name", nullable = false)
    private String householdName;

    @Column(name = "address_description", nullable = false)
    private String addressDescription;

    @Column(name = "member_count", nullable = false)
    private int memberCount;

    @Column(name = "contact_number", nullable = false)
    private String contactNumber;

    @Column(name = "telegram_chat_id")
    private Long telegramChatId;

    @Column(name = "notify_enabled", nullable = false)
    private boolean notifyEnabled = true;

    @Column(name = "link_code")
    private String linkCode;

    @Column(name = "link_code_expires_at")
    private Instant linkCodeExpiresAt;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Household() {}
    public Household(Long userId, Long barangayId) { this.userId = userId; this.barangayId = barangayId; }

    public Long getHouseholdId() { return householdId; }
    public Long getUserId() { return userId; }
    public Long getBarangayId() { return barangayId; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long v) { this.zoneId = v; }
    public String getHouseholdName() { return householdName; }
    public void setHouseholdName(String v) { this.householdName = v; }
    public String getAddressDescription() { return addressDescription; }
    public void setAddressDescription(String v) { this.addressDescription = v; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int v) { this.memberCount = v; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String v) { this.contactNumber = v; }
    public Long getTelegramChatId() { return telegramChatId; }
    public void setTelegramChatId(Long v) { this.telegramChatId = v; }
    public boolean isNotifyEnabled() { return notifyEnabled; }
    public void setNotifyEnabled(boolean v) { this.notifyEnabled = v; }
    public String getLinkCode() { return linkCode; }
    public void setLinkCode(String v) { this.linkCode = v; }
    public Instant getLinkCodeExpiresAt() { return linkCodeExpiresAt; }
    public void setLinkCodeExpiresAt(Instant v) { this.linkCodeExpiresAt = v; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String v) { this.verificationStatus = v; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch() { this.updatedAt = Instant.now(); }
}
