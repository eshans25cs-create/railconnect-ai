package com.railconnectai.availability;

import com.railconnectai.trains.Train;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "availability_snapshots")
public class AvailabilitySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id", nullable = false)
    private Train train;

    @Column(name = "journey_date", nullable = false)
    private LocalDate journeyDate;

    @Column(name = "travel_class", nullable = false, length = 20)
    private String travelClass;

    @Column(name = "available_berths", nullable = false)
    private int availableBerths;

    @Column(name = "rac_count", nullable = false)
    private int racCount;

    @Column(name = "waiting_list_count", nullable = false)
    private int waitingListCount;

    @Column(name = "status_label", nullable = false, length = 60)
    private String statusLabel;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fare;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt = Instant.now();

    protected AvailabilitySnapshot() {
    }

    public AvailabilitySnapshot(Train train, LocalDate journeyDate, String travelClass,
                                int availableBerths, int racCount, int waitingListCount,
                                String statusLabel, BigDecimal fare, boolean demo) {
        this.train = train;
        this.journeyDate = journeyDate;
        this.travelClass = travelClass;
        this.availableBerths = availableBerths;
        this.racCount = racCount;
        this.waitingListCount = waitingListCount;
        this.statusLabel = statusLabel;
        this.fare = fare;
        this.demo = demo;
    }

    public Long getId() {
        return id;
    }

    public int getAvailableBerths() {
        return availableBerths;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }
}
