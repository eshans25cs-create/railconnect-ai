package com.railconnectai.trains;

import com.railconnectai.stations.Station;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "trains")
public class Train {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "train_number", nullable = false, unique = true, length = 16)
    private String trainNumber;

    @Column(name = "train_name", nullable = false, length = 150)
    private String trainName;

    @Column(name = "train_type", nullable = false, length = 40)
    private String trainType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "source_station_id", nullable = false)
    private Station sourceStation;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "destination_station_id", nullable = false)
    private Station destinationStation;

    @Column(name = "departure_time", nullable = false)
    private LocalTime departureTime;

    @Column(name = "arrival_time", nullable = false)
    private LocalTime arrivalTime;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "distance_km", nullable = false)
    private int distanceKm;

    @Column(name = "supported_classes", nullable = false, length = 100)
    private String supportedClasses;

    @Column(name = "base_fare_sl", precision = 10, scale = 2)
    private BigDecimal baseFareSl;

    @Column(name = "base_fare_3a", precision = 10, scale = 2)
    private BigDecimal baseFare3a;

    @Column(name = "base_fare_2a", precision = 10, scale = 2)
    private BigDecimal baseFare2a;

    @Column(name = "base_fare_1a", precision = 10, scale = 2)
    private BigDecimal baseFare1a;

    @Column(name = "base_fare_cc", precision = 10, scale = 2)
    private BigDecimal baseFareCc;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    @Column(nullable = false)
    private boolean active = true;

    protected Train() {
    }

    public Long getId() {
        return id;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getTrainType() {
        return trainType;
    }

    public Station getSourceStation() {
        return sourceStation;
    }

    public Station getDestinationStation() {
        return destinationStation;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getDistanceKm() {
        return distanceKm;
    }

    public String getSupportedClasses() {
        return supportedClasses;
    }

    public BigDecimal getBaseFareSl() {
        return baseFareSl;
    }

    public BigDecimal getBaseFare3a() {
        return baseFare3a;
    }

    public BigDecimal getBaseFare2a() {
        return baseFare2a;
    }

    public BigDecimal getBaseFare1a() {
        return baseFare1a;
    }

    public BigDecimal getBaseFareCc() {
        return baseFareCc;
    }

    public boolean isDemo() {
        return demo;
    }

    public String getFormattedDuration() {
        int hours = durationMinutes / 60;
        int mins = durationMinutes % 60;
        return hours + "h " + mins + "m";
    }

    public boolean supportsClass(String travelClass) {
        if (travelClass == null || travelClass.isBlank()) {
            return true;
        }
        for (String c : supportedClasses.split(",")) {
            if (c.trim().equalsIgnoreCase(travelClass.trim())) {
                return true;
            }
        }
        return false;
    }

    public BigDecimal getFareForClass(String travelClass) {
        if (travelClass == null || travelClass.isBlank()) {
            return getLowestAvailableFare();
        }
        return switch (travelClass.trim().toUpperCase()) {
            case "SL" -> baseFareSl;
            case "3A" -> baseFare3a;
            case "2A" -> baseFare2a;
            case "1A" -> baseFare1a;
            case "CC", "EC" -> baseFareCc;
            default -> getLowestAvailableFare();
        };
    }

    public BigDecimal getLowestAvailableFare() {
        BigDecimal best = null;
        for (BigDecimal candidate : new BigDecimal[]{baseFareSl, baseFareCc, baseFare3a, baseFare2a, baseFare1a}) {
            if (candidate != null && (best == null || candidate.compareTo(best) < 0)) {
                best = candidate;
            }
        }
        return best != null ? best : BigDecimal.ZERO;
    }
}
