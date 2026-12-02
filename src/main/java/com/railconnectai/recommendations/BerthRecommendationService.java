package com.railconnectai.recommendations;

import com.railconnectai.availability.AvailabilityService;
import com.railconnectai.availability.AvailabilityService.CoachSeatsDto;
import com.railconnectai.availability.AvailabilityService.SeatAvailabilityDto;
import com.railconnectai.seats.SeatStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class BerthRecommendationService {

    public static final String BERTH_DISCLAIMER =
            "Preferred berth is a request, not a guarantee. Final berth allocation is controlled by the railway reservation system.";

    private final AvailabilityService availabilityService;

    public BerthRecommendationService(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public record BerthRecommendationRequest(
            @NotNull Long trainId,
            @NotBlank String travelClass,
            @NotNull LocalDate journeyDate,
            @Min(1) int passengers,
            String preferredBerth,
            boolean windowPreferred,
            boolean groupTogether,
            boolean accessibilityRequired
    ) {
    }

    public record RecommendedBerthOption(
            Long seatId,
            Long coachId,
            String coachNumber,
            int berthNumber,
            String berthType,
            boolean windowSide,
            boolean accessible,
            String category,
            String explanation
    ) {
    }

    public record BerthRecommendationResponse(
            String disclaimer,
            boolean demoData,
            RecommendedBerthOption bestMatch,
            RecommendedBerthOption alternativeBerth,
            List<RecommendedBerthOption> otherAvailableOptions
    ) {
    }

    public BerthRecommendationResponse recommendBerths(BerthRecommendationRequest req) {
        var availability = availabilityService.getAvailability(req.trainId(), req.journeyDate(), req.travelClass());

        List<ScoredSeat> candidates = new ArrayList<>();
        for (CoachSeatsDto coach : availability.coaches()) {
            for (SeatAvailabilityDto seat : coach.seats()) {
                if (seat.status() == SeatStatus.AVAILABLE_DEMO) {
                    int score = scoreSeat(seat, req);
                    candidates.add(new ScoredSeat(seat, score));
                }
            }
        }

        if (candidates.isEmpty()) {
            return new BerthRecommendationResponse(BERTH_DISCLAIMER, availability.demoData(), null, null, List.of());
        }

        candidates.sort(Comparator.comparingInt(ScoredSeat::score).reversed()
                .thenComparing(s -> s.seat().coachNumber())
                .thenComparingInt(s -> s.seat().berthNumber()));

        RecommendedBerthOption bestMatch = toOption(candidates.get(0).seat(), "BEST_MATCH",
                buildReason(candidates.get(0).seat(), req, "Highest preference & availability match."));

        RecommendedBerthOption alternative = candidates.size() > 1
                ? toOption(candidates.get(1).seat(), "ALTERNATIVE_BERTH",
                buildReason(candidates.get(1).seat(), req, "Strong secondary berth option."))
                : null;

        List<RecommendedBerthOption> others = candidates.stream()
                .skip(2)
                .limit(6)
                .map(s -> toOption(s.seat(), "OTHER_OPTION",
                        buildReason(s.seat(), req, "Available demo berth.")))
                .toList();

        return new BerthRecommendationResponse(BERTH_DISCLAIMER, availability.demoData(), bestMatch, alternative, others);
    }

    private int scoreSeat(SeatAvailabilityDto seat, BerthRecommendationRequest req) {
        int score = 10;
        String pref = req.preferredBerth() != null ? req.preferredBerth().trim().toUpperCase() : "ANY";

        if (!"ANY".equals(pref) && pref.equals(seat.berthType())) {
            score += 40;
        }
        if (req.accessibilityRequired()) {
            if (seat.accessible()) {
                score += 60;
            } else if ("LOWER".equals(seat.berthType())) {
                score += 25;
            }
        }
        if (req.windowPreferred() && seat.windowSide()) {
            score += 20;
        }
        if (req.groupTogether() && seat.berthNumber() <= 24) {
            score += 10;
        }
        return score;
    }

    private String buildReason(SeatAvailabilityDto seat, BerthRecommendationRequest req, String prefix) {
        List<String> tags = new ArrayList<>();
        tags.add(seat.berthType() + " berth in " + seat.coachNumber());
        if (seat.windowSide()) {
            tags.add("Window side");
        }
        if (seat.accessible()) {
            tags.add("Door-accessible lower berth");
        }
        if (req.preferredBerth() != null && req.preferredBerth().equalsIgnoreCase(seat.berthType())) {
            tags.add("Matches your " + req.preferredBerth() + " preference");
        }
        return prefix + " (" + String.join(", ", tags) + ").";
    }

    private RecommendedBerthOption toOption(SeatAvailabilityDto seat, String category, String explanation) {
        return new RecommendedBerthOption(
                seat.seatId(),
                seat.coachId(),
                seat.coachNumber(),
                seat.berthNumber(),
                seat.berthType(),
                seat.windowSide(),
                seat.accessible(),
                category,
                explanation
        );
    }

    private record ScoredSeat(SeatAvailabilityDto seat, int score) {
    }
}
