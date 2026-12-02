package com.railconnectai.incidents;

import com.railconnectai.luggage.ComplaintStatus;
import com.railconnectai.users.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "incident_reports")
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_reference", nullable = false, unique = true, length = 40)
    private String incidentReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "passenger_name", nullable = false, length = 120)
    private String passengerName;

    @Column(name = "contact_info", nullable = false, length = 120)
    private String contactInfo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private IncidentCategory category;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "incident_time", length = 30)
    private String incidentTime;

    @Column(name = "train_number", length = 16)
    private String trainNumber;

    @Column(name = "train_name", length = 150)
    private String trainName;

    @Column(name = "coach_number", length = 12)
    private String coachNumber;

    @Column(name = "berth_number", length = 12)
    private String berthNumber;

    @Column(name = "station_name", length = 120)
    private String stationName;

    @Column(name = "location_description", length = 255)
    private String locationDescription;

    @Column(name = "incident_description", nullable = false, columnDefinition = "TEXT")
    private String incidentDescription;

    @Column(name = "witness_info", columnDefinition = "TEXT")
    private String witnessInfo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.SUBMITTED;

    @Column(name = "confidential_notes", columnDefinition = "TEXT")
    private String confidentialNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected IncidentReport() {
    }

    public IncidentReport(String incidentReference, User user, String passengerName, String contactInfo,
                          IncidentCategory category, LocalDate incidentDate, String incidentTime,
                          String trainNumber, String trainName, String coachNumber, String berthNumber,
                          String stationName, String locationDescription, String incidentDescription,
                          String witnessInfo) {
        this.incidentReference = incidentReference;
        this.user = user;
        this.passengerName = passengerName;
        this.contactInfo = contactInfo;
        this.category = category;
        this.incidentDate = incidentDate;
        this.incidentTime = incidentTime;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.coachNumber = coachNumber;
        this.berthNumber = berthNumber;
        this.stationName = stationName;
        this.locationDescription = locationDescription;
        this.incidentDescription = incidentDescription;
        this.witnessInfo = witnessInfo;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getIncidentReference() {
        return incidentReference;
    }

    public User getUser() {
        return user;
    }

    public IncidentCategory getCategory() {
        return category;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getStationName() {
        return stationName;
    }

    public String getIncidentDescription() {
        return incidentDescription;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public String getConfidentialNotes() {
        return confidentialNotes;
    }

    public void setConfidentialNotes(String confidentialNotes) {
        this.confidentialNotes = confidentialNotes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
