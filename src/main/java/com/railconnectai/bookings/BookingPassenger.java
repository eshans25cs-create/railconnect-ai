package com.railconnectai.bookings;

import jakarta.persistence.*;

@Entity
@Table(name = "booking_passengers")
public class BookingPassenger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "passenger_name", nullable = false, length = 120)
    private String passengerName;

    @Column(nullable = false)
    private int age;

    @Column(nullable = false, length = 20)
    private String gender;

    @Column(name = "berth_preference", length = 30)
    private String berthPreference;

    @Column(name = "allocated_coach", length = 12)
    private String allocatedCoach;

    @Column(name = "allocated_berth")
    private Integer allocatedBerth;

    @Column(name = "seat_status", nullable = false, length = 20)
    private String seatStatus = "PENDING";

    protected BookingPassenger() {
    }

    public BookingPassenger(Booking booking, String passengerName, int age, String gender,
                            String berthPreference, String allocatedCoach, Integer allocatedBerth) {
        this.booking = booking;
        this.passengerName = passengerName;
        this.age = age;
        this.gender = gender;
        this.berthPreference = berthPreference;
        this.allocatedCoach = allocatedCoach;
        this.allocatedBerth = allocatedBerth;
    }

    public Long getId() {
        return id;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public int getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public String getBerthPreference() {
        return berthPreference;
    }

    public String getAllocatedCoach() {
        return allocatedCoach;
    }

    public void setAllocatedCoach(String allocatedCoach) {
        this.allocatedCoach = allocatedCoach;
    }

    public Integer getAllocatedBerth() {
        return allocatedBerth;
    }

    public void setAllocatedBerth(Integer allocatedBerth) {
        this.allocatedBerth = allocatedBerth;
    }

    public String getSeatStatus() {
        return seatStatus;
    }

    public void setSeatStatus(String seatStatus) {
        this.seatStatus = seatStatus;
    }
}
