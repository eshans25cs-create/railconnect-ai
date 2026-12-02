package com.railconnectai.routes;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainStopRepository extends JpaRepository<TrainStop, Long> {
    List<TrainStop> findByRouteIdOrderByStopSequenceAsc(Long routeId);
}
