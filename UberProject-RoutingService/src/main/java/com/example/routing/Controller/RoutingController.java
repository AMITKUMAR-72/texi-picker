package com.example.routing.Controller;

import com.example.routing.Dto.RouteResponseDto;
import com.example.routing.Service.RoutingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routing")
public class RoutingController {

    private final RoutingService routingService;

    public RoutingController(RoutingService routingService) {
        this.routingService = routingService;
    }

    @GetMapping("/route")
    public ResponseEntity<RouteResponseDto> getRoute(
            @RequestParam Double startLatitude,
            @RequestParam Double startLongitude,
            @RequestParam Double endLatitude,
            @RequestParam Double endLongitude) {
        try {
            RouteResponseDto route = routingService.calculateRoute(startLatitude, startLongitude, endLatitude, endLongitude);
            return new ResponseEntity<>(route, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
