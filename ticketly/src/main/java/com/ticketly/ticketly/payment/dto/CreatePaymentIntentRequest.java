package com.ticketly.ticketly.payment.dto;

import jakarta.validation.constraints.NotNull;

public record CreatePaymentIntentRequest(
    @NotNull Long showId
) {}
