package com.example.dispatch.Consumer;

import com.example.dispatch.Dto.TripResponseDto;
import com.example.dispatch.Handler.DispatchWebSocketHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class TripUpdateConsumer {

    private final DispatchWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    public TripUpdateConsumer(DispatchWebSocketHandler webSocketHandler, ObjectMapper objectMapper) {
        this.webSocketHandler = webSocketHandler;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = {"trip-accepts", "trip-updates", "trip-completed"}, groupId = "dispatch-group")
    public void consumeTripUpdate(String message) {
        try {
            TripResponseDto trip = objectMapper.readValue(message, TripResponseDto.class);
            System.out.println("[DISPATCH-WS] Received Trip Status Update for Trip " + trip.getId() + ": " + trip.getStatus());

            // Build websocket message for rider
            String payload = String.format(
                    "{\"type\":\"TRIP_UPDATE\",\"tripId\":%d,\"status\":\"%s\",\"driverId\":%s,\"fare\":%f}",
                    trip.getId(), trip.getStatus(), trip.getDriverId() != null ? trip.getDriverId().toString() : "null", trip.getFare()
            );

            // Push to rider via socket if they are connected
            boolean sent = webSocketHandler.sendMessageToRider(trip.getRiderId().toString(), payload);
            if (sent) {
                System.out.println("[DISPATCH-WS] Successfully pushed status update " + trip.getStatus() + " to Rider " + trip.getRiderId());
            } else {
                System.out.println("[DISPATCH-WS] Rider " + trip.getRiderId() + " is offline. WebSocket message dropped.");
            }

        } catch (Exception e) {
            System.err.println("[DISPATCH-WS] Error handling trip status update event: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
