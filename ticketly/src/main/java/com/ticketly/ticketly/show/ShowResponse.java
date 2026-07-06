package com.ticketly.ticketly.show;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record ShowResponse(
    Long id, String title, String description, LocalDateTime showDateTime,
    String venue, Integer totalSeats, Integer availableSeats, BigDecimal price,
    Long createdById, Instant createdAt
) {
    public static ShowResponse from(Show show) {
        return new ShowResponse(
            show.getId(), show.getTitle(), show.getDescription(), show.getShowDateTime(),
            show.getVenue(), show.getTotalSeats(), show.getAvailableSeats(), show.getPrice(),
            show.getCreatedBy().getId(), show.getCreatedAt()
        );
    }
}
