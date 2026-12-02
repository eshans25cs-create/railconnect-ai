package com.railconnectai.incidents;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentReportRepository extends JpaRepository<IncidentReport, Long> {
    List<IncidentReport> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<IncidentReport> findAllByOrderByCreatedAtDesc();
}
