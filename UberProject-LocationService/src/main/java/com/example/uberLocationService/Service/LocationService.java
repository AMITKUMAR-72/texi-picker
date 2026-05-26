package com.example.uberLocationService.Service;

import com.example.uberLocationService.Dto.DriverLocationDto;

import java.util.List;

public interface LocationService {
  boolean saveDriverLocation(String driverId,Double latitude,Double longitude);
  List<DriverLocationDto> getNearByDriver(Double latitude,Double longitude);
}
