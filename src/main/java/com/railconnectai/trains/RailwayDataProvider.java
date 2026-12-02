package com.railconnectai.trains;

import com.railconnectai.routes.TrainStop;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Adapter boundary separating core booking/AI logic from external Indian Railways providers.
 * Mode A uses DemoRailwayDataProvider; Mode B will plug in an authorized IRCTC/CRIS adapter.
 */
public interface RailwayDataProvider {

    List<Train> searchTrains(String sourceCode, String destinationCode, LocalDate journeyDate);

    Optional<Train> findTrainById(Long trainId);

    List<TrainStop> getRouteStops(Long trainId);

    int getSimulatedAvailableSeats(Train train, String travelClass, LocalDate journeyDate);

    boolean isDemoProvider();
}
