package com.railconnectai.recommendations;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class TrainRecommendationDtos {

    private TrainRecommendationDtos() {
    }

    public record TrainRecommendationRequest(
            @NotBlank String sourceCode,
            @NotBlank String destinationCode,
            @NotNull LocalDate journeyDate,
            @Min(1) int passengers,
            String preferredClass,
            LocalTime hardArrivalDeadline,
            LocalTime preferredDepartureAfter,
            BigDecimal maxBudget,
            String preferencePriority
    ) {
    }

    public record RecommendedTrainOption(
            Long trainId,
            String trainNumber,
            String trainName,
            String trainType,
            String sourceCode,
            String destinationCode,
            LocalTime departureTime,
            LocalTime arrivalTime,
            String formattedDuration,
            int durationMinutes,
            int distanceKm,
            String evaluatedClass,
            BigDecimal fare,
            int availableSeats,
            String category,
            String explanation,
            String advantages,
            String limitations,
            boolean meetsDeadline,
            boolean demoData
    ) {
    }

    public record TrainRecommendationResponse(
            String dataSourceLabel,
            RecommendedTrainOption bestOverall,
            RecommendedTrainOption fastest,
            RecommendedTrainOption cheapest,
            RecommendedTrainOption earliestArrival,
            RecommendedTrainOption mostSuitable,
            List<RecommendedTrainOption> allEligible,
            List<RecommendedTrainOption> alternativesAfterDeadline
    ) {
    }
}
