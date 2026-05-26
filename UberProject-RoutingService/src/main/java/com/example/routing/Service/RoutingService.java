package com.example.routing.Service;

import com.example.routing.Dto.RouteResponseDto;
import org.springframework.stereotype.Service;

@Service
public class RoutingService {

    public RouteResponseDto calculateRoute(Double startLat, Double startLng, Double endLat, Double endLng) {
        // Calculate Haversine (straight line) distance in kilometers
        double R = 6371; // Earth's radius in km
        double dLat = Math.toRadians(endLat - startLat);
        double dLng = Math.toRadians(endLng - startLng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(startLat)) * Math.cos(Math.toRadians(endLat)) *
                   Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double straightDistance = R * c;

        // Street distance simulation factor (approx. 1.3x straight-line distance due to roads grid)
        double simulatedDistance = straightDistance * 1.3;

        // Clean up formatting
        simulatedDistance = Math.round(simulatedDistance * 100.0) / 100.0;

        // Assuming an average speed in a busy city is 30 km/h (0.5 km per minute)
        double durationMinutes = simulatedDistance / (30.0 / 60.0);
        durationMinutes = Math.round(durationMinutes * 10.0) / 10.0; // round to 1 decimal

        // Mocked polyline encoding
        String mockPolyline = "_p~iF~ps|U_ulLnnqC_qdGws_@";

        return RouteResponseDto.builder()
                .distanceKm(simulatedDistance)
                .durationMinutes(durationMinutes)
                .polyline(mockPolyline)
                .build();
    }
}
