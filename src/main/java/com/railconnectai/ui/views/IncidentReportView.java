package com.railconnectai.ui.views;

import com.railconnectai.evidence.EvidenceStorageService;
import com.railconnectai.incidents.IncidentCategory;
import com.railconnectai.incidents.IncidentReportService;
import com.railconnectai.incidents.IncidentReportService.CreateIncidentRequest;
import com.railconnectai.incidents.IncidentReportService.IncidentReportDto;
import com.railconnectai.security.SecurityService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.io.IOException;
import java.time.LocalDate;

@Route(value = "incident-report", layout = MainLayout.class)
@PageTitle("Safety & Incident Reporting | RAILCONNECT AI")
@PermitAll
public class IncidentReportView extends VerticalLayout {

    private final IncidentReportService incidentService;
    private final EvidenceStorageService storageService;
    private final SecurityService securityService;

    private final Grid<IncidentReportDto> myIncidentsGrid = new Grid<>(IncidentReportDto.class, false);
    private byte[] pendingFileBytes;
    private String pendingFilename;
    private String pendingContentType;

    public IncidentReportView(IncidentReportService incidentService,
                              EvidenceStorageService storageService,
                              SecurityService securityService) {
        this.incidentService = incidentService;
        this.storageService = storageService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1140px").set("margin", "0 auto");

        add(buildSosCard(), buildFormCard(), buildMyIncidentsCard());
        refreshIncidents();
    }

    private VerticalLayout buildSosCard() {
        H3 sosTitle = new H3("SOS & Official Indian Railways Emergency Helplines");
        sosTitle.getStyle().set("margin", "0").set("color", "#FF4D5A");

        Paragraph numbers = new Paragraph(
                "Railway Helpline: 139 | RPF Security Helpline: 182 | National Emergency: 112"
        );
        numbers.getStyle().set("font-weight", "700").set("margin", "0.25rem 0");

        Paragraph notice = new Paragraph(
                "IMPORTANT: Submitting a report on RAILCONNECT AI creates a confidential security record for authorized personnel, "
                        + "but does NOT automatically dispatch railway police unless an authorized integration is active. Call 139/182/112 in immediate danger."
        );
        notice.addClassName("rc-muted");
        notice.getStyle().set("margin", "0").set("font-size", "0.86rem");

        VerticalLayout card = new VerticalLayout(sosTitle, numbers, notice);
        card.addClassName("rc-glass-card");
        card.getStyle().set("border-color", "rgba(255, 77, 90, 0.5)");
        card.setWidthFull();
        return card;
    }

    private VerticalLayout buildFormCard() {
        H2 title = new H2("Confidential Theft, Robbery & Misbehaviour Report");
        title.getStyle().set("margin", "0");

        User user = securityService.getAuthenticatedUser().orElse(null);

        TextField nameField = new TextField("Passenger Name");
        if (user != null) nameField.setValue(user.getFullName());
        TextField contactField = new TextField("Contact Info");
        if (user != null) contactField.setValue(user.getEmail());

        ComboBox<IncidentCategory> categoryBox = new ComboBox<>("Incident Category");
        categoryBox.setItems(IncidentCategory.values());
        categoryBox.setValue(IncidentCategory.THEFT);

        DatePicker datePicker = new DatePicker("Incident Date");
        datePicker.setValue(LocalDate.now());
        TextField timeField = new TextField("Incident Time");
        timeField.setPlaceholder("22:15");
        TextField trainField = new TextField("Train Number");
        TextField coachField = new TextField("Coach");
        TextField berthField = new TextField("Berth");
        TextField stationField = new TextField("Station / Section");

        TextArea descArea = new TextArea("Incident Description");
        descArea.setWidthFull();
        TextField witnessField = new TextField("Witness Info (Optional)");
        witnessField.setWidthFull();

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp", "application/pdf", "video/mp4");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(10 * 1024 * 1024);
        upload.addSucceededListener(ev -> {
            try {
                pendingFileBytes = buffer.getInputStream().readAllBytes();
                pendingFilename = ev.getFileName();
                pendingContentType = ev.getMIMEType();
            } catch (IOException ignored) {
            }
        });

        Button submitBtn = new Button("Submit Confidential Report", VaadinIcon.SHIELD.create(), e -> {
            if (nameField.isEmpty() || contactField.isEmpty() || descArea.isEmpty()) {
                Notification.show("Please fill in required passenger and incident details.", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            User current = securityService.getAuthenticatedUser().orElseThrow();
            var created = incidentService.submit(new CreateIncidentRequest(
                    nameField.getValue(), contactField.getValue(), categoryBox.getValue(),
                    datePicker.getValue(), timeField.getValue(), trainField.getValue(), null,
                    coachField.getValue(), berthField.getValue(), stationField.getValue(), null,
                    descArea.getValue(), witnessField.getValue()
            ), current);

            if (pendingFileBytes != null) {
                storageService.store("INCIDENT", created.id(), pendingFilename, pendingContentType, pendingFileBytes, current);
                pendingFileBytes = null;
                upload.clearFileList();
            }
            refreshIncidents();
            Notification n = Notification.show("Confidential incident report logged: " + created.incidentReference(),
                    4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        HorizontalLayout r1 = new HorizontalLayout(nameField, contactField, categoryBox, datePicker);
        HorizontalLayout r2 = new HorizontalLayout(timeField, trainField, coachField, berthField, stationField);
        r1.getStyle().set("flex-wrap", "wrap");
        r2.getStyle().set("flex-wrap", "wrap");

        VerticalLayout card = new VerticalLayout(title, r1, r2, descArea, witnessField,
                new Span("Attach Supporting Evidence (Photo/Video/Ticket, max 10 MB):"), upload, submitBtn);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private VerticalLayout buildMyIncidentsCard() {
        H3 heading = new H3("My Submitted Incident Reports (Private)");
        myIncidentsGrid.addColumn(IncidentReportDto::incidentReference).setHeader("Reference").setAutoWidth(true);
        myIncidentsGrid.addColumn(r -> r.category().name()).setHeader("Category").setAutoWidth(true);
        myIncidentsGrid.addColumn(IncidentReportDto::incidentDate).setHeader("Date").setAutoWidth(true);
        myIncidentsGrid.addColumn(r -> r.status().name()).setHeader("Status").setAutoWidth(true);
        myIncidentsGrid.addColumn(IncidentReportDto::evidenceCount).setHeader("Evidence").setAutoWidth(true);
        myIncidentsGrid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(heading, myIncidentsGrid);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private void refreshIncidents() {
        securityService.getAuthenticatedUser().ifPresent(u -> myIncidentsGrid.setItems(incidentService.listForUser(u)));
    }
}
