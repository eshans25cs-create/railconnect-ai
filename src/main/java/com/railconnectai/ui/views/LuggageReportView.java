package com.railconnectai.ui.views;

import com.railconnectai.evidence.EvidenceStorageService;
import com.railconnectai.luggage.LuggageReportService;
import com.railconnectai.luggage.LuggageReportService.CreateLuggageReportRequest;
import com.railconnectai.luggage.LuggageReportService.LuggageReportDto;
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

@Route(value = "luggage-report", layout = MainLayout.class)
@PageTitle("Lost Luggage Reporting | RAILCONNECT AI")
@PermitAll
public class LuggageReportView extends VerticalLayout {

    private final LuggageReportService luggageService;
    private final EvidenceStorageService storageService;
    private final SecurityService securityService;

    private final Grid<LuggageReportDto> myReportsGrid = new Grid<>(LuggageReportDto.class, false);
    private byte[] pendingFileBytes;
    private String pendingFilename;
    private String pendingContentType;

    public LuggageReportView(LuggageReportService luggageService,
                             EvidenceStorageService storageService,
                             SecurityService securityService) {
        this.luggageService = luggageService;
        this.storageService = storageService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1140px").set("margin", "0 auto");

        add(buildFormCard(), buildMyReportsCard());
        refreshReports();
    }

    private VerticalLayout buildFormCard() {
        H2 title = new H2("Report Lost Luggage");
        title.getStyle().set("margin", "0");
        Paragraph sub = new Paragraph("Submit missing luggage details and attach photos or your ticket copy (max 10 MB).");
        sub.addClassName("rc-muted");

        User user = securityService.getAuthenticatedUser().orElse(null);

        TextField nameField = new TextField("Passenger Name");
        if (user != null) nameField.setValue(user.getFullName());
        TextField contactField = new TextField("Contact (Phone/Email)");
        if (user != null) contactField.setValue(user.getEmail());
        TextField trainNumberField = new TextField("Train Number");
        trainNumberField.setPlaceholder("12952");
        DatePicker datePicker = new DatePicker("Journey Date");
        datePicker.setValue(LocalDate.now());

        TextField coachField = new TextField("Coach");
        coachField.setPlaceholder("B1");
        TextField berthField = new TextField("Berth #");
        berthField.setPlaceholder("24");
        TextField stationField = new TextField("Last Seen Station");
        stationField.setPlaceholder("Kota Junction");
        TextField timeField = new TextField("Approximate Time");
        timeField.setPlaceholder("21:30");

        ComboBox<String> categoryBox = new ComboBox<>("Luggage Category");
        categoryBox.setItems("TROLLEY_BAG", "BACKPACK", "SUITCASE", "LAPTOP_BAG", "DUFFEL", "OTHER");
        categoryBox.setValue("TROLLEY_BAG");
        TextField colorField = new TextField("Luggage Colour");
        colorField.setPlaceholder("Dark Blue");
        TextField brandField = new TextField("Brand (Optional)");
        brandField.setPlaceholder("Samsonite");

        TextArea descArea = new TextArea("Detailed Description");
        descArea.setWidthFull();
        descArea.setPlaceholder("Describe identifying tags, contents, stickers, etc.");

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp", "application/pdf");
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

        Button submitBtn = new Button("Submit Lost Luggage Report", VaadinIcon.SUITCASE.create(), e -> {
            if (nameField.isEmpty() || contactField.isEmpty() || trainNumberField.isEmpty()
                    || stationField.isEmpty() || colorField.isEmpty() || descArea.isEmpty()) {
                Notification.show("Please fill all required fields.", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            User current = securityService.getAuthenticatedUser().orElseThrow();
            var created = luggageService.submit(new CreateLuggageReportRequest(
                    nameField.getValue(), contactField.getValue(), trainNumberField.getValue(), null,
                    datePicker.getValue(), coachField.getValue(), berthField.getValue(),
                    stationField.getValue(), timeField.getValue(), categoryBox.getValue(),
                    colorField.getValue(), brandField.getValue(), descArea.getValue()
            ), current);

            if (pendingFileBytes != null) {
                storageService.store("LUGGAGE", created.id(), pendingFilename, pendingContentType, pendingFileBytes, current);
                pendingFileBytes = null;
                upload.clearFileList();
            }
            refreshReports();
            Notification n = Notification.show("Luggage report submitted: " + created.complaintReference(),
                    4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout r1 = new HorizontalLayout(nameField, contactField, trainNumberField, datePicker);
        HorizontalLayout r2 = new HorizontalLayout(coachField, berthField, stationField, timeField);
        HorizontalLayout r3 = new HorizontalLayout(categoryBox, colorField, brandField);
        r1.getStyle().set("flex-wrap", "wrap");
        r2.getStyle().set("flex-wrap", "wrap");
        r3.getStyle().set("flex-wrap", "wrap");

        VerticalLayout card = new VerticalLayout(title, sub, r1, r2, r3, descArea,
                new Span("Upload Photo or Ticket Copy (Optional):"), upload, submitBtn);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private VerticalLayout buildMyReportsCard() {
        H3 heading = new H3("My Lost Luggage Reports");
        myReportsGrid.addColumn(LuggageReportDto::complaintReference).setHeader("Reference").setAutoWidth(true);
        myReportsGrid.addColumn(LuggageReportDto::trainNumber).setHeader("Train").setAutoWidth(true);
        myReportsGrid.addColumn(LuggageReportDto::lastSeenStation).setHeader("Last Seen").setAutoWidth(true);
        myReportsGrid.addColumn(LuggageReportDto::luggageCategory).setHeader("Category").setAutoWidth(true);
        myReportsGrid.addColumn(r -> r.status().name()).setHeader("Status").setAutoWidth(true);
        myReportsGrid.addColumn(LuggageReportDto::evidenceCount).setHeader("Files").setAutoWidth(true);
        myReportsGrid.addColumn(r -> r.staffNotes() != null ? r.staffNotes() : "-").setHeader("Staff Notes").setFlexGrow(1);
        myReportsGrid.setAllRowsVisible(true);

        VerticalLayout card = new VerticalLayout(heading, myReportsGrid);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private void refreshReports() {
        securityService.getAuthenticatedUser().ifPresent(u -> myReportsGrid.setItems(luggageService.listForUser(u)));
    }
}
