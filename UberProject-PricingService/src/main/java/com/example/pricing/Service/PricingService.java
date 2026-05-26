package com.example.pricing.Service;

import com.example.pricing.Dto.*;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class PricingService {

    private final RestTemplate restTemplate;

    public PricingService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public PriceEstimateDto calculateEstimate(Double startLat, Double startLng, Double endLat, Double endLng) {
        // 1. Fetch route details from Routing Service
        String routingUrl = String.format(
                "http://uber-routingservice/api/routing/route?startLatitude=%f&startLongitude=%f&endLatitude=%f&endLongitude=%f",
                startLat, startLng, endLat, endLng
        );
        
        RouteResponseDto route = restTemplate.getForObject(routingUrl, RouteResponseDto.class);
        if (route == null) {
            throw new RuntimeException("Could not retrieve route details");
        }

        // 2. Fetch nearby drivers to calculate Surge Multiplier
        double surgeMultiplier = calculateSurge(startLat, startLng);

        // 3. Compute Uber-like Fare
        double baseFare = 2.50; // Base startup cost
        double distanceFare = route.getDistanceKm() * 1.50; // $1.50 per km
        double durationFare = route.getDurationMinutes() * 0.25; // $0.25 per minute
        
        double totalFare = (baseFare + distanceFare + durationFare) * surgeMultiplier;
        totalFare = Math.round(totalFare * 100.0) / 100.0;

        return PriceEstimateDto.builder()
                .baseFare(baseFare)
                .distanceFare(Math.round(distanceFare * 100.0) / 100.0)
                .durationFare(Math.round(durationFare * 100.0) / 100.0)
                .surgeMultiplier(surgeMultiplier)
                .totalFare(totalFare)
                .distanceKm(route.getDistanceKm())
                .durationMinutes(route.getDurationMinutes())
                .build();
    }

    private double calculateSurge(Double lat, Double lng) {
        try {
            NearbyDriversRequestDto requestDto = NearbyDriversRequestDto.builder()
                    .latitude(lat)
                    .longitude(lng)
                    .build();

            String locationServiceUrl = "http://uber-locationservice/api/location/nearby/drivers";
            HttpEntity<NearbyDriversRequestDto> requestEntity = new HttpEntity<>(requestDto);

            ResponseEntity<List<DriverLocationDto>> response = restTemplate.exchange(
                    locationServiceUrl,
                    HttpMethod.POST,
                    requestEntity,
                    new ParameterizedTypeReference<List<DriverLocationDto>>() {}
            );

            List<DriverLocationDto> nearbyDrivers = response.getBody();
            if (nearbyDrivers == null || nearbyDrivers.isEmpty()) {
                return 2.0; // High surge if no drivers nearby (critical supply shortage)
            }

            int driverCount = nearbyDrivers.size();
            if (driverCount <= 2) {
                return 1.5; // Medium surge for low supply
            } else if (driverCount <= 5) {
                return 1.2; // Slight surge
            }
            
            return 1.0; // Standard price
        } catch (Exception e) {
            // Fallback to standard price if location service is unavailable
            return 1.0;
        }
    }
}
