package com.railconnectai.routes;

import com.railconnectai.stations.Station;
import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "train_stops")
public class TrainStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", nullable = false)
    private TrainRoute route;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @Column(name = "stop_sequence", nullable = false)
    private int stopSequence;

    @Column(name = "arrival_time")
    private LocalTime arrivalTime;

    @Column(name = "departure_time")
    private LocalTime departureTime;

    @Column(name = "halt_minutes", nullable = false)
    private int haltMinutes;

    @Column(name = "distance_from_source_km", nullable = false)
    private int distanceFromSourceKm;

    @Column(name = "day_number", nullable = false)
    private int dayNumber;

    protected TrainStop() {
    }

    public Long getId() {
        return id;
    }

    public Station getStation() {
        return station;
    }

    public int getStopSequence() {
        return stopSequence;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public int getHaltMinutes() {
        return haltMinutes;
    }

    public int getDistanceFromSourceKm() {
        return distanceFromSourceKm;
    }

    public int getDayNumber() {
        return dayNumber;
    }
}
