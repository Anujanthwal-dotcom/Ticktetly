package com.ticketly.ticketly.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookTicketRequest(
    @NotNull Long showId,
    @NotBlank String paymentIntentId
) {}
