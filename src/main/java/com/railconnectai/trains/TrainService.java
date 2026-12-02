package com.railconnectai.trains;

import com.railconnectai.stations.Station;
import com.railconnectai.stations.StationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrainService {

    private final TrainRepository trainRepository;
    private final StationRepository stationRepository;

    public TrainService(TrainRepository trainRepository, StationRepository stationRepository) {
        this.trainRepository = trainRepository;
        this.stationRepository = stationRepository;
    }

    public List<Station> getAllStations() {
        return stationRepository.findAllByOrderByNameAsc();
    }

    public List<Train> getAllActiveTrains() {
        return trainRepository.findByActiveTrueOrderByDepartureTimeAsc();
    }

    public List<Train> searchTrains(String sourceCode, String destinationCode) {
        if (sourceCode == null || destinationCode == null) {
            return getAllActiveTrains();
        }
        return trainRepository.findBySourceStationCodeAndDestinationStationCodeAndActiveTrue(
                sourceCode, destinationCode);
    }
}
