package com.example.dispatch.Consumer;

import com.example.dispatch.Dto.DriverLocationDto;
import com.example.dispatch.Dto.NearbyDriversRequestDto;
import com.example.dispatch.Dto.TripRequestedEventDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class TripRequestConsumer {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final DispatchWebSocketHandler webSocketHandler;
    private final ScheduledExecutorService executorService = Executors.newScheduledThreadPool(2);

    public TripRequestConsumer(RestTemplate restTemplate, ObjectMapper objectMapper, DispatchWebSocketHandler webSocketHandler) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.webSocketHandler = webSocketHandler;
    }

    @KafkaListener(topics = "trip-requests", groupId = "dispatch-group")
    public void consumeTripRequest(String message) {
        try {
            TripRequestedEventDto event = objectMapper.readValue(message, TripRequestedEventDto.class);
            System.out.println("[DISPATCH] Received Trip Request: " + event.getTripId() + " for Rider: " + event.getRiderId());

            // 1. Query Location Service for nearby drivers
            NearbyDriversRequestDto requestDto = NearbyDriversRequestDto.builder()
                    .latitude(event.getStartLatitude())
                    .longitude(event.getStartLongitude())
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
                System.out.println("[DISPATCH] No nearby drivers found for Trip: " + event.getTripId());
                return;
            }

            // 2. Match with the first available driver (Simple Matching Algorithm)
            DriverLocationDto matchedDriver = nearbyDrivers.get(0);
            System.out.println("[DISPATCH] Matched Trip: " + event.getTripId() + " with Driver: " + matchedDriver.getDriverId());

            // 3. Push Ride Offer via WebSocket to Driver
            String offerPayload = String.format(
                    "{\"type\":\"RIDE_OFFER\",\"tripId\":%d,\"riderId\":%d,\"startLatitude\":%f,\"startLongitude\":%f,\"endLatitude\":%f,\"endLongitude\":%f,\"fare\":%f}",
                    event.getTripId(), event.getRiderId(), event.getStartLatitude(), event.getStartLongitude(), event.getEndLatitude(), event.getEndLongitude(), event.getFare()
            );
            webSocketHandler.sendMessageToDriver(matchedDriver.getDriverId(), offerPayload);

            // 4. Simulating Driver App acceptance flow (Self-Driving matching flow for testing)
            System.out.println("[DISPATCH] Offering trip to Driver " + matchedDriver.getDriverId() + ". Waiting for acceptance...");
            simulateDriverAcceptance(event.getTripId(), Long.parseLong(matchedDriver.getDriverId()));

        } catch (Exception e) {
            System.err.println("[DISPATCH] Error processing trip request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void simulateDriverAcceptance(Long tripId, Long driverId) {
        // Driver takes 3 seconds to "accept" the ride in the app
        executorService.schedule(() -> {
            try {
                String tripServiceUrl = "http://uber-tripservice/api/trips/" + tripId + "/accept?driverId=" + driverId;
                System.out.println("[SIMULATOR] Driver " + driverId + " accepting Trip: " + tripId);
                
                restTemplate.put(tripServiceUrl, null);
                System.out.println("[SIMULATOR] Trip " + tripId + " successfully ACCEPTED by Driver " + driverId);
            } catch (Exception e) {
                System.err.println("[SIMULATOR] Failed driver acceptance simulation: " + e.getMessage());
            }
        }, 3, TimeUnit.SECONDS);
    }
}
