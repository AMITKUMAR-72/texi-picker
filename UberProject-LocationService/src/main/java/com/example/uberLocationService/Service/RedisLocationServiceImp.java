package com.example.uberLocationService.Service;

import com.example.uberLocationService.Dto.DriverLocationDto;
import com.uber.h3core.H3Core;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class RedisLocationServiceImp implements LocationService {

    private static final String  DRIVER_GEO_OPS_KEY = "drivers";
    private static final Double SEARCH_REDIUS = 5.0;

    private final StringRedisTemplate stringRedisTemplate;
    private H3Core h3;

    public RedisLocationServiceImp(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        try {
            this.h3 = H3Core.newInstance();
        } catch (IOException e) {
            System.err.println("[H3] Failed to initialize H3 library: " + e.getMessage());
        }
    }

    @Override
    public boolean saveDriverLocation(String driverId, Double latitude, Double longitude) {
        GeoOperations<String, String> geoOps = stringRedisTemplate.opsForGeo();
        geoOps.add(DRIVER_GEO_OPS_KEY,new RedisGeoCommands.GeoLocation<>(
                 driverId,new Point(latitude,longitude)));

        // Uber H3 Spatial Indexing (Resolution 8: Approx 700m hex boundaries)
        if (h3 != null) {
            try {
                String h3Index = h3.latLngToCellAddress(latitude, longitude, 8);
                // Retrieve old key to clean up and avoid memory leak
                String oldH3Key = stringRedisTemplate.opsForValue().get("driver:h3:" + driverId);
                
                if (oldH3Key != null && !oldH3Key.equals(h3Index)) {
                    stringRedisTemplate.opsForSet().remove("h3:drivers:" + oldH3Key, driverId);
                }
                
                stringRedisTemplate.opsForSet().add("h3:drivers:" + h3Index, driverId);
                stringRedisTemplate.opsForValue().set("driver:h3:" + driverId, h3Index);
                System.out.println("[H3 SPATIAL INDEXING] Mapped Driver " + driverId + " to Resolution-8 Hexagon: " + h3Index);
            } catch (Exception e) {
                System.err.println("[H3] Spatial indexing failed: " + e.getMessage());
            }
        }
        return true;
    }

    @Override
    public List<DriverLocationDto> getNearByDriver(Double latitude, Double longitude) {
        GeoOperations<String, String> geoOps = stringRedisTemplate.opsForGeo();
        Distance redius = new Distance(SEARCH_REDIUS, Metrics.KILOMETERS);
        Circle within = new Circle(new Point(latitude,longitude),redius);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = geoOps.radius(DRIVER_GEO_OPS_KEY,within);
        List<DriverLocationDto> drivers = new ArrayList<>();

        for(GeoResult<RedisGeoCommands.GeoLocation<String>> result : results){
            Point point = geoOps.position(DRIVER_GEO_OPS_KEY,result.getContent().getName()).get(0);
            DriverLocationDto driverLocationDto = DriverLocationDto.builder()
                    .driverId(result.getContent().getName())
                    .latitude(point.getX())
                    .longitude(point.getY())
                    .build();
            drivers.add(driverLocationDto);
        }

        return drivers;

    }
}
