package com.railconnectai.authentication;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findTopByTargetIdentifierIgnoreCaseAndPurposeOrderByCreatedAtDesc(
            String targetIdentifier, OtpPurpose purpose);

    List<OtpVerification> findByTargetIdentifierIgnoreCaseAndPurposeAndConsumedFalse(
            String targetIdentifier, OtpPurpose purpose);
}
