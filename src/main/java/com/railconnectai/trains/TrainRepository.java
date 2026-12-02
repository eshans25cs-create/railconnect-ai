package com.railconnectai.trains;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainRepository extends JpaRepository<Train, Long> {
    List<Train> findByActiveTrueOrderByDepartureTimeAsc();
    List<Train> findBySourceStationCodeAndDestinationStationCodeAndActiveTrue(String sourceCode, String destinationCode);
}
