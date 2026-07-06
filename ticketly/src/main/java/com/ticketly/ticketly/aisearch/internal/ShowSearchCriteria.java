package com.ticketly.ticketly.aisearch.internal;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record ShowSearchCriteria(
    @JsonProperty("keyword") String keyword,
    @JsonProperty("venue") String venue,
    @JsonProperty("minPrice") BigDecimal minPrice,
    @JsonProperty("maxPrice") BigDecimal maxPrice,
    @JsonProperty("dateFrom") String dateFrom,
    @JsonProperty("dateTo") String dateTo
) {}
