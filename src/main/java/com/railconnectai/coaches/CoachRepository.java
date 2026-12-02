package com.railconnectai.coaches;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoachRepository extends JpaRepository<Coach, Long> {
    List<Coach> findByTrainIdAndCoachClassOrderByPositionOrderAsc(Long trainId, String coachClass);
    List<Coach> findByTrainIdOrderByPositionOrderAsc(Long trainId);
}
