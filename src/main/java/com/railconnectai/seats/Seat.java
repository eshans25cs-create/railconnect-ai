package com.railconnectai.seats;

import com.railconnectai.coaches.Coach;
import jakarta.persistence.*;

@Entity
@Table(name = "seats")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coach_id", nullable = false)
    private Coach coach;

    @Column(name = "berth_number", nullable = false)
    private int berthNumber;

    @Column(name = "berth_type", nullable = false, length = 20)
    private String berthType;

    @Column(name = "window_side", nullable = false)
    private boolean windowSide;

    @Column(name = "aisle_side", nullable = false)
    private boolean aisleSide;

    @Column(nullable = false)
    private boolean accessible;

    protected Seat() {
    }

    public Seat(Coach coach, int berthNumber, String berthType, boolean windowSide, boolean aisleSide, boolean accessible) {
        this.coach = coach;
        this.berthNumber = berthNumber;
        this.berthType = berthType;
        this.windowSide = windowSide;
        this.aisleSide = aisleSide;
        this.accessible = accessible;
    }

    public Long getId() {
        return id;
    }

    public Coach getCoach() {
        return coach;
    }

    public int getBerthNumber() {
        return berthNumber;
    }

    public String getBerthType() {
        return berthType;
    }

    public boolean isWindowSide() {
        return windowSide;
    }

    public boolean isAisleSide() {
        return aisleSide;
    }

    public boolean isAccessible() {
        return accessible;
    }
}
