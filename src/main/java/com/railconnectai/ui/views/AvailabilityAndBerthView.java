package com.railconnectai.ui.views;

import com.railconnectai.availability.AvailabilityService;
import com.railconnectai.availability.AvailabilityService.CoachSeatsDto;
import com.railconnectai.availability.AvailabilityService.SeatAvailabilityDto;
import com.railconnectai.availability.AvailabilityService.TrainAvailabilityResponse;
import com.railconnectai.recommendations.BerthRecommendationService;
import com.railconnectai.recommendations.BerthRecommendationService.BerthRecommendationRequest;
import com.railconnectai.recommendations.BerthRecommendationService.BerthRecommendationResponse;
import com.railconnectai.recommendations.BerthRecommendationService.RecommendedBerthOption;
import com.railconnectai.seats.SeatStatus;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainService;
import com.railconnectai.ui.layout.MainLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Route(value = "availability", layout = MainLayout.class)
@PageTitle("Live Availability & AI Berth Selection | RAILCONNECT AI")
@AnonymousAllowed
public class AvailabilityAndBerthView extends VerticalLayout implements HasUrlParameter<Long> {

    private final TrainService trainService;
    private final AvailabilityService availabilityService;
    private final BerthRecommendationService berthRecommendationService;

    private final ComboBox<Train> trainBox = new ComboBox<>("Select Train");
    private final DatePicker datePicker = new DatePicker("Journey Date");
    private final ComboBox<String> classBox = new ComboBox<>("Travel Class");

    private final VerticalLayout availabilitySummary = new VerticalLayout();
    private final Div aiBerthCards = new Div();
    private final ComboBox<String> coachSelector = new ComboBox<>("Inspect Coach");
    private final Div seatGridContainer = new Div();
    private final VerticalLayout selectionPanel = new VerticalLayout();

    private TrainAvailabilityResponse currentAvailability;
    private SeatAvailabilityDto selectedSeat;

    public AvailabilityAndBerthView(TrainService trainService,
                                    AvailabilityService availabilityService,
                                    BerthRecommendationService berthRecommendationService) {
        this.trainService = trainService;
        this.availabilityService = availabilityService;
        this.berthRecommendationService = berthRecommendationService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        add(
                buildHeader(),
                buildSelectorBar(),
                availabilitySummary,
                buildAiBerthPanel(),
                aiBerthCards,
                buildSeatMapSection(),
                selectionPanel
        );
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Long trainId) {
        List<Train> trains = trainService.getAllActiveTrains();
        trainBox.setItems(trains);
        trainBox.setItemLabelGenerator(t -> t.getTrainNumber() + " - " + t.getTrainName());

        if (trainId != null) {
            trains.stream().filter(t -> t.getId().equals(trainId)).findFirst().ifPresent(trainBox::setValue);
        } else if (!trains.isEmpty()) {
            trainBox.setValue(trains.get(0));
        }
        updateSupportedClasses();
        refreshAvailability();
    }

    private VerticalLayout buildHeader() {
        Span badge = new Span("DEMO DATA — SIMULATED SEAT AVAILABILITY & AI BERTH SELECTION");
        badge.addClassName("rc-demo-badge");

        H2 title = new H2("Live Seat Availability & AI Berth Recommendation");
        title.getStyle().set("margin", "0.25rem 0 0 0");

        Paragraph disclaimer = new Paragraph(BerthRecommendationService.BERTH_DISCLAIMER);
        disclaimer.addClassName("rc-muted");
        disclaimer.getStyle().set("margin", "0");

        VerticalLayout header = new VerticalLayout(badge, title, disclaimer);
        header.addClassName("rc-glass-card");
        header.setWidthFull();
        return header;
    }

    private VerticalLayout buildSelectorBar() {
        datePicker.setValue(LocalDate.now().plusDays(1));
        datePicker.setMin(LocalDate.now());

        trainBox.addValueChangeListener(e -> updateSupportedClasses());

        Button fetchBtn = new Button("Check Availability", VaadinIcon.REFRESH.create(), e -> refreshAvailability());
        fetchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout row = new HorizontalLayout(trainBox, datePicker, classBox, fetchBtn);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.BASELINE);
        row.getStyle().set("flex-wrap", "wrap");

        VerticalLayout card = new VerticalLayout(row);
        card.addClassName("rc-glass-card");
        card.setWidthFull();

        availabilitySummary.addClassName("rc-glass-card");
        availabilitySummary.setWidthFull();
        aiBerthCards.addClassName("rc-grid-responsive");
        selectionPanel.addClassName("rc-glass-card");
        selectionPanel.setWidthFull();
        selectionPanel.setVisible(false);

        return card;
    }

    private void updateSupportedClasses() {
        Train t = trainBox.getValue();
        if (t == null) {
            classBox.setItems(List.of());
            return;
        }
        List<String> supported = Arrays.stream(t.getSupportedClasses().split(","))
                .map(String::trim)
                .toList();
        classBox.setItems(supported);
        if (!supported.isEmpty()) {
            classBox.setValue(supported.contains("3A") ? "3A" : supported.get(0));
        }
    }

    private void refreshAvailability() {
        if (trainBox.getValue() == null || classBox.getValue() == null) {
            return;
        }
        LocalDate date = datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now().plusDays(1);
        currentAvailability = availabilityService.getAvailability(trainBox.getValue().getId(), date, classBox.getValue());
        selectedSeat = null;
        selectionPanel.setVisible(false);

        availabilitySummary.removeAll();
        H3 heading = new H3(currentAvailability.trainNumber() + " · " + currentAvailability.trainName()
                + " (" + currentAvailability.travelClass() + ")");
        heading.getStyle().set("margin", "0");

        Paragraph details = new Paragraph(
                "Status: " + currentAvailability.statusLabel()
                        + " | Coaches: " + String.join(", ", currentAvailability.coachNumbers())
                        + " | Fare: ₹" + currentAvailability.fare()
                        + " | RAC: " + currentAvailability.racCount()
                        + " | WL: " + currentAvailability.waitingListCount()
                        + " | Timestamp: " + currentAvailability.fetchedAt()
        );
        details.addClassName("rc-muted");
        details.getStyle().set("margin", "0.25rem 0 0 0");
        availabilitySummary.add(heading, details);

        coachSelector.setItems(currentAvailability.coachNumbers());
        if (!currentAvailability.coachNumbers().isEmpty()) {
            coachSelector.setValue(currentAvailability.coachNumbers().get(0));
        }
        renderCoachSeats();
    }

    private VerticalLayout buildAiBerthPanel() {
        ComboBox<String> prefBox = new ComboBox<>("Preferred Berth");
        prefBox.setItems("ANY", "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER", "WINDOW");
        prefBox.setValue("LOWER");

        Checkbox windowCheck = new Checkbox("Window Side");
        Checkbox groupCheck = new Checkbox("Group / Family Seating");
        Checkbox accessCheck = new Checkbox("Accessibility Requirement");

        Button suggestBtn = new Button("Get AI Berth Recommendations", VaadinIcon.SPARK_LINE.create(), e -> {
            if (trainBox.getValue() == null || classBox.getValue() == null) {
                return;
            }
            LocalDate date = datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now().plusDays(1);
            var req = new BerthRecommendationRequest(
                    trainBox.getValue().getId(),
                    classBox.getValue(),
                    date,
                    1,
                    prefBox.getValue(),
                    windowCheck.getValue(),
                    groupCheck.getValue(),
                    accessCheck.getValue()
            );
            renderBerthRecommendations(berthRecommendationService.recommendBerths(req));
        });
        suggestBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout row = new HorizontalLayout(prefBox, windowCheck, groupCheck, accessCheck, suggestBtn);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.BASELINE);
        row.getStyle().set("flex-wrap", "wrap");

        VerticalLayout panel = new VerticalLayout(new H3("AI Berth Preference Engine"), row);
        panel.addClassName("rc-glass-card");
        panel.setWidthFull();
        return panel;
    }

    private void renderBerthRecommendations(BerthRecommendationResponse res) {
        aiBerthCards.removeAll();
        addBerthRecCard("Best Match", res.bestMatch(), "#16C784");
        addBerthRecCard("Alternative Berth", res.alternativeBerth(), "#46D7FF");
        if (!res.otherAvailableOptions().isEmpty()) {
            addBerthRecCard("Other Option", res.otherAvailableOptions().get(0), "#238BFF");
        }
    }

    private void addBerthRecCard(String label, RecommendedBerthOption opt, String color) {
        if (opt == null) {
            return;
        }
        Span tag = new Span(label.toUpperCase());
        tag.getStyle().set("color", color).set("font-size", "0.75rem").set("font-weight", "700");

        H4 title = new H4(opt.coachNumber() + " · Berth #" + opt.berthNumber() + " (" + opt.berthType() + ")");
        title.getStyle().set("margin", "0.2rem 0");

        Paragraph reason = new Paragraph(opt.explanation());
        reason.addClassName("rc-muted");
        reason.getStyle().set("margin", "0 0 0.5rem 0").set("font-size", "0.84rem");

        Button pickBtn = new Button("Select This Berth", e -> {
            coachSelector.setValue(opt.coachNumber());
            selectSeatByCoachAndNumber(opt.coachNumber(), opt.berthNumber());
        });
        pickBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);

        VerticalLayout card = new VerticalLayout(tag, title, reason, pickBtn);
        card.addClassName("rc-glass-card");
        card.setSpacing(false);
        aiBerthCards.add(card);
    }

    private VerticalLayout buildSeatMapSection() {
        H3 heading = new H3("Interactive Coach Berth Map");
        heading.getStyle().set("margin", "0");

        HorizontalLayout legend = new HorizontalLayout(
                createLegendBadge("Available (Demo)", "rc-seat-available"),
                createLegendBadge("Occupied", "rc-seat-occupied"),
                createLegendBadge("Selected", "rc-seat-selected"),
                createLegendBadge("Blocked", "rc-seat-blocked")
        );
        legend.getStyle().set("flex-wrap", "wrap");

        coachSelector.addValueChangeListener(e -> renderCoachSeats());
        seatGridContainer.addClassName("rc-seat-grid");

        VerticalLayout section = new VerticalLayout(heading, legend, coachSelector, seatGridContainer);
        section.addClassName("rc-glass-card");
        section.setWidthFull();
        return section;
    }

    private Span createLegendBadge(String text, String cssClass) {
        Span badge = new Span(text);
        badge.addClassNames("rc-seat-btn", cssClass);
        return badge;
    }

    private void renderCoachSeats() {
        seatGridContainer.removeAll();
        if (currentAvailability == null || coachSelector.getValue() == null) {
            return;
        }
        CoachSeatsDto coach = currentAvailability.coaches().stream()
                .filter(c -> c.coachNumber().equals(coachSelector.getValue()))
                .findFirst()
                .orElse(null);
        if (coach == null) {
            return;
        }

        for (SeatAvailabilityDto seat : coach.seats()) {
            boolean isSelected = selectedSeat != null
                    && selectedSeat.coachNumber().equals(seat.coachNumber())
                    && selectedSeat.berthNumber() == seat.berthNumber();

            Button btn = new Button("#" + seat.berthNumber() + " " + shortBerth(seat.berthType()));
            btn.addClassName("rc-seat-btn");

            if (isSelected) {
                btn.addClassName("rc-seat-selected");
            } else {
                btn.addClassName(switch (seat.status()) {
                    case AVAILABLE_DEMO -> "rc-seat-available";
                    case OCCUPIED -> "rc-seat-occupied";
                    case SELECTED -> "rc-seat-selected";
                    case BLOCKED -> "rc-seat-blocked";
                });
            }

            btn.setEnabled(seat.status() == SeatStatus.AVAILABLE_DEMO);
            btn.addClickListener(e -> {
                selectedSeat = seat;
                renderCoachSeats();
                showSelectionSummary();
            });
            seatGridContainer.add(btn);
        }
    }

    private void selectSeatByCoachAndNumber(String coachNumber, int berthNumber) {
        if (currentAvailability == null) {
            return;
        }
        currentAvailability.coaches().stream()
                .filter(c -> c.coachNumber().equals(coachNumber))
                .flatMap(c -> c.seats().stream())
                .filter(s -> s.berthNumber() == berthNumber && s.status() == SeatStatus.AVAILABLE_DEMO)
                .findFirst()
                .ifPresent(seat -> {
                    selectedSeat = seat;
                    renderCoachSeats();
                    showSelectionSummary();
                });
    }

    private void showSelectionSummary() {
        if (selectedSeat == null || currentAvailability == null) {
            return;
        }
        selectionPanel.removeAll();
        selectionPanel.setVisible(true);

        H3 title = new H3("Selected Berth Summary");
        title.getStyle().set("margin", "0");

        Paragraph info = new Paragraph(
                "Coach: " + selectedSeat.coachNumber()
                        + " | Berth #" + selectedSeat.berthNumber()
                        + " (" + selectedSeat.berthType() + ")"
                        + (selectedSeat.windowSide() ? " · Window Side" : " · Aisle/Inner")
                        + " | Fare: ₹" + currentAvailability.fare()
                        + " | Status: Selected (Pending Passenger Booking Approval)"
        );

        Button exploreCoachBtn = new Button("Explore Coach Walkthrough", VaadinIcon.CUBE.create(), e ->
                com.vaadin.flow.component.UI.getCurrent().navigate(CoachExperienceView.class, selectedSeat.coachId()));
        exploreCoachBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        Button proceedBtn = new Button("Proceed to Passenger-Approved Booking", e ->
                com.vaadin.flow.component.UI.getCurrent().navigate(BookingCheckoutView.class));
        proceedBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        selectionPanel.add(title, info, new HorizontalLayout(exploreCoachBtn, proceedBtn));
    }

    private String shortBerth(String berthType) {
        return switch (berthType) {
            case "LOWER" -> "LB";
            case "MIDDLE" -> "MB";
            case "UPPER" -> "UB";
            case "SIDE_LOWER" -> "SL";
            case "SIDE_UPPER" -> "SU";
            case "WINDOW" -> "W";
            case "AISLE" -> "A";
            default -> berthType;
        };
    }
}
