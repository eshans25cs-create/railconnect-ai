package com.railconnectai.availability;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilitySnapshotRepository extends JpaRepository<AvailabilitySnapshot, Long> {
}
