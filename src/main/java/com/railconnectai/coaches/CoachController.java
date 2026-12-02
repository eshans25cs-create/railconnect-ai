package com.railconnectai.coaches;

import com.railconnectai.availability.AvailabilityService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/coaches")
public class CoachController {

    private final AvailabilityService availabilityService;
    private final CoachMediaService coachMediaService;

    public CoachController(AvailabilityService availabilityService,
                           CoachMediaService coachMediaService) {
        this.availabilityService = availabilityService;
        this.coachMediaService = coachMediaService;
    }

    @GetMapping("/{coachId}/layout")
    public CoachMediaService.CoachLayoutResponse getCoachLayout(@PathVariable Long coachId) {
        return coachMediaService.getCoachLayout(coachId);
    }

    @GetMapping("/{coachId}/media")
    public CoachMediaService.CoachMediaResponse getCoachMedia(@PathVariable Long coachId) {
        return coachMediaService.getCoachMedia(coachId);
    }

    @GetMapping("/{coachId}/seats")
    public List<AvailabilityService.SeatAvailabilityDto> getCoachSeats(
            @PathVariable Long coachId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate journeyDate = date != null ? date : LocalDate.now().plusDays(1);
        return availabilityService.getCoachSeats(coachId, journeyDate);
    }
}
