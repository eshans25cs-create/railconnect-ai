package com.railconnectai.trains;

import com.railconnectai.availability.AvailabilityService;
import com.railconnectai.routes.TrainStop;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trains")
public class TrainController {

    private final RailwayDataProvider railwayDataProvider;
    private final AvailabilityService availabilityService;

    public TrainController(RailwayDataProvider railwayDataProvider,
                           AvailabilityService availabilityService) {
        this.railwayDataProvider = railwayDataProvider;
        this.availabilityService = availabilityService;
    }

    public record TrainSummaryDto(
            Long id,
            String trainNumber,
            String trainName,
            String trainType,
            String sourceCode,
            String sourceName,
            String destinationCode,
            String destinationName,
            LocalTime departureTime,
            LocalTime arrivalTime,
            String duration,
            int distanceKm,
            String supportedClasses,
            BigDecimal lowestFare,
            boolean demoData
    ) {
        static TrainSummaryDto from(Train t) {
            return new TrainSummaryDto(
                    t.getId(), t.getTrainNumber(), t.getTrainName(), t.getTrainType(),
                    t.getSourceStation().getCode(), t.getSourceStation().getName(),
                    t.getDestinationStation().getCode(), t.getDestinationStation().getName(),
                    t.getDepartureTime(), t.getArrivalTime(), t.getFormattedDuration(),
                    t.getDistanceKm(), t.getSupportedClasses(), t.getLowestAvailableFare(), t.isDemo()
            );
        }
    }

    public record TrainStopDto(
            int stopSequence,
            String stationCode,
            String stationName,
            LocalTime arrivalTime,
            LocalTime departureTime,
            int haltMinutes,
            int distanceKm,
            int dayNumber
    ) {
        static TrainStopDto from(TrainStop s) {
            return new TrainStopDto(
                    s.getStopSequence(), s.getStation().getCode(), s.getStation().getName(),
                    s.getArrivalTime(), s.getDepartureTime(), s.getHaltMinutes(),
                    s.getDistanceFromSourceKm(), s.getDayNumber()
            );
        }
    }

    @GetMapping("/search")
    public List<TrainSummaryDto> search(
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate journeyDate = date != null ? date : LocalDate.now().plusDays(1);
        return railwayDataProvider.searchTrains(source, destination, journeyDate).stream()
                .map(TrainSummaryDto::from)
                .toList();
    }

    @GetMapping("/{trainId}")
    public ResponseEntity<TrainSummaryDto> getById(@PathVariable Long trainId) {
        return railwayDataProvider.findTrainById(trainId)
                .map(TrainSummaryDto::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{trainId}/route")
    public List<TrainStopDto> getRoute(@PathVariable Long trainId) {
        return railwayDataProvider.getRouteStops(trainId).stream()
                .map(TrainStopDto::from)
                .toList();
    }

    @GetMapping("/{trainId}/availability")
    public AvailabilityService.TrainAvailabilityResponse getAvailability(
            @PathVariable Long trainId,
            @RequestParam(defaultValue = "3A") String travelClass,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate journeyDate = date != null ? date : LocalDate.now().plusDays(1);
        return availabilityService.getAvailability(trainId, journeyDate, travelClass);
    }
}
