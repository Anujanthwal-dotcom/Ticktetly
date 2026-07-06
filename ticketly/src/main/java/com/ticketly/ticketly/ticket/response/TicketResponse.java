package com.ticketly.ticketly.ticket.response;

import com.ticketly.ticketly.ticket.Ticket;
import java.time.Instant;
import java.time.LocalDateTime;

public record TicketResponse(
    Long id, Integer seatNumber, String status, Instant bookedAt,
    Long showId, String showTitle, LocalDateTime showDateTime, String showVenue
) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
            ticket.getId(), ticket.getSeatNumber(), ticket.getStatus().name(), ticket.getBookedAt(),
            ticket.getShow().getId(), ticket.getShow().getTitle(),
            ticket.getShow().getShowDateTime(), ticket.getShow().getVenue()
        );
    }
}
