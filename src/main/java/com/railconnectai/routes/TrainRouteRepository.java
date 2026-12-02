package com.railconnectai.routes;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrainRouteRepository extends JpaRepository<TrainRoute, Long> {
    Optional<TrainRoute> findByTrainId(Long trainId);
}
