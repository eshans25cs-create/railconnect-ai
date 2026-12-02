package com.railconnectai.coaches;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CoachLayoutRepository extends JpaRepository<CoachLayout, Long> {
    Optional<CoachLayout> findByCoachClass(String coachClass);
}
