package com.example.trip.Dto;

import lombok.Data;

@Data
public class CreateTripDto {
    private Long riderId;
    private Double startLatitude;
    private Double startLongitude;
    private Double endLatitude;
    private Double endLongitude;
}
