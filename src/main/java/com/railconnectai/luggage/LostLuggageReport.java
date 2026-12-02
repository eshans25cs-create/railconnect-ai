package com.railconnectai.luggage;

import com.railconnectai.users.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "lost_luggage_reports")
public class LostLuggageReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "complaint_reference", nullable = false, unique = true, length = 40)
    private String complaintReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "passenger_name", nullable = false, length = 120)
    private String passengerName;

    @Column(name = "contact_info", nullable = false, length = 120)
    private String contactInfo;

    @Column(name = "train_number", nullable = false, length = 16)
    private String trainNumber;

    @Column(name = "train_name", length = 150)
    private String trainName;

    @Column(name = "journey_date", nullable = false)
    private LocalDate journeyDate;

    @Column(name = "coach_number", length = 12)
    private String coachNumber;

    @Column(name = "berth_number", length = 12)
    private String berthNumber;

    @Column(name = "last_seen_station", nullable = false, length = 120)
    private String lastSeenStation;

    @Column(name = "approximate_time", length = 30)
    private String approximateTime;

    @Column(name = "luggage_category", nullable = false, length = 60)
    private String luggageCategory;

    @Column(name = "luggage_color", nullable = false, length = 40)
    private String luggageColor;

    @Column(length = 60)
    private String brand;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.SUBMITTED;

    @Column(name = "staff_notes", columnDefinition = "TEXT")
    private String staffNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected LostLuggageReport() {
    }

    public LostLuggageReport(String complaintReference, User user, String passengerName, String contactInfo,
                             String trainNumber, String trainName, LocalDate journeyDate,
                             String coachNumber, String berthNumber, String lastSeenStation,
                             String approximateTime, String luggageCategory, String luggageColor,
                             String brand, String description) {
        this.complaintReference = complaintReference;
        this.user = user;
        this.passengerName = passengerName;
        this.contactInfo = contactInfo;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.journeyDate = journeyDate;
        this.coachNumber = coachNumber;
        this.berthNumber = berthNumber;
        this.lastSeenStation = lastSeenStation;
        this.approximateTime = approximateTime;
        this.luggageCategory = luggageCategory;
        this.luggageColor = luggageColor;
        this.brand = brand;
        this.description = description;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getComplaintReference() {
        return complaintReference;
    }

    public User getUser() {
        return user;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public LocalDate getJourneyDate() {
        return journeyDate;
    }

    public String getLastSeenStation() {
        return lastSeenStation;
    }

    public String getLuggageCategory() {
        return luggageCategory;
    }

    public String getLuggageColor() {
        return luggageColor;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public String getStaffNotes() {
        return staffNotes;
    }

    public void setStaffNotes(String staffNotes) {
        this.staffNotes = staffNotes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
