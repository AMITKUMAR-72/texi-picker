package com.example.uberLocationService.Controller;

import com.example.uberLocationService.Dto.DriverLocationDto;
import com.example.uberLocationService.Dto.NearbyDriversRequestDto;
import com.example.uberLocationService.Dto.SaveDriverLocationRequestDto;
import com.example.uberLocationService.Service.LocationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    private LocationService locationService;
    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }
    @PostMapping("/drivers")
    public ResponseEntity<Boolean> saveDriverLocation(@RequestBody SaveDriverLocationRequestDto requestDto) {
        try{
            Boolean response = locationService.saveDriverLocation(requestDto.getDriverId(),requestDto.getLatitude(),requestDto.getLongitude());
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            return new ResponseEntity<>(false,HttpStatus.INTERNAL_SERVER_ERROR);
        }


    }
    @PostMapping("/nearby/drivers")
    public ResponseEntity<List<DriverLocationDto>> getNearbyDriverLocations(@RequestBody NearbyDriversRequestDto requestDto) {
        try{
            List<DriverLocationDto> drivers = locationService.getNearByDriver(requestDto.getLatitude(),requestDto.getLongitude());
            return new ResponseEntity<>(drivers, HttpStatus.OK);

        } catch (Exception e) {
           return new ResponseEntity<>(new ArrayList<>(),HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

}
