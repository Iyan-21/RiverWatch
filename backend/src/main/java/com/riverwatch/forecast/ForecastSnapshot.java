package com.riverwatch.forecast;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "forecast_snapshot")
public class ForecastSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "snapshot_id")
    private Long snapshotId;

    @Column(name = "barangay_id", nullable = false)
    private Long barangayId;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    /** Hourly values; entry i is the hour starting at periodStart + i hours. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hourly_precip_mm", nullable = false, columnDefinition = "jsonb")
    private List<Double> hourlyPrecipMm;

    @Column(nullable = false)
    private String source = "open-meteo";

    protected ForecastSnapshot() {}

    public ForecastSnapshot(Long barangayId, Instant fetchedAt, Instant periodStart, Instant periodEnd, List<Double> hourly) {
        this.barangayId = barangayId;
        this.fetchedAt = fetchedAt;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.hourlyPrecipMm = hourly;
    }

    public Long getSnapshotId() { return snapshotId; }
    public Long getBarangayId() { return barangayId; }
    public Instant getFetchedAt() { return fetchedAt; }
    public Instant getPeriodStart() { return periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public List<Double> getHourlyPrecipMm() { return hourlyPrecipMm; }
    public String getSource() { return source; }
}
