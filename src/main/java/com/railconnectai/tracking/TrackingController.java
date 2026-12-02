package com.railconnectai.tracking;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tracking")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping("/{trainNumber}")
    public TrackingService.LiveTrainStatusResponse track(@PathVariable String trainNumber) {
        return trackingService.trackTrain(trainNumber);
    }
}
