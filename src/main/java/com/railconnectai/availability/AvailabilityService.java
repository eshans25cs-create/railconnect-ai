package com.railconnectai.availability;

import com.railconnectai.coaches.Coach;
import com.railconnectai.coaches.CoachRepository;
import com.railconnectai.seats.Seat;
import com.railconnectai.seats.SeatRepository;
import com.railconnectai.seats.SeatStatus;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AvailabilityService {

    private final TrainRepository trainRepository;
    private final CoachRepository coachRepository;
    private final SeatRepository seatRepository;
    private final AvailabilitySnapshotRepository snapshotRepository;

    public AvailabilityService(TrainRepository trainRepository,
                               CoachRepository coachRepository,
                               SeatRepository seatRepository,
                               AvailabilitySnapshotRepository snapshotRepository) {
        this.trainRepository = trainRepository;
        this.coachRepository = coachRepository;
        this.seatRepository = seatRepository;
        this.snapshotRepository = snapshotRepository;
    }

    public record SeatAvailabilityDto(
            Long seatId,
            Long coachId,
            String coachNumber,
            int berthNumber,
            String berthType,
            boolean windowSide,
            boolean aisleSide,
            boolean accessible,
            SeatStatus status
    ) {
    }

    public record CoachSeatsDto(
            Long coachId,
            String coachNumber,
            String coachClass,
            String layoutDescription,
            int availableCount,
            List<SeatAvailabilityDto> seats
    ) {
    }

    public record TrainAvailabilityResponse(
            Long trainId,
            String trainNumber,
            String trainName,
            LocalDate journeyDate,
            String travelClass,
            int totalAvailableBerths,
            int racCount,
            int waitingListCount,
            String statusLabel,
            BigDecimal fare,
            Instant fetchedAt,
            boolean demoData,
            List<String> coachNumbers,
            List<CoachSeatsDto> coaches
    ) {
    }

    @Transactional
    public TrainAvailabilityResponse getAvailability(Long trainId, LocalDate journeyDate, String travelClass) {
        Train train = trainRepository.findById(trainId)
                .orElseThrow(() -> new IllegalArgumentException("Train not found: " + trainId));

        String cls = travelClass.trim().toUpperCase();
        if (!train.supportsClass(cls)) {
            throw new IllegalArgumentException("Train " + train.getTrainNumber() + " does not support class " + cls);
        }

        List<Coach> coaches = coachRepository.findByTrainIdAndCoachClassOrderByPositionOrderAsc(trainId, cls);
        List<CoachSeatsDto> coachDtos = new ArrayList<>();
        List<String> coachNumbers = new ArrayList<>();
        int totalAvailable = 0;

        for (Coach coach : coaches) {
            coachNumbers.add(coach.getCoachNumber());
            List<SeatAvailabilityDto> seatDtos = computeCoachSeats(train.getTrainNumber(), coach, journeyDate);
            int availInCoach = (int) seatDtos.stream()
                    .filter(s -> s.status() == SeatStatus.AVAILABLE_DEMO)
                    .count();
            totalAvailable += availInCoach;
            coachDtos.add(new CoachSeatsDto(
                    coach.getId(),
                    coach.getCoachNumber(),
                    coach.getCoachClass(),
                    coach.getLayout().getDescription(),
                    availInCoach,
                    seatDtos
            ));
        }

        BigDecimal fare = train.getFareForClass(cls);
        if (fare == null) {
            fare = train.getLowestAvailableFare();
        }
        String statusLabel = totalAvailable > 0
                ? "AVAILABLE-" + totalAvailable + " (DEMO)"
                : "RAC-4 (DEMO)";
        int racCount = totalAvailable > 0 ? 0 : 4;
        int wlCount = 0;
        Instant now = Instant.now();

        snapshotRepository.save(new AvailabilitySnapshot(
                train, journeyDate, cls, totalAvailable, racCount, wlCount, statusLabel, fare, train.isDemo()));

        return new TrainAvailabilityResponse(
                train.getId(),
                train.getTrainNumber(),
                train.getTrainName(),
                journeyDate,
                cls,
                totalAvailable,
                racCount,
                wlCount,
                statusLabel,
                fare,
                now,
                train.isDemo(),
                coachNumbers,
                coachDtos
        );
    }

    @Transactional(readOnly = true)
    public List<SeatAvailabilityDto> getCoachSeats(Long coachId, LocalDate journeyDate) {
        Coach coach = coachRepository.findById(coachId)
                .orElseThrow(() -> new IllegalArgumentException("Coach not found: " + coachId));
        return computeCoachSeats(coach.getTrain().getTrainNumber(), coach, journeyDate);
    }

    private List<SeatAvailabilityDto> computeCoachSeats(String trainNumber, Coach coach, LocalDate journeyDate) {
        List<Seat> seats = seatRepository.findByCoachIdOrderByBerthNumberAsc(coach.getId());
        List<SeatAvailabilityDto> result = new ArrayList<>(seats.size());
        for (Seat seat : seats) {
            SeatStatus status = simulateSeatStatus(trainNumber, coach.getCoachNumber(), seat.getBerthNumber(), journeyDate);
            result.add(new SeatAvailabilityDto(
                    seat.getId(),
                    coach.getId(),
                    coach.getCoachNumber(),
                    seat.getBerthNumber(),
                    seat.getBerthType(),
                    seat.isWindowSide(),
                    seat.isAisleSide(),
                    seat.isAccessible(),
                    status
            ));
        }
        return result;
    }

    private SeatStatus simulateSeatStatus(String trainNumber, String coachNumber, int berthNumber, LocalDate date) {
        int hash = Math.abs((trainNumber + "-" + coachNumber + "-" + berthNumber + "-" + date).hashCode()) % 10;
        if (hash == 0) {
            return SeatStatus.BLOCKED;
        }
        if (hash <= 4) {
            return SeatStatus.OCCUPIED;
        }
        return SeatStatus.AVAILABLE_DEMO;
    }
}
