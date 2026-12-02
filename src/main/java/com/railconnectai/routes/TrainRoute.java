package com.railconnectai.routes;

import com.railconnectai.trains.Train;
import jakarta.persistence.*;

@Entity
@Table(name = "train_routes")
public class TrainRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id", nullable = false, unique = true)
    private Train train;

    @Column(name = "route_name", nullable = false, length = 150)
    private String routeName;

    @Column(name = "total_stops", nullable = false)
    private int totalStops;

    protected TrainRoute() {
    }

    public Long getId() {
        return id;
    }

    public Train getTrain() {
        return train;
    }

    public String getRouteName() {
        return routeName;
    }

    public int getTotalStops() {
        return totalStops;
    }
}
