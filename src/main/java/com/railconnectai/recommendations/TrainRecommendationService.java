package com.railconnectai.recommendations;

import com.railconnectai.recommendations.TrainRecommendationDtos.RecommendedTrainOption;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationRequest;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationResponse;
import com.railconnectai.trains.RailwayDataProvider;
import com.railconnectai.trains.Train;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class TrainRecommendationService {

    private final RailwayDataProvider railwayDataProvider;
    private final AiRecommendationRepository recommendationRepository;

    public TrainRecommendationService(RailwayDataProvider railwayDataProvider,
                                      AiRecommendationRepository recommendationRepository) {
        this.railwayDataProvider = railwayDataProvider;
        this.recommendationRepository = recommendationRepository;
    }

    @Transactional
    public TrainRecommendationResponse recommend(TrainRecommendationRequest req, Long userId) {
        List<Train> routeTrains = railwayDataProvider.searchTrains(
                req.sourceCode(), req.destinationCode(), req.journeyDate());

        String targetClass = (req.preferredClass() == null || req.preferredClass().isBlank())
                ? null : req.preferredClass().trim().toUpperCase();

        List<Train> classCompatible = routeTrains.stream()
                .filter(t -> targetClass == null || t.supportsClass(targetClass))
                .filter(t -> req.preferredDepartureAfter() == null
                        || !t.getDepartureTime().isBefore(req.preferredDepartureAfter()))
                .toList();

        List<RecommendedTrainOption> eligible = new ArrayList<>();
        List<RecommendedTrainOption> afterDeadline = new ArrayList<>();

        for (Train train : classCompatible) {
            String evalClass = resolveEvaluatedClass(train, targetClass);
            BigDecimal fare = train.getFareForClass(evalClass);
            if (req.maxBudget() != null && fare != null && fare.compareTo(req.maxBudget()) > 0) {
                continue;
            }
            int availableSeats = railwayDataProvider.getSimulatedAvailableSeats(train, evalClass, req.journeyDate());
            if (availableSeats < req.passengers()) {
                continue;
            }

            boolean meetsDeadline = req.hardArrivalDeadline() == null
                    || !train.getArrivalTime().isAfter(req.hardArrivalDeadline());

            RecommendedTrainOption option = toOption(train, evalClass, fare, availableSeats,
                    meetsDeadline ? "ELIGIBLE" : "ALTERNATIVE_AFTER_DEADLINE",
                    meetsDeadline, req.hardArrivalDeadline());

            if (meetsDeadline) {
                eligible.add(option);
            } else {
                afterDeadline.add(option);
            }
        }

        if (eligible.isEmpty()) {
            return new TrainRecommendationResponse(
                    railwayDataProvider.isDemoProvider() ? "DEMO DATA" : "LIVE DATA",
                    null, null, null, null, null,
                    List.of(), afterDeadline
            );
        }

        RecommendedTrainOption fastest = tagCategory(
                eligible.stream().min(Comparator.comparingInt(RecommendedTrainOption::durationMinutes)).orElseThrow(),
                "FASTEST",
                "Shortest total travel time on this corridor.");

        RecommendedTrainOption cheapest = tagCategory(
                eligible.stream().min(Comparator.comparing(RecommendedTrainOption::fare)).orElseThrow(),
                "CHEAPEST",
                "Lowest base fare among eligible trains.");

        RecommendedTrainOption earliestArrival = tagCategory(
                eligible.stream().min(Comparator.comparing(RecommendedTrainOption::arrivalTime)).orElseThrow(),
                "EARLIEST_ARRIVAL",
                "Arrives earliest at " + eligible.stream()
                        .min(Comparator.comparing(RecommendedTrainOption::arrivalTime))
                        .orElseThrow().arrivalTime() + ".");

        RecommendedTrainOption mostSuitable = tagCategory(
                eligible.stream().max(Comparator.comparingInt(RecommendedTrainOption::availableSeats)).orElseThrow(),
                "MOST_SUITABLE",
                "Highest demo berth availability for smooth confirmation.");

        RecommendedTrainOption bestOverall = tagCategory(
                pickBestOverall(eligible, req.preferencePriority()),
                "BEST_OVERALL",
                "Optimal balance of travel duration, fare, and seat availability.");

        recommendationRepository.save(new AiRecommendation(
                userId,
                req.sourceCode().toUpperCase(),
                req.destinationCode().toUpperCase(),
                req.journeyDate(),
                targetClass,
                req.hardArrivalDeadline(),
                req.maxBudget(),
                bestOverall.trainNumber(),
                "BEST_OVERALL",
                bestOverall.explanation(),
                railwayDataProvider.isDemoProvider()
        ));

        return new TrainRecommendationResponse(
                railwayDataProvider.isDemoProvider() ? "DEMO DATA" : "LIVE DATA",
                bestOverall,
                fastest,
                cheapest,
                earliestArrival,
                mostSuitable,
                eligible,
                afterDeadline
        );
    }

    private RecommendedTrainOption pickBestOverall(List<RecommendedTrainOption> options, String priority) {
        if ("FASTEST".equalsIgnoreCase(priority)) {
            return options.stream().min(Comparator.comparingInt(RecommendedTrainOption::durationMinutes)).orElseThrow();
        }
        if ("CHEAPEST".equalsIgnoreCase(priority)) {
            return options.stream().min(Comparator.comparing(RecommendedTrainOption::fare)).orElseThrow();
        }
        int minDur = options.stream().mapToInt(RecommendedTrainOption::durationMinutes).min().orElse(1);
        BigDecimal minFare = options.stream().map(RecommendedTrainOption::fare)
                .min(BigDecimal::compareTo).orElse(BigDecimal.ONE);

        return options.stream()
                .max(Comparator.comparingDouble(o -> {
                    double durScore = (double) minDur / Math.max(1, o.durationMinutes());
                    double fareScore = minFare.doubleValue() / Math.max(1.0, o.fare().doubleValue());
                    double availScore = Math.min(1.0, o.availableSeats() / 30.0);
                    return (durScore * 0.45) + (fareScore * 0.30) + (availScore * 0.25);
                }))
                .orElseThrow();
    }

    private String resolveEvaluatedClass(Train train, String preferredClass) {
        if (preferredClass != null && train.supportsClass(preferredClass)) {
            return preferredClass;
        }
        for (String candidate : new String[]{"3A", "CC", "SL", "2A", "1A", "EC"}) {
            if (train.supportsClass(candidate)) {
                return candidate;
            }
        }
        return "3A";
    }

    private RecommendedTrainOption toOption(Train t, String evalClass, BigDecimal fare, int avail,
                                            String category, boolean meetsDeadline, LocalTime deadline) {
        String prefix = t.isDemo() ? "[DEMO DATA] " : "";
        String explanation = prefix + t.getTrainNumber() + " " + t.getTrainName()
                + " arrives at " + t.getArrivalTime() + " (Duration: " + t.getFormattedDuration()
                + "). Class " + evalClass + " has " + avail + " simulated berths at ₹" + fare + ".";

        String advantages = t.getTrainType().equals("RAJDHANI") || t.getTrainType().equals("VANDE_BHARAT")
                ? "Priority corridor speed, fewer halts, modern LHB/trainset comfort."
                : "Good fare-to-distance value with multi-class options.";

        String limitations = meetsDeadline
                ? "Simulated demo availability; confirm final berth in Phase 4/6."
                : "Arrives after your requested " + deadline + " deadline.";

        return new RecommendedTrainOption(
                t.getId(),
                t.getTrainNumber(),
                t.getTrainName(),
                t.getTrainType(),
                t.getSourceStation().getCode(),
                t.getDestinationStation().getCode(),
                t.getDepartureTime(),
                t.getArrivalTime(),
                t.getFormattedDuration(),
                t.getDurationMinutes(),
                t.getDistanceKm(),
                evalClass,
                fare,
                avail,
                category,
                explanation,
                advantages,
                limitations,
                meetsDeadline,
                t.isDemo()
        );
    }

    private RecommendedTrainOption tagCategory(RecommendedTrainOption opt, String category, String reason) {
        return new RecommendedTrainOption(
                opt.trainId(), opt.trainNumber(), opt.trainName(), opt.trainType(),
                opt.sourceCode(), opt.destinationCode(), opt.departureTime(), opt.arrivalTime(),
                opt.formattedDuration(), opt.durationMinutes(), opt.distanceKm(),
                opt.evaluatedClass(), opt.fare(), opt.availableSeats(),
                category,
                reason + " " + opt.explanation(),
                opt.advantages(), opt.limitations(), opt.meetsDeadline(), opt.demoData()
        );
    }
}
