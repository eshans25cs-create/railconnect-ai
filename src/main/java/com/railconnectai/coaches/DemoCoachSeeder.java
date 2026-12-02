package com.railconnectai.coaches;

import com.railconnectai.seats.Seat;
import com.railconnectai.seats.SeatRepository;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Profile("demo")
public class DemoCoachSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoCoachSeeder.class);

    private final TrainRepository trainRepository;
    private final CoachLayoutRepository layoutRepository;
    private final CoachRepository coachRepository;
    private final SeatRepository seatRepository;

    public DemoCoachSeeder(TrainRepository trainRepository,
                           CoachLayoutRepository layoutRepository,
                           CoachRepository coachRepository,
                           SeatRepository seatRepository) {
        this.trainRepository = trainRepository;
        this.layoutRepository = layoutRepository;
        this.coachRepository = coachRepository;
        this.seatRepository = seatRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (coachRepository.count() > 0) {
            return;
        }

        Map<String, CoachLayout> layoutsByClass = layoutRepository.findAll().stream()
                .collect(Collectors.toMap(CoachLayout::getCoachClass, l -> l));

        List<Train> trains = trainRepository.findAll();
        int totalCoaches = 0;

        for (Train train : trains) {
            int order = 1;
            for (String rawClass : train.getSupportedClasses().split(",")) {
                String cls = rawClass.trim().toUpperCase();
                String layoutKey = "EC".equals(cls) ? "CC" : cls;
                CoachLayout layout = layoutsByClass.get(layoutKey);
                if (layout == null) {
                    continue;
                }
                int count = ("3A".equals(cls) || "CC".equals(cls)) ? 2 : 1;
                for (int i = 1; i <= count; i++) {
                    String prefix = switch (cls) {
                        case "SL" -> "S";
                        case "3A" -> "B";
                        case "2A" -> "A";
                        case "1A" -> "H";
                        case "EC" -> "E";
                        default -> "C";
                    };
                    Coach coach = coachRepository.save(new Coach(train, prefix + i, cls, layout, order++));
                    seedSeatsForCoach(coach, cls, layout.getTotalBerths());
                    totalCoaches++;
                }
            }
        }
        log.info("DEMO MODE: Seeded {} coaches and berth layouts across {} trains.", totalCoaches, trains.size());
    }

    private void seedSeatsForCoach(Coach coach, String cls, int totalBerths) {
        List<Seat> seats = new ArrayList<>(totalBerths);
        for (int num = 1; num <= totalBerths; num++) {
            String berthType;
            boolean windowSide = false;
            boolean aisleSide = false;

            if ("CC".equals(cls) || "EC".equals(cls)) {
                int pos = (num - 1) % 5;
                if (pos == 0 || pos == 4) {
                    berthType = "WINDOW";
                    windowSide = true;
                } else if (pos == 2 || pos == 3) {
                    berthType = "AISLE";
                    aisleSide = true;
                } else {
                    berthType = "MIDDLE";
                }
            } else if ("2A".equals(cls)) {
                int pos = (num - 1) % 6;
                berthType = switch (pos) {
                    case 0, 2 -> "LOWER";
                    case 1, 3 -> "UPPER";
                    case 4 -> "SIDE_LOWER";
                    default -> "SIDE_UPPER";
                };
                windowSide = (pos == 0 || pos == 1 || pos == 4 || pos == 5);
                aisleSide = !windowSide;
            } else if ("1A".equals(cls)) {
                int pos = (num - 1) % 4;
                berthType = (pos == 0 || pos == 2) ? "LOWER" : "UPPER";
                windowSide = (pos == 0 || pos == 1);
                aisleSide = !windowSide;
            } else {
                // 3A and SL 8-berth bay
                int pos = (num - 1) % 8;
                berthType = switch (pos) {
                    case 0, 3 -> "LOWER";
                    case 1, 4 -> "MIDDLE";
                    case 2, 5 -> "UPPER";
                    case 6 -> "SIDE_LOWER";
                    default -> "SIDE_UPPER";
                };
                windowSide = (pos == 0 || pos == 1 || pos == 2 || pos == 6 || pos == 7);
                aisleSide = !windowSide;
            }

            boolean accessible = "LOWER".equals(berthType) && num <= 8;
            seats.add(new Seat(coach, num, berthType, windowSide, aisleSide, accessible));
        }
        seatRepository.saveAll(seats);
    }
}
