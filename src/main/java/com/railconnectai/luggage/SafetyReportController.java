package com.railconnectai.luggage;

import com.railconnectai.evidence.EvidenceStorageService;
import com.railconnectai.incidents.IncidentReportService;
import com.railconnectai.incidents.IncidentReportService.CreateIncidentRequest;
import com.railconnectai.incidents.IncidentReportService.IncidentReportDto;
import com.railconnectai.luggage.LuggageReportService.CreateLuggageReportRequest;
import com.railconnectai.luggage.LuggageReportService.LuggageReportDto;
import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class SafetyReportController {

    private final LuggageReportService luggageReportService;
    private final IncidentReportService incidentReportService;
    private final EvidenceStorageService evidenceStorageService;
    private final SecurityService securityService;

    public SafetyReportController(LuggageReportService luggageReportService,
                                  IncidentReportService incidentReportService,
                                  EvidenceStorageService evidenceStorageService,
                                  SecurityService securityService) {
        this.luggageReportService = luggageReportService;
        this.incidentReportService = incidentReportService;
        this.evidenceStorageService = evidenceStorageService;
        this.securityService = securityService;
    }

    @PostMapping("/luggage")
    public ResponseEntity<LuggageReportDto> submitLuggage(@Valid @RequestBody CreateLuggageReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(luggageReportService.submit(request, requireUser()));
    }

    @GetMapping("/luggage")
    public List<LuggageReportDto> myLuggageReports() {
        return luggageReportService.listForUser(requireUser());
    }

    @GetMapping("/luggage/{reportId}")
    public LuggageReportDto getLuggageReport(@PathVariable Long reportId) {
        return luggageReportService.getById(reportId, requireUser());
    }

    @PostMapping("/incidents")
    public ResponseEntity<IncidentReportDto> submitIncident(@Valid @RequestBody CreateIncidentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentReportService.submit(request, requireUser()));
    }

    @GetMapping("/incidents")
    public List<IncidentReportDto> myIncidentReports() {
        return incidentReportService.listForUser(requireUser());
    }

    @GetMapping("/incidents/{reportId}")
    public IncidentReportDto getIncidentReport(@PathVariable Long reportId) {
        return incidentReportService.getById(reportId, requireUser());
    }

    @PostMapping("/{reportType}/{reportId}/evidence")
    public ResponseEntity<Map<String, Object>> uploadEvidence(
            @PathVariable String reportType,
            @PathVariable Long reportId,
            @RequestParam("file") MultipartFile file) throws IOException {
        User user = requireUser();
        // Verify ownership before attaching evidence
        if ("LUGGAGE".equalsIgnoreCase(reportType)) {
            luggageReportService.getById(reportId, user);
        } else if ("INCIDENT".equalsIgnoreCase(reportType)) {
            incidentReportService.getById(reportId, user);
        } else {
            throw new IllegalArgumentException("Unsupported report type: " + reportType);
        }

        var saved = evidenceStorageService.store(
                reportType.toUpperCase(),
                reportId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getBytes(),
                user
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "evidenceId", saved.getId(),
                "filename", saved.getOriginalFilename(),
                "contentType", saved.getContentType(),
                "sizeBytes", saved.getFileSizeBytes()
        ));
    }

    private User requireUser() {
        return securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
    }
}
