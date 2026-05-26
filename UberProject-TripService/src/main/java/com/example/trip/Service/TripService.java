package com.example.trip.Service;

import com.example.trip.Dto.CreateTripDto;
import com.example.trip.Dto.TripResponseDto;
import com.example.trip.Dto.TripRequestedEventDto;
import com.example.trip.Model.Trip;
import com.example.trip.Model.TripStatus;
import com.example.trip.Repository.TripRepository;
import com.example.trip.Dto.PriceEstimateDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class TripService {

    private final TripRepository tripRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public TripService(TripRepository tripRepository, 
                       KafkaTemplate<String, String> kafkaTemplate, 
                       ObjectMapper objectMapper,
                       RestTemplate restTemplate) {
        this.tripRepository = tripRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
    }

    public TripResponseDto createTrip(CreateTripDto dto) {
        double fare;
        try {
            String pricingUrl = String.format(
                    "http://uber-pricingservice/api/pricing/estimate?startLatitude=%f&startLongitude=%f&endLatitude=%f&endLongitude=%f",
                    dto.getStartLatitude(), dto.getStartLongitude(), dto.getEndLatitude(), dto.getEndLongitude()
            );
            PriceEstimateDto estimate = restTemplate.getForObject(pricingUrl, PriceEstimateDto.class);
            fare = estimate != null ? estimate.getTotalFare() : 15.0;
        } catch (Exception e) {
            // fallback calculation on failure
            double distance = Math.sqrt(
                    Math.pow(dto.getEndLatitude() - dto.getStartLatitude(), 2) +
                    Math.pow(dto.getEndLongitude() - dto.getStartLongitude(), 2)
            );
            fare = Math.max(5.0, Math.round(distance * 100.0 * 100.0) / 100.0);
        }

        Trip trip = Trip.builder()
                .riderId(dto.getRiderId())
                .startLatitude(dto.getStartLatitude())
                .startLongitude(dto.getStartLongitude())
                .endLatitude(dto.getEndLatitude())
                .endLongitude(dto.getEndLongitude())
                .status(TripStatus.REQUESTED)
                .fare(fare)
                .build();

        Trip savedTrip = tripRepository.save(trip);

        // Publish to Kafka
        try {
            TripRequestedEventDto event = TripRequestedEventDto.builder()
                    .tripId(savedTrip.getId())
                    .riderId(savedTrip.getRiderId())
                    .startLatitude(savedTrip.getStartLatitude())
                    .startLongitude(savedTrip.getStartLongitude())
                    .endLatitude(savedTrip.getEndLatitude())
                    .endLongitude(savedTrip.getEndLongitude())
                    .fare(savedTrip.getFare())
                    .build();
            String message = objectMapper.writeValueAsString(event);
            kafkaTemplate.send("trip-requests", savedTrip.getId().toString(), message);
        } catch (Exception e) {
            // In product we would use transactional outbox, for now just log/throw
            throw new RuntimeException("Failed to publish trip request to Kafka", e);
        }

        return mapToDto(savedTrip);
    }

    public TripResponseDto acceptTrip(Long tripId, Long driverId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        if (trip.getStatus() != TripStatus.REQUESTED) {
            throw new RuntimeException("Trip is not in REQUESTED state");
        }

        trip.setDriverId(driverId);
        trip.setStatus(TripStatus.ACCEPTED);
        Trip savedTrip = tripRepository.save(trip);

        publishTripStatusUpdate(savedTrip, "trip-accepts");

        return mapToDto(savedTrip);
    }

    public TripResponseDto arriveTrip(Long tripId) {
        Trip trip = updateStatus(tripId, TripStatus.ACCEPTED, TripStatus.ARRIVED);
        publishTripStatusUpdate(trip, "trip-updates");
        return mapToDto(trip);
    }

    public TripResponseDto startTrip(Long tripId) {
        Trip trip = updateStatus(tripId, TripStatus.ARRIVED, TripStatus.IN_PROGRESS);
        publishTripStatusUpdate(trip, "trip-updates");
        return mapToDto(trip);
    }

    public TripResponseDto completeTrip(Long tripId) {
        Trip trip = updateStatus(tripId, TripStatus.IN_PROGRESS, TripStatus.COMPLETED);
        publishTripStatusUpdate(trip, "trip-completed");
        return mapToDto(trip);
    }

    public TripResponseDto cancelTrip(Long tripId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        if (trip.getStatus() == TripStatus.COMPLETED || trip.getStatus() == TripStatus.CANCELED) {
            throw new RuntimeException("Cannot cancel an already finished or canceled trip");
        }

        trip.setStatus(TripStatus.CANCELED);
        Trip savedTrip = tripRepository.save(trip);
        publishTripStatusUpdate(savedTrip, "trip-updates");
        return mapToDto(savedTrip);
    }

    public TripResponseDto getTrip(Long tripId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));
        return mapToDto(trip);
    }

    private Trip updateStatus(Long tripId, TripStatus currentStatus, TripStatus nextStatus) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        if (trip.getStatus() != currentStatus) {
            throw new RuntimeException("Trip state invalid. Current: " + trip.getStatus() + ", Expected: " + currentStatus);
        }

        trip.setStatus(nextStatus);
        return tripRepository.save(trip);
    }

    private void publishTripStatusUpdate(Trip trip, String topic) {
        try {
            String message = objectMapper.writeValueAsString(mapToDto(trip));
            kafkaTemplate.send(topic, trip.getId().toString(), message);
        } catch (Exception e) {
            // log error
        }
    }

    private TripResponseDto mapToDto(Trip trip) {
        return TripResponseDto.builder()
                .id(trip.getId())
                .riderId(trip.getRiderId())
                .driverId(trip.getDriverId())
                .startLatitude(trip.getStartLatitude())
                .startLongitude(trip.getStartLongitude())
                .endLatitude(trip.getEndLatitude())
                .endLongitude(trip.getEndLongitude())
                .status(trip.getStatus())
                .fare(trip.getFare())
                .createdAt(trip.getCreatedAt())
                .updatedAt(trip.getUpdatedAt())
                .build();
    }
}
