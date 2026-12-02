package com.railconnectai.coaches;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Modular Java-compatible coach media and layout descriptor service.
 * Keeps coach rendering metadata decoupled from booking and payment logic
 * so future authorized 3D clients can plug in without modifying core booking flows.
 */
@Service
public class CoachMediaService {

    private final CoachRepository coachRepository;

    public CoachMediaService(CoachRepository coachRepository) {
        this.coachRepository = coachRepository;
    }

    public record CoachLayoutResponse(
            Long coachId,
            String coachNumber,
            String coachClass,
            String trainNumber,
            String trainName,
            String layoutCode,
            int totalBerths,
            int totalBays,
            int berthsPerBay,
            String description,
            boolean simulationOnly
    ) {
    }

    public record CoachMediaResponse(
            Long coachId,
            String coachNumber,
            String coachClass,
            String panoramicMediaKey,
            String exteriorStyle,
            String interiorAmbiance,
            List<String> walkthroughStops,
            String simulationNotice
    ) {
    }

    @Transactional(readOnly = true)
    public CoachLayoutResponse getCoachLayout(Long coachId) {
        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException("Coach not found: " + coachId));
        CoachLayout layout = coach.getLayout();
        int berthsPerBay = switch (coach.getCoachClass()) {
            case "1A" -> 4;
            case "2A" -> 6;
            case "CC", "EC" -> 5;
            default -> 8;
        };
        int totalBays = (int) Math.ceil((double) layout.getTotalBerths() / berthsPerBay);

        return new CoachLayoutResponse(
                coach.getId(),
                coach.getCoachNumber(),
                coach.getCoachClass(),
                coach.getTrain().getTrainNumber(),
                coach.getTrain().getTrainName(),
                layout.getLayoutCode(),
                layout.getTotalBerths(),
                totalBays,
                berthsPerBay,
                layout.getDescription(),
                true
        );
    }

    @Transactional(readOnly = true)
    public CoachMediaResponse getCoachMedia(Long coachId) {
        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException("Coach not found: " + coachId));
        String cls = coach.getCoachClass();
        String exterior = switch (cls) {
            case "1A", "2A", "3A" -> "LHB_RED_SILVER_AC";
            case "CC", "EC" -> "VANDE_BHARAT_AERO_BLUE";
            default -> "LHB_SLEEPER_NAVY";
        };
        String ambiance = switch (cls) {
            case "1A" -> "Private Coupe · Warm Ambient LED · Plush Carpeted Aisle";
            case "2A" -> "Curtained 2-Tier Bays · Reading Lamps · Wide Window";
            case "3A" -> "LHB AC 3-Tier · Blue Ergonomic Berths · Panoramic Tinted Glass";
            case "CC", "EC" -> "180° Rotating Aero Seats · Overhead Luggage Racks · Panoramic Glass";
            default -> "Ventilated Sleeper Coach · Steel Louvers · Classic 8-Berth Bay";
        };
        List<String> stops = List.of(
                "Coach Exterior & Vestibule",
                "Entryway & Washroom Corridor",
                "Front Bays (Bays 1-3)",
                "Mid-Coach Panoramic Aisle (Bays 4-6)",
                "Rear Bays & Window View (Bays 7-9)"
        );
        return new CoachMediaResponse(
                coach.getId(),
                coach.getCoachNumber(),
                cls,
                coach.getLayout().getPanoramicMediaKey(),
                exterior,
                ambiance,
                stops,
                "Interactive Java/CSS panoramic simulation (pre-rendered coach bays, not live browser WebGL)."
        );
    }

    @Transactional(readOnly = true)
    public List<CoachSummary> listAllDemoCoaches() {
        return coachRepository.findAll().stream()
                .map(c -> new CoachSummary(
                        c.getId(),
                        c.getTrain().getId(),
                        c.getTrain().getTrainNumber(),
                        c.getTrain().getTrainName(),
                        c.getCoachNumber(),
                        c.getCoachClass()
                ))
                .toList();
    }

    public record CoachSummary(
            Long coachId,
            Long trainId,
            String trainNumber,
            String trainName,
            String coachNumber,
            String coachClass
    ) {
        public String label() {
            return trainNumber + " · " + coachNumber + " (" + coachClass + ")";
        }
    }
}
