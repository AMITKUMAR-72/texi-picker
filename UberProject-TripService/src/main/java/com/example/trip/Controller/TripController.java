package com.example.trip.Controller;

import com.example.trip.Dto.CreateTripDto;
import com.example.trip.Dto.TripResponseDto;
import com.example.trip.Service.TripService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @PostMapping
    public ResponseEntity<TripResponseDto> createTrip(@RequestBody CreateTripDto dto) {
        try {
            TripResponseDto response = tripService.createTrip(dto);
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripResponseDto> getTrip(@PathVariable Long id) {
        try {
            TripResponseDto response = tripService.getTrip(id);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/{id}/accept")
    public ResponseEntity<TripResponseDto> acceptTrip(@PathVariable Long id, @RequestParam Long driverId) {
        try {
            TripResponseDto response = tripService.acceptTrip(id, driverId);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}/arrive")
    public ResponseEntity<TripResponseDto> arriveTrip(@PathVariable Long id) {
        try {
            TripResponseDto response = tripService.arriveTrip(id);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}/start")
    public ResponseEntity<TripResponseDto> startTrip(@PathVariable Long id) {
        try {
            TripResponseDto response = tripService.startTrip(id);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<TripResponseDto> completeTrip(@PathVariable Long id) {
        try {
            TripResponseDto response = tripService.completeTrip(id);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<TripResponseDto> cancelTrip(@PathVariable Long id) {
        try {
            TripResponseDto response = tripService.cancelTrip(id);
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
        }
    }
}
