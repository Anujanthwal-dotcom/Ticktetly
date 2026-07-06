package com.ticketly.ticketly.ticket;

import com.ticketly.ticketly.show.Show;
import com.ticketly.ticketly.user.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Setter
@Getter
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Integer seatNumber;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @Column(unique = true)
    private String paymentIntentId;

    private String ticketPdfUrl;

    private Instant bookedAt;

    @PrePersist
    protected void onCreate() {
        bookedAt = Instant.now();
    }

    public Ticket() {}

    public enum TicketStatus {
        BOOKED, CANCELLED
    }
}
