package com.example.trip.Dto;

import com.example.trip.Model.TripStatus;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class TripResponseDto {
    private Long id;
    private Long riderId;
    private Long driverId;
    private Double startLatitude;
    private Double startLongitude;
    private Double endLatitude;
    private Double endLongitude;
    private TripStatus status;
    private Double fare;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
