package com.railconnectai.coaches;

import com.railconnectai.trains.Train;
import jakarta.persistence.*;

@Entity
@Table(name = "coaches")
public class Coach {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id", nullable = false)
    private Train train;

    @Column(name = "coach_number", nullable = false, length = 12)
    private String coachNumber;

    @Column(name = "coach_class", nullable = false, length = 20)
    private String coachClass;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "layout_id", nullable = false)
    private CoachLayout layout;

    @Column(name = "position_order", nullable = false)
    private int positionOrder;

    protected Coach() {
    }

    public Coach(Train train, String coachNumber, String coachClass, CoachLayout layout, int positionOrder) {
        this.train = train;
        this.coachNumber = coachNumber;
        this.coachClass = coachClass;
        this.layout = layout;
        this.positionOrder = positionOrder;
    }

    public Long getId() {
        return id;
    }

    public Train getTrain() {
        return train;
    }

    public String getCoachNumber() {
        return coachNumber;
    }

    public String getCoachClass() {
        return coachClass;
    }

    public CoachLayout getLayout() {
        return layout;
    }

    public int getPositionOrder() {
        return positionOrder;
    }
}
