package com.railconnectai.ui.views;

import com.railconnectai.bookings.BookingService;
import com.railconnectai.bookings.BookingService.*;
import com.railconnectai.payments.PaymentService;
import com.railconnectai.payments.PaymentService.PaymentInitiationResponse;
import com.railconnectai.security.SecurityService;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Route(value = "book", layout = MainLayout.class)
@PageTitle("Passenger-Approved Booking & UPI Sandbox | RAILCONNECT AI")
@PermitAll
public class BookingCheckoutView extends VerticalLayout {

    private final TrainService trainService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final SecurityService securityService;

    private final ComboBox<Train> trainBox = new ComboBox<>("Train");
    private final DatePicker datePicker = new DatePicker("Journey Date");
    private final ComboBox<String> classBox = new ComboBox<>("Class");
    private final TextField passengerName = new TextField("Traveller Full Name");
    private final IntegerField passengerAge = new IntegerField("Age");
    private final ComboBox<String> genderBox = new ComboBox<>("Gender");
    private final ComboBox<String> berthPrefBox = new ComboBox<>("Berth Preference");

    private final VerticalLayout summaryCard = new VerticalLayout();
    private final VerticalLayout upiSandboxCard = new VerticalLayout();
    private final VerticalLayout confirmationCard = new VerticalLayout();

    private String idempotencyKey = UUID.randomUUID().toString();
    private BookingSummaryDto approvedBooking;
    private PaymentInitiationResponse activePayment;

    public BookingCheckoutView(TrainService trainService,
                               BookingService bookingService,
                               PaymentService paymentService,
                               SecurityService securityService) {
        this.trainService = trainService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1040px").set("margin", "0 auto");

        add(buildHeader(), buildBookingForm(), summaryCard, upiSandboxCard, confirmationCard);
    }

    private VerticalLayout buildHeader() {
        Span badge = new Span("DEMO MODE · SANDBOX UPI & SIMULATED RESERVATION");
        badge.addClassName("rc-demo-badge");

        H2 title = new H2("AI-Assisted Passenger-Approved Booking");
        title.getStyle().set("margin", "0.25rem 0 0 0");

        Paragraph sub = new Paragraph("Review fare breakdown, explicitly approve your reservation, and verify via UPI Sandbox.");
        sub.addClassName("rc-muted");
        sub.getStyle().set("margin", "0");

        VerticalLayout card = new VerticalLayout(badge, title, sub);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private VerticalLayout buildBookingForm() {
        List<Train> trains = trainService.getAllActiveTrains();
        trainBox.setItems(trains);
        trainBox.setItemLabelGenerator(t -> t.getTrainNumber() + " - " + t.getTrainName());
        if (!trains.isEmpty()) {
            trainBox.setValue(trains.get(0));
        }
        trainBox.addValueChangeListener(e -> updateClasses());

        datePicker.setValue(LocalDate.now().plusDays(1));
        datePicker.setMin(LocalDate.now());
        updateClasses();

        securityService.getAuthenticatedUser().ifPresent(u -> passengerName.setValue(u.getFullName()));
        passengerAge.setValue(28);
        passengerAge.setMin(1);
        passengerAge.setMax(120);
        genderBox.setItems("MALE", "FEMALE", "OTHER");
        genderBox.setValue("MALE");
        berthPrefBox.setItems("LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER");
        berthPrefBox.setValue("LOWER");

        Button previewBtn = new Button("Calculate Fare & Preview Summary", VaadinIcon.CALC.create(), e -> showPreview());
        previewBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout row1 = new HorizontalLayout(trainBox, datePicker, classBox);
        row1.setWidthFull();
        row1.getStyle().set("flex-wrap", "wrap");

        HorizontalLayout row2 = new HorizontalLayout(passengerName, passengerAge, genderBox, berthPrefBox);
        row2.setWidthFull();
        row2.getStyle().set("flex-wrap", "wrap");

        VerticalLayout form = new VerticalLayout(new H3("1. Journey & Traveller Details"), row1, row2, previewBtn);
        form.addClassName("rc-glass-card");
        form.setWidthFull();

        summaryCard.addClassName("rc-glass-card");
        summaryCard.setWidthFull();
        summaryCard.setVisible(false);

        upiSandboxCard.addClassName("rc-glass-card");
        upiSandboxCard.setWidthFull();
        upiSandboxCard.setVisible(false);

        confirmationCard.addClassName("rc-glass-card");
        confirmationCard.setWidthFull();
        confirmationCard.setVisible(false);

        return form;
    }

    private void updateClasses() {
        Train t = trainBox.getValue();
        if (t == null) {
            return;
        }
        List<String> classes = Arrays.stream(t.getSupportedClasses().split(",")).map(String::trim).toList();
        classBox.setItems(classes);
        if (!classes.isEmpty()) {
            classBox.setValue(classes.get(0));
        }
    }

    private void showPreview() {
        if (trainBox.getValue() == null || classBox.getValue() == null || passengerName.isEmpty()) {
            Notification.show("Please fill in train, class, and traveller name.", 3000, Notification.Position.TOP_CENTER);
            return;
        }
        idempotencyKey = UUID.randomUUID().toString();
        BookingPreviewResponse preview = bookingService.previewBooking(new BookingPreviewRequest(
                trainBox.getValue().getId(),
                datePicker.getValue(),
                classBox.getValue(),
                1
        ));

        summaryCard.removeAll();
        summaryCard.setVisible(true);
        upiSandboxCard.setVisible(false);
        confirmationCard.setVisible(false);

        H3 heading = new H3("2. Booking Summary & Passenger Approval");
        Paragraph breakdown = new Paragraph(
                preview.trainNumber() + " " + preview.trainName() + " (" + preview.sourceCode() + " → " + preview.destinationCode() + ")"
                        + " | Date: " + preview.journeyDate()
                        + " | Class: " + preview.travelClass()
                        + " | Base Fare: ₹" + preview.baseFareTotal()
                        + " + GST (5%): ₹" + preview.gstAmount()
                        + " + Convenience Fee: ₹" + preview.convenienceFee()
                        + " = Total Payable: ₹" + preview.totalFare()
        );

        Button approveBtn = new Button("Approve Reservation & Open UPI Sandbox", VaadinIcon.CHECK.create(), e -> approveAndInitiateUpi());
        approveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);

        summaryCard.add(heading, breakdown, approveBtn);
    }

    private void approveAndInitiateUpi() {
        User user = securityService.getAuthenticatedUser().orElseThrow();
        ApproveBookingRequest req = new ApproveBookingRequest(
                trainBox.getValue().getId(),
                datePicker.getValue(),
                classBox.getValue(),
                idempotencyKey,
                List.of(new PassengerInput(
                        passengerName.getValue(),
                        passengerAge.getValue() != null ? passengerAge.getValue() : 28,
                        genderBox.getValue(),
                        berthPrefBox.getValue(),
                        null,
                        null
                ))
        );
        approvedBooking = bookingService.approveBooking(req, user);
        activePayment = paymentService.initiateUpiPayment(approvedBooking.bookingId(), user.getId(), false);

        upiSandboxCard.removeAll();
        upiSandboxCard.setVisible(true);

        H3 heading = new H3("3. UPI Payment Gateway Sandbox");
        Paragraph payInfo = new Paragraph(
                "Payment Ref: " + activePayment.paymentReference()
                        + " | Amount: ₹" + activePayment.amount()
                        + " | Status: " + activePayment.status()
        );
        Paragraph uriText = new Paragraph("UPI Intent URI: " + activePayment.upiIntentUri());
        uriText.addClassName("rc-muted");
        uriText.getStyle().set("font-size", "0.82rem").set("word-break", "break-all");

        Button successBtn = new Button("Simulate UPI Payment Success", VaadinIcon.CHECK_CIRCLE.create(), e -> verifyPayment(true));
        successBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);

        Button failBtn = new Button("Simulate Payment Failure", VaadinIcon.CLOSE_CIRCLE.create(), e -> verifyPayment(false));
        failBtn.addThemeVariants(ButtonVariant.LUMO_ERROR);

        HorizontalLayout actions = new HorizontalLayout(successBtn, failBtn);
        actions.setSpacing(true);
        upiSandboxCard.add(heading, payInfo, uriText, actions);
    }

    private void verifyPayment(boolean success) {
        var result = paymentService.verifySandboxPayment(activePayment.paymentReference(), success);
        if (success) {
            User user = securityService.getAuthenticatedUser().orElseThrow();
            var confirmed = bookingService.getBookingForUser(approvedBooking.bookingId(), user.getId(), false);
            confirmationCard.removeAll();
            confirmationCard.setVisible(true);
            upiSandboxCard.setVisible(false);

            Span pill = new Span("CONFIRMED IN DEMO MODE (NOT A REAL IRCTC PNR)");
            pill.addClassName("rc-pill-success");

            H3 heading = new H3("Booking Confirmed — " + confirmed.pnrNumber());
            Paragraph details = new Paragraph(
                    "Booking Ref: " + confirmed.bookingReference()
                            + " | Train: " + confirmed.trainNumber() + " " + confirmed.trainName()
                            + " | Payment: " + result.status() + " (" + result.gatewayTransactionId() + ")"
                            + " | Status: " + confirmed.status()
            );

            Button myBookingsBtn = new Button("View My Bookings & Download Ticket", e -> UI.getCurrent().navigate(MyBookingsView.class));
            myBookingsBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            confirmationCard.add(pill, heading, details, myBookingsBtn);
        } else {
            Notification n = Notification.show("UPI Sandbox payment failed. Booking marked PAYMENT_FAILED.",
                    4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
