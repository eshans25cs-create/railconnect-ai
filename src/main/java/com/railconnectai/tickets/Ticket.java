package com.railconnectai.tickets;

import com.railconnectai.bookings.Booking;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_number", nullable = false, unique = true, length = 40)
    private String ticketNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(name = "pnr_number", nullable = false, length = 20)
    private String pnrNumber;

    @Column(name = "ticket_content", nullable = false, columnDefinition = "TEXT")
    private String ticketContent;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt = Instant.now();

    protected Ticket() {
    }

    public Ticket(String ticketNumber, Booking booking, String pnrNumber, String ticketContent, boolean demo) {
        this.ticketNumber = ticketNumber;
        this.booking = booking;
        this.pnrNumber = pnrNumber;
        this.ticketContent = ticketContent;
        this.demo = demo;
    }

    public Long getId() {
        return id;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public String getPnrNumber() {
        return pnrNumber;
    }

    public String getTicketContent() {
        return ticketContent;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
