package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "totalReviews",
        "averageRating"
})
public class ReviewStatsResponse {

    private long totalReviews;

    private BigDecimal averageRating;
}