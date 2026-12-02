package com.railconnectai.incidents;

import com.railconnectai.audit.AuditService;
import com.railconnectai.evidence.EvidenceFileRepository;
import com.railconnectai.luggage.ComplaintStatus;
import com.railconnectai.notifications.InAppNotification;
import com.railconnectai.notifications.InAppNotificationRepository;
import com.railconnectai.users.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class IncidentReportService {

    private final IncidentReportRepository incidentRepository;
    private final EvidenceFileRepository evidenceFileRepository;
    private final InAppNotificationRepository notificationRepository;
    private final AuditService auditService;

    public IncidentReportService(IncidentReportRepository incidentRepository,
                                 EvidenceFileRepository evidenceFileRepository,
                                 InAppNotificationRepository notificationRepository,
                                 AuditService auditService) {
        this.incidentRepository = incidentRepository;
        this.evidenceFileRepository = evidenceFileRepository;
        this.notificationRepository = notificationRepository;
        this.auditService = auditService;
    }

    public record CreateIncidentRequest(
            @NotBlank String passengerName,
            @NotBlank String contactInfo,
            @NotNull IncidentCategory category,
            @NotNull LocalDate incidentDate,
            String incidentTime,
            String trainNumber,
            String trainName,
            String coachNumber,
            String berthNumber,
            String stationName,
            String locationDescription,
            @NotBlank String incidentDescription,
            String witnessInfo
    ) {
    }

    public record IncidentReportDto(
            Long id,
            String incidentReference,
            IncidentCategory category,
            LocalDate incidentDate,
            String trainNumber,
            String stationName,
            String incidentDescription,
            ComplaintStatus status,
            String confidentialNotes,
            int evidenceCount,
            Instant createdAt
    ) {
    }

    @Transactional
    public IncidentReportDto submit(CreateIncidentRequest req, User user) {
        String ref = "INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        IncidentReport report = incidentRepository.save(new IncidentReport(
                ref, user, req.passengerName().trim(), req.contactInfo().trim(),
                req.category(), req.incidentDate(), req.incidentTime(),
                req.trainNumber(), req.trainName(), req.coachNumber(), req.berthNumber(),
                req.stationName(), req.locationDescription(), req.incidentDescription().trim(),
                req.witnessInfo()
        ));

        notificationRepository.save(new InAppNotification(
                user,
                "Confidential Incident Report Logged (" + ref + ")",
                "Your " + req.category() + " report has been securely recorded for authorized security review.",
                "SECURITY"
        ));
        return toDto(report);
    }

    @Transactional(readOnly = true)
    public List<IncidentReportDto> listForUser(User user) {
        return incidentRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidentReportDto> listAllForSecurity(User officer) {
        if (!isSecurityOfficer(officer)) {
            throw new AccessDeniedException("Only authorized security officers can view all incident reports.");
        }
        return incidentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public IncidentReportDto getById(Long reportId, User user) {
        IncidentReport report = incidentRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found: " + reportId));
        if (!report.getUser().getId().equals(user.getId()) && !isSecurityOfficer(user)) {
            throw new AccessDeniedException("Confidential incident report access denied.");
        }
        auditService.record(user, "INCIDENT_VIEW", "INCIDENT_REPORT", report.getIncidentReference(), "Viewed report");
        return toDto(report);
    }

    @Transactional
    public IncidentReportDto updateInvestigation(Long reportId, ComplaintStatus newStatus, String notes, User officer) {
        if (!isSecurityOfficer(officer)) {
            throw new AccessDeniedException("Only authorized security officers can update incident investigations.");
        }
        IncidentReport report = incidentRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found: " + reportId));
        report.setStatus(newStatus);
        if (notes != null && !notes.isBlank()) {
            report.setConfidentialNotes(notes.trim());
        }
        incidentRepository.save(report);

        notificationRepository.save(new InAppNotification(
                report.getUser(),
                "Incident Report Status Updated (" + report.getIncidentReference() + ")",
                "Your incident report status is now " + newStatus + ".",
                "SECURITY"
        ));
        auditService.record(officer, "INCIDENT_INVESTIGATION_UPDATE", "INCIDENT_REPORT",
                report.getIncidentReference(), "Status -> " + newStatus);
        return toDto(report);
    }

    private boolean isSecurityOfficer(User user) {
        return user.getRoles().stream().anyMatch(r ->
                "ROLE_SUPER_ADMIN".equals(r.getName()) || "ROLE_SECURITY_OFFICER".equals(r.getName()));
    }

    private IncidentReportDto toDto(IncidentReport r) {
        int evidenceCount = evidenceFileRepository.findByReportTypeAndReportId("INCIDENT", r.getId()).size();
        return new IncidentReportDto(
                r.getId(), r.getIncidentReference(), r.getCategory(), r.getIncidentDate(),
                r.getTrainNumber(), r.getStationName(), r.getIncidentDescription(),
                r.getStatus(), r.getConfidentialNotes(), evidenceCount, r.getCreatedAt()
        );
    }
}
