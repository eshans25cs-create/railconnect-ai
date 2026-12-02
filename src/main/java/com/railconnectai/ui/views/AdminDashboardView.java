package com.railconnectai.ui.views;

import com.railconnectai.admin.AdminService;
import com.railconnectai.admin.AdminService.AdminBookingRecordDto;
import com.railconnectai.audit.AuditLog;
import com.railconnectai.audit.AuditService;
import com.railconnectai.incidents.IncidentReportService;
import com.railconnectai.incidents.IncidentReportService.IncidentReportDto;
import com.railconnectai.luggage.ComplaintStatus;
import com.railconnectai.luggage.LuggageReportService;
import com.railconnectai.luggage.LuggageReportService.LuggageReportDto;
import com.railconnectai.security.SecurityService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.Set;
import java.util.stream.Collectors;

@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Admin & Security Command | RAILCONNECT AI")
@RolesAllowed({"SUPER_ADMIN", "RAILWAY_ADMIN", "BOOKING_SUPPORT", "SECURITY_OFFICER", "LUGGAGE_SUPPORT", "CUSTOMER_SUPPORT"})
public class AdminDashboardView extends VerticalLayout {

    private final AdminService adminService;
    private final LuggageReportService luggageService;
    private final IncidentReportService incidentService;
    private final AuditService auditService;
    private final SecurityService securityService;

    private final VerticalLayout contentArea = new VerticalLayout();

    public AdminDashboardView(AdminService adminService,
                              LuggageReportService luggageService,
                              IncidentReportService incidentService,
                              AuditService auditService,
                              SecurityService securityService) {
        this.adminService = adminService;
        this.luggageService = luggageService;
        this.incidentService = incidentService;
        this.auditService = auditService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        User current = securityService.getAuthenticatedUser().orElseThrow();
        Set<String> roles = current.getRoles().stream().map(r -> r.getName()).collect(Collectors.toSet());

        H2 title = new H2("Administrative & Security Operations");
        title.getStyle().set("margin", "0");

        Tabs tabs = new Tabs();
        if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_RAILWAY_ADMIN")) {
            tabs.add(new Tab("Overview"));
        }
        if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_LUGGAGE_SUPPORT")) {
            tabs.add(new Tab("Luggage Support"));
        }
        if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_SECURITY_OFFICER")) {
            tabs.add(new Tab("Security Officer"));
        }
        if (roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_BOOKING_SUPPORT")) {
            tabs.add(new Tab("Booking Support"));
        }
        if (roles.contains("ROLE_SUPER_ADMIN")) {
            tabs.add(new Tab("Audit Logs"));
        }

        contentArea.setPadding(false);
        contentArea.setWidthFull();

        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() != null) {
                renderTab(e.getSelectedTab().getLabel(), current);
            }
        });

        add(title, tabs, contentArea);
        if (tabs.getComponentCount() > 0) {
            renderTab(((Tab) tabs.getComponentAt(0)).getLabel(), current);
        }
    }

    private void renderTab(String label, User current) {
        contentArea.removeAll();
        switch (label) {
            case "Overview" -> renderOverview();
            case "Luggage Support" -> renderLuggageSupport(current);
            case "Security Officer" -> renderSecurityOfficer(current);
            case "Booking Support" -> renderBookingSupport();
            case "Audit Logs" -> renderAuditLogs();
            default -> { }
        }
    }

    private void renderOverview() {
        var m = adminService.getOverview();
        Div grid = new Div();
        grid.addClassName("rc-grid-responsive");
        grid.add(
                metricCard("Registered Passengers", String.valueOf(m.registeredPassengers())),
                metricCard("Total Bookings", String.valueOf(m.totalBookings())),
                metricCard("Cancelled Bookings", String.valueOf(m.cancelledBookings())),
                metricCard("Demo Revenue", "₹" + m.demoRevenue()),
                metricCard("Active Luggage Reports", String.valueOf(m.activeLuggageReports())),
                metricCard("Active Incident Reports", String.valueOf(m.activeIncidentReports())),
                metricCard("Resolved Cases", String.valueOf(m.resolvedReports()))
        );
        contentArea.add(grid);
    }

    private VerticalLayout metricCard(String label, String value) {
        Span l = new Span(label);
        l.addClassName("rc-muted");
        H2 v = new H2(value);
        v.getStyle().set("margin", "0.2rem 0 0 0").set("color", "#46D7FF");
        VerticalLayout card = new VerticalLayout(l, v);
        card.addClassName("rc-glass-card");
        card.setSpacing(false);
        return card;
    }

    private void renderLuggageSupport(User staff) {
        Grid<LuggageReportDto> grid = new Grid<>(LuggageReportDto.class, false);
        grid.addColumn(LuggageReportDto::complaintReference).setHeader("Ref").setAutoWidth(true);
        grid.addColumn(LuggageReportDto::passengerName).setHeader("Passenger").setAutoWidth(true);
        grid.addColumn(LuggageReportDto::trainNumber).setHeader("Train").setAutoWidth(true);
        grid.addColumn(LuggageReportDto::lastSeenStation).setHeader("Last Seen").setAutoWidth(true);
        grid.addColumn(r -> r.status().name()).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(r -> {
            Button btn = new Button("Update", e -> openUpdateDialog("LUGGAGE", r.id(), r.status(), staff, () -> renderTab("Luggage Support", staff)));
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            return btn;
        }).setHeader("Action");
        grid.setItems(luggageService.listAllForSupport());
        grid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(new H3("Missing Luggage Queue"), grid);
        card.addClassName("rc-glass-card");
        contentArea.add(card);
    }

    private void renderSecurityOfficer(User officer) {
        Grid<IncidentReportDto> grid = new Grid<>(IncidentReportDto.class, false);
        grid.addColumn(IncidentReportDto::incidentReference).setHeader("Ref").setAutoWidth(true);
        grid.addColumn(r -> r.category().name()).setHeader("Category").setAutoWidth(true);
        grid.addColumn(IncidentReportDto::incidentDate).setHeader("Date").setAutoWidth(true);
        grid.addColumn(r -> r.status().name()).setHeader("Status").setAutoWidth(true);
        grid.addColumn(IncidentReportDto::incidentDescription).setHeader("Description").setFlexGrow(1);
        grid.addComponentColumn(r -> {
            Button btn = new Button("Investigate", e -> openUpdateDialog("INCIDENT", r.id(), r.status(), officer, () -> renderTab("Security Officer", officer)));
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            return btn;
        }).setHeader("Action");
        grid.setItems(incidentService.listAllForSecurity(officer));
        grid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(new H3("Confidential Security Incidents"), grid);
        card.addClassName("rc-glass-card");
        contentArea.add(card);
    }

    private void renderBookingSupport() {
        Grid<AdminBookingRecordDto> grid = new Grid<>(AdminBookingRecordDto.class, false);
        grid.addColumn(AdminBookingRecordDto::bookingReference).setHeader("Booking Ref").setAutoWidth(true);
        grid.addColumn(AdminBookingRecordDto::pnrNumber).setHeader("Demo PNR").setAutoWidth(true);
        grid.addColumn(AdminBookingRecordDto::passengerEmail).setHeader("Passenger").setFlexGrow(1);
        grid.addColumn(AdminBookingRecordDto::trainNumber).setHeader("Train").setAutoWidth(true);
        grid.addColumn(b -> "₹" + b.totalFare()).setHeader("Fare").setAutoWidth(true);
        grid.addColumn(b -> b.status().name()).setHeader("Status").setAutoWidth(true);
        grid.setItems(adminService.getBookingSupportRecords());
        grid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(new H3("Booking Support Records"), grid);
        card.addClassName("rc-glass-card");
        contentArea.add(card);
    }

    private void renderAuditLogs() {
        Grid<AuditLog> grid = new Grid<>(AuditLog.class, false);
        grid.addColumn(AuditLog::getActorEmail).setHeader("Actor").setAutoWidth(true);
        grid.addColumn(AuditLog::getAction).setHeader("Action").setAutoWidth(true);
        grid.addColumn(AuditLog::getResourceType).setHeader("Resource").setAutoWidth(true);
        grid.addColumn(AuditLog::getResourceId).setHeader("Target ID").setAutoWidth(true);
        grid.addColumn(AuditLog::getDetails).setHeader("Details").setFlexGrow(1);
        grid.setItems(auditService.recentLogs());
        grid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(new H3("Sensitive Operations Audit Log"), grid);
        card.addClassName("rc-glass-card");
        contentArea.add(card);
    }

    private void openUpdateDialog(String type, Long reportId, ComplaintStatus currentStatus, User actor, Runnable onSaved) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Update " + type + " Status");

        ComboBox<ComplaintStatus> statusBox = new ComboBox<>("New Status");
        statusBox.setItems(ComplaintStatus.values());
        statusBox.setValue(currentStatus);

        TextField notesField = new TextField("Notes / Findings");
        notesField.setWidthFull();

        Button saveBtn = new Button("Save Update", e -> {
            if ("LUGGAGE".equals(type)) {
                luggageService.updateStatus(reportId, statusBox.getValue(), notesField.getValue(), actor);
            } else {
                incidentService.updateInvestigation(reportId, statusBox.getValue(), notesField.getValue(), actor);
            }
            dialog.close();
            Notification.show("Status updated & passenger notified.", 3000, Notification.Position.TOP_CENTER);
            onSaved.run();
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(statusBox, notesField));
        dialog.getFooter().add(new Button("Cancel", e -> dialog.close()), saveBtn);
        dialog.open();
    }
}
