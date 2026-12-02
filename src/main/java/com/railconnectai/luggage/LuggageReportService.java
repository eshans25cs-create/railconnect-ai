package com.railconnectai.luggage;

import com.railconnectai.audit.AuditService;
import com.railconnectai.evidence.EvidenceFileRepository;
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
public class LuggageReportService {

    private final LostLuggageReportRepository reportRepository;
    private final EvidenceFileRepository evidenceFileRepository;
    private final InAppNotificationRepository notificationRepository;
    private final AuditService auditService;

    public LuggageReportService(LostLuggageReportRepository reportRepository,
                                EvidenceFileRepository evidenceFileRepository,
                                InAppNotificationRepository notificationRepository,
                                AuditService auditService) {
        this.reportRepository = reportRepository;
        this.evidenceFileRepository = evidenceFileRepository;
        this.notificationRepository = notificationRepository;
        this.auditService = auditService;
    }

    public record CreateLuggageReportRequest(
            @NotBlank String passengerName,
            @NotBlank String contactInfo,
            @NotBlank String trainNumber,
            String trainName,
            @NotNull LocalDate journeyDate,
            String coachNumber,
            String berthNumber,
            @NotBlank String lastSeenStation,
            String approximateTime,
            @NotBlank String luggageCategory,
            @NotBlank String luggageColor,
            String brand,
            @NotBlank String description
    ) {
    }

    public record LuggageReportDto(
            Long id,
            String complaintReference,
            String passengerName,
            String trainNumber,
            LocalDate journeyDate,
            String lastSeenStation,
            String luggageCategory,
            String luggageColor,
            String description,
            ComplaintStatus status,
            String staffNotes,
            int evidenceCount,
            Instant createdAt
    ) {
    }

    @Transactional
    public LuggageReportDto submit(CreateLuggageReportRequest req, User user) {
        String ref = "LUG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        LostLuggageReport report = reportRepository.save(new LostLuggageReport(
                ref, user, req.passengerName().trim(), req.contactInfo().trim(),
                req.trainNumber().trim(), req.trainName(), req.journeyDate(),
                req.coachNumber(), req.berthNumber(), req.lastSeenStation().trim(),
                req.approximateTime(), req.luggageCategory().trim(), req.luggageColor().trim(),
                req.brand(), req.description().trim()
        ));

        notificationRepository.save(new InAppNotification(
                user,
                "Lost Luggage Report Submitted (" + ref + ")",
                "Your lost luggage complaint for train " + report.getTrainNumber() + " has been logged.",
                "LUGGAGE"
        ));
        return toDto(report);
    }

    @Transactional(readOnly = true)
    public List<LuggageReportDto> listForUser(User user) {
        return reportRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LuggageReportDto> listAllForSupport() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public LuggageReportDto getById(Long reportId, User user) {
        LostLuggageReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Luggage report not found: " + reportId));
        if (!report.getUser().getId().equals(user.getId()) && !isLuggageStaff(user)) {
            throw new AccessDeniedException("Unauthorized access to luggage report.");
        }
        return toDto(report);
    }

    @Transactional
    public LuggageReportDto updateStatus(Long reportId, ComplaintStatus newStatus, String notes, User staff) {
        if (!isLuggageStaff(staff)) {
            throw new AccessDeniedException("Only authorized luggage support staff can update status.");
        }
        LostLuggageReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Luggage report not found: " + reportId));
        report.setStatus(newStatus);
        if (notes != null && !notes.isBlank()) {
            report.setStaffNotes(notes.trim());
        }
        reportRepository.save(report);

        notificationRepository.save(new InAppNotification(
                report.getUser(),
                "Luggage Report Updated (" + report.getComplaintReference() + ")",
                "Status changed to " + newStatus + (notes != null && !notes.isBlank() ? ": " + notes : ""),
                "LUGGAGE"
        ));
        auditService.record(staff, "LUGGAGE_STATUS_UPDATE", "LOST_LUGGAGE",
                report.getComplaintReference(), "Status -> " + newStatus);
        return toDto(report);
    }

    private boolean isLuggageStaff(User user) {
        return user.getRoles().stream().anyMatch(r ->
                "ROLE_SUPER_ADMIN".equals(r.getName()) || "ROLE_LUGGAGE_SUPPORT".equals(r.getName()));
    }

    private LuggageReportDto toDto(LostLuggageReport r) {
        int evidenceCount = evidenceFileRepository.findByReportTypeAndReportId("LUGGAGE", r.getId()).size();
        return new LuggageReportDto(
                r.getId(), r.getComplaintReference(), r.getPassengerName(), r.getTrainNumber(),
                r.getJourneyDate(), r.getLastSeenStation(), r.getLuggageCategory(),
                r.getLuggageColor(), r.getDescription(), r.getStatus(), r.getStaffNotes(),
                evidenceCount, r.getCreatedAt()
        );
    }
}
