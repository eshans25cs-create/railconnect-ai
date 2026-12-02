package com.railconnectai.trains;

import com.railconnectai.routes.TrainRouteRepository;
import com.railconnectai.routes.TrainStop;
import com.railconnectai.routes.TrainStopRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class DemoRailwayDataProvider implements RailwayDataProvider {

    private final TrainRepository trainRepository;
    private final TrainRouteRepository trainRouteRepository;
    private final TrainStopRepository trainStopRepository;

    public DemoRailwayDataProvider(TrainRepository trainRepository,
                                   TrainRouteRepository trainRouteRepository,
                                   TrainStopRepository trainStopRepository) {
        this.trainRepository = trainRepository;
        this.trainRouteRepository = trainRouteRepository;
        this.trainStopRepository = trainStopRepository;
    }

    @Override
    public List<Train> searchTrains(String sourceCode, String destinationCode, LocalDate journeyDate) {
        if (sourceCode == null || sourceCode.isBlank() || destinationCode == null || destinationCode.isBlank()) {
            return trainRepository.findByActiveTrueOrderByDepartureTimeAsc();
        }
        return trainRepository.findBySourceStationCodeAndDestinationStationCodeAndActiveTrue(
                sourceCode.trim().toUpperCase(),
                destinationCode.trim().toUpperCase());
    }

    @Override
    public Optional<Train> findTrainById(Long trainId) {
        return trainRepository.findById(trainId);
    }

    @Override
    public List<TrainStop> getRouteStops(Long trainId) {
        return trainRouteRepository.findByTrainId(trainId)
                .map(route -> trainStopRepository.findByRouteIdOrderByStopSequenceAsc(route.getId()))
                .orElse(List.of());
    }

    @Override
    public int getSimulatedAvailableSeats(Train train, String travelClass, LocalDate journeyDate) {
        if (!train.supportsClass(travelClass)) {
            return 0;
        }
        // Deterministic demo availability derived from train number + date + class
        int seed = Math.abs((train.getTrainNumber() + travelClass + journeyDate).hashCode());
        return 6 + (seed % 42);
    }

    @Override
    public boolean isDemoProvider() {
        return true;
    }
}
