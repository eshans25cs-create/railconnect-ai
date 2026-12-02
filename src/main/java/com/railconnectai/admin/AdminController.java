package com.railconnectai.admin;

import com.railconnectai.audit.AuditLog;
import com.railconnectai.audit.AuditService;
import com.railconnectai.incidents.IncidentReportService;
import com.railconnectai.incidents.IncidentReportService.IncidentReportDto;
import com.railconnectai.luggage.ComplaintStatus;
import com.railconnectai.luggage.LuggageReportService;
import com.railconnectai.luggage.LuggageReportService.LuggageReportDto;
import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;
    private final LuggageReportService luggageReportService;
    private final IncidentReportService incidentReportService;
    private final AuditService auditService;
    private final SecurityService securityService;

    public AdminController(AdminService adminService,
                           LuggageReportService luggageReportService,
                           IncidentReportService incidentReportService,
                           AuditService auditService,
                           SecurityService securityService) {
        this.adminService = adminService;
        this.luggageReportService = luggageReportService;
        this.incidentReportService = incidentReportService;
        this.auditService = auditService;
        this.securityService = securityService;
    }

    public record UpdateStatusRequest(@NotNull ComplaintStatus status, String notes) {
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'RAILWAY_ADMIN')")
    public AdminService.AdminOverviewDto overview() {
        return adminService.getOverview();
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BOOKING_SUPPORT')")
    public List<AdminService.AdminBookingRecordDto> bookingRecords() {
        return adminService.getBookingSupportRecords();
    }

    @GetMapping("/luggage")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'LUGGAGE_SUPPORT')")
    public List<LuggageReportDto> allLuggage() {
        return luggageReportService.listAllForSupport();
    }

    @PatchMapping("/luggage/{reportId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'LUGGAGE_SUPPORT')")
    public LuggageReportDto updateLuggageStatus(@PathVariable Long reportId,
                                                @RequestBody UpdateStatusRequest req) {
        return luggageReportService.updateStatus(reportId, req.status(), req.notes(), requireUser());
    }

    @GetMapping("/incidents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'SECURITY_OFFICER')")
    public List<IncidentReportDto> allIncidents() {
        return incidentReportService.listAllForSecurity(requireUser());
    }

    @PatchMapping("/incidents/{reportId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'SECURITY_OFFICER')")
    public IncidentReportDto updateIncidentStatus(@PathVariable Long reportId,
                                                  @RequestBody UpdateStatusRequest req) {
        return incidentReportService.updateInvestigation(reportId, req.status(), req.notes(), requireUser());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<AuditLog> auditLogs() {
        return auditService.recentLogs();
    }

    private User requireUser() {
        return securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
    }
}
