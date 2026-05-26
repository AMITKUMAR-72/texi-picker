package com.example.pricing.Controller;

import com.example.pricing.Dto.PriceEstimateDto;
import com.example.pricing.Service.PricingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping("/estimate")
    public ResponseEntity<PriceEstimateDto> getEstimate(
            @RequestParam Double startLatitude,
            @RequestParam Double startLongitude,
            @RequestParam Double endLatitude,
            @RequestParam Double endLongitude) {
        try {
            PriceEstimateDto estimate = pricingService.calculateEstimate(startLatitude, startLongitude, endLatitude, endLongitude);
            return new ResponseEntity<>(estimate, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
