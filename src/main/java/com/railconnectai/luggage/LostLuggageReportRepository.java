package com.railconnectai.luggage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LostLuggageReportRepository extends JpaRepository<LostLuggageReport, Long> {
    List<LostLuggageReport> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<LostLuggageReport> findAllByOrderByCreatedAtDesc();
}
