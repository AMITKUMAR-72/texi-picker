package com.example.pricing.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceEstimateDto {
    private Double baseFare;
    private Double distanceFare;
    private Double durationFare;
    private Double surgeMultiplier;
    private Double totalFare;
    private Double distanceKm;
    private Double durationMinutes;
}
