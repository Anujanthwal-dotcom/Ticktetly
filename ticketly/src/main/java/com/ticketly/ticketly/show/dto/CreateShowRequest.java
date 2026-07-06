package com.ticketly.ticketly.show.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateShowRequest(
    @NotBlank String title,
    String description,
    @NotNull LocalDateTime showDateTime,
    @NotBlank String venue,
    @NotNull @Min(1) Integer totalSeats,
    @NotNull @DecimalMin("0.01") BigDecimal price
) {}
