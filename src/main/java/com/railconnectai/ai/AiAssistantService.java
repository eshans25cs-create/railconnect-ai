package com.railconnectai.ai;

import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationRequest;
import com.railconnectai.recommendations.TrainRecommendationService;
import com.railconnectai.stations.Station;
import com.railconnectai.stations.StationRepository;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

@Service
public class AiAssistantService {

    private final TrainRepository trainRepository;
    private final StationRepository stationRepository;
    private final TrainRecommendationService recommendationService;
    private final AiConversationLogRepository conversationLogRepository;

    public AiAssistantService(TrainRepository trainRepository,
                              StationRepository stationRepository,
                              TrainRecommendationService recommendationService,
                              AiConversationLogRepository conversationLogRepository) {
        this.trainRepository = trainRepository;
        this.stationRepository = stationRepository;
        this.recommendationService = recommendationService;
        this.conversationLogRepository = conversationLogRepository;
    }

    public record AssistantReply(String intent, String answer, boolean demoData, boolean fallbackUsed) {
    }

    @Transactional
    public AssistantReply ask(String query, Long userId) {
        if (query == null || query.isBlank()) {
            return new AssistantReply("EMPTY", "Please ask a question about trains, availability, bookings, or safety.", true, true);
        }

        String lower = query.toLowerCase(Locale.ROOT);
        String intent;
        String answer;
        boolean fallback = false;

        if (lower.contains("emergency") || lower.contains("theft") || lower.contains("robbery") || lower.contains("harass")) {
            intent = "SAFETY_EMERGENCY";
            answer = "For immediate railway emergencies in India, call Railway Helpline 139 or RPF Security 182 (or 112). "
                    + "You can also submit a confidential incident report in the Safety & Incident module (Phase 8). "
                    + "Note: Submitting an in-app report does not automatically dispatch railway police unless an authorized integration is active.";
        } else if (lower.contains("luggage") || lower.contains("lost") || lower.contains("bag")) {
            intent = "LOST_LUGGAGE";
            answer = "To report lost luggage, use the Lost Luggage Reporting module (Phase 8) with your train number, coach, berth, "
                    + "last seen station, and optional luggage photos or ticket copy. You will receive a unique tracking reference.";
        } else if (lower.contains("cancel") || lower.contains("refund")) {
            intent = "CANCELLATION_HELP";
            answer = "You can cancel eligible confirmed bookings from the Ticket Management screen (Phase 7). "
                    + "Applicable cancellation charges and refund timelines are shown before you confirm.";
        } else if (lower.contains("before 8") || lower.contains("8 am") || lower.contains("8:00")
                || lower.contains("fastest") || lower.contains("train") || lower.contains("hyderabad")
                || lower.contains("mumbai") || lower.contains("bhopal") || lower.contains("3a") || lower.contains("ac 3")) {
            intent = "TRAIN_RECOMMENDATION";
            answer = buildTrainQueryAnswer(lower, userId);
        } else {
            intent = "GENERAL_FALLBACK";
            fallback = true;
            answer = "I am the RAILCONNECT AI Assistant (DEMO MODE). I can help you find trains (e.g. 'Which train reaches Hyderabad before 8 AM?'), "
                    + "explain AC 3 Tier availability, or guide you on cancellations, lost luggage, and emergency reporting.";
        }

        conversationLogRepository.save(new AiConversationLog(userId, query, answer, intent, fallback));
        return new AssistantReply(intent, answer, true, fallback);
    }

    private String buildTrainQueryAnswer(String lower, Long userId) {
        String destCode = detectDestinationCode(lower);
        LocalTime deadline = (lower.contains("before 8") || lower.contains("8 am") || lower.contains("8:00"))
                ? LocalTime.of(8, 0) : null;
        String prefClass = (lower.contains("3a") || lower.contains("ac 3")) ? "3A" : null;
        String priority = lower.contains("fastest") ? "FASTEST"
                : (lower.contains("cheapest") ? "CHEAPEST" : "BALANCED");

        if (destCode != null) {
            var res = recommendationService.recommend(new TrainRecommendationRequest(
                    "NDLS", destCode, LocalDate.now().plusDays(1), 1,
                    prefClass, deadline, null, null, priority
            ), userId);

            if (res.bestOverall() != null) {
                var best = "FASTEST".equals(priority) && res.fastest() != null ? res.fastest() : res.bestOverall();
                return "[DEMO DATA] Top match from NDLS to " + destCode + ": "
                        + best.trainNumber() + " " + best.trainName()
                        + " (Departs " + best.departureTime() + ", Arrives " + best.arrivalTime()
                        + ", Duration " + best.formattedDuration() + "). "
                        + "Class " + best.evaluatedClass() + " has " + best.availableSeats()
                        + " simulated berths at ₹" + best.fare() + ". "
                        + (res.allEligible().size() > 1 ? "Total eligible trains: " + res.allEligible().size() + "." : "");
            }
            if (!res.alternativesAfterDeadline().isEmpty()) {
                var alt = res.alternativesAfterDeadline().get(0);
                return "[DEMO DATA] No trains from NDLS to " + destCode + " meet your arrival deadline. "
                        + "Closest alternative: " + alt.trainNumber() + " " + alt.trainName()
                        + " arriving at " + alt.arrivalTime() + ".";
            }
        }

        List<Train> all = trainRepository.findByActiveTrueOrderByDepartureTimeAsc();
        if (all.isEmpty()) {
            return "No trains are currently available in the database.";
        }
        StringBuilder sb = new StringBuilder("[DEMO DATA] Active demo trains in system: ");
        all.stream().limit(4).forEach(t -> sb.append(t.getTrainNumber()).append(" ")
                .append(t.getTrainName()).append(" (")
                .append(t.getSourceStation().getCode()).append("→")
                .append(t.getDestinationStation().getCode()).append(", Arr ")
                .append(t.getArrivalTime()).append("); "));
        return sb.toString();
    }

    private String detectDestinationCode(String lower) {
        List<Station> stations = stationRepository.findAll();
        for (Station s : stations) {
            if (lower.contains(s.getCity().toLowerCase(Locale.ROOT))
                    || lower.contains(s.getCode().toLowerCase(Locale.ROOT))) {
                if (!"NDLS".equalsIgnoreCase(s.getCode())) {
                    return s.getCode();
                }
            }
        }
        return null;
    }
}
