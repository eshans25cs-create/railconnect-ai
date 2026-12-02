package com.railconnectai.ui.views;

import com.railconnectai.recommendations.TrainRecommendationDtos.RecommendedTrainOption;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationRequest;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationResponse;
import com.railconnectai.recommendations.TrainRecommendationService;
import com.railconnectai.security.SecurityService;
import com.railconnectai.stations.Station;
import com.railconnectai.trains.TrainService;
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
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Route(value = "trains", layout = MainLayout.class)
@PageTitle("AI Train Search & Recommendations | RAILCONNECT AI")
@AnonymousAllowed
public class TrainSearchView extends VerticalLayout {

    private final TrainService trainService;
    private final TrainRecommendationService recommendationService;
    private final SecurityService securityService;

    private final Div categoryCards = new Div();
    private final Grid<RecommendedTrainOption> eligibleGrid = new Grid<>(RecommendedTrainOption.class, false);
    private final Grid<RecommendedTrainOption> alternativeGrid = new Grid<>(RecommendedTrainOption.class, false);
    private final VerticalLayout alternativeSection = new VerticalLayout();

    public TrainSearchView(TrainService trainService,
                           TrainRecommendationService recommendationService,
                           SecurityService securityService) {
        this.trainService = trainService;
        this.recommendationService = recommendationService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        add(buildHeader(), buildSearchForm(), categoryCards, buildResultsSection(), buildAlternativeSection());
    }

    private VerticalLayout buildHeader() {
        Span badge = new Span("DEMO DATA — SIMULATED INDIAN RAILWAYS SCHEDULES & AVAILABILITY");
        badge.addClassName("rc-demo-badge");

        H2 title = new H2("AI Smart Train Recommendation Engine");
        title.getStyle().set("margin", "0.25rem 0 0 0");

        Paragraph sub = new Paragraph("Specify your route, budget, and optional hard arrival deadline (e.g. before 08:00 AM).");
        sub.addClassName("rc-muted");
        sub.getStyle().set("margin", "0");

        VerticalLayout header = new VerticalLayout(badge, title, sub);
        header.addClassName("rc-glass-card");
        header.setWidthFull();
        return header;
    }

    private VerticalLayout buildSearchForm() {
        List<Station> stations = trainService.getAllStations();

        ComboBox<Station> fromBox = new ComboBox<>("From Station");
        fromBox.setItems(stations);
        fromBox.setItemLabelGenerator(Station::getDisplayLabel);
        stations.stream().filter(s -> "NDLS".equals(s.getCode())).findFirst().ifPresent(fromBox::setValue);

        ComboBox<Station> toBox = new ComboBox<>("To Station");
        toBox.setItems(stations);
        toBox.setItemLabelGenerator(Station::getDisplayLabel);
        stations.stream().filter(s -> "HYB".equals(s.getCode())).findFirst().ifPresent(toBox::setValue);

        DatePicker datePicker = new DatePicker("Journey Date");
        datePicker.setValue(LocalDate.now().plusDays(1));
        datePicker.setMin(LocalDate.now());

        IntegerField passengersField = new IntegerField("Passengers");
        passengersField.setValue(1);
        passengersField.setMin(1);
        passengersField.setMax(6);

        ComboBox<String> classBox = new ComboBox<>("Travel Class");
        classBox.setItems("ANY", "SL", "3A", "2A", "1A", "CC", "EC");
        classBox.setValue("ANY");

        NumberField budgetField = new NumberField("Max Budget (₹)");
        budgetField.setPlaceholder("Optional");

        TimePicker deadlinePicker = new TimePicker("Must Arrive Before");
        deadlinePicker.setClearButtonVisible(true);

        ComboBox<String> priorityBox = new ComboBox<>("AI Priority");
        priorityBox.setItems("BALANCED", "FASTEST", "CHEAPEST");
        priorityBox.setValue("BALANCED");

        Button searchBtn = new Button("Find AI Recommendations", VaadinIcon.SPARK_LINE.create(), e -> {
            if (fromBox.getValue() == null || toBox.getValue() == null) {
                Notification.show("Please select both origin and destination stations.", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            TrainRecommendationRequest req = new TrainRecommendationRequest(
                    fromBox.getValue().getCode(),
                    toBox.getValue().getCode(),
                    datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now().plusDays(1),
                    passengersField.getValue() != null ? passengersField.getValue() : 1,
                    "ANY".equals(classBox.getValue()) ? null : classBox.getValue(),
                    deadlinePicker.getValue(),
                    null,
                    budgetField.getValue() != null ? BigDecimal.valueOf(budgetField.getValue()) : null,
                    priorityBox.getValue()
            );
            Long userId = securityService.getAuthenticatedUser().map(User::getId).orElse(null);
            renderResults(recommendationService.recommend(req, userId));
        });
        searchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout row1 = new HorizontalLayout(fromBox, toBox, datePicker, passengersField);
        row1.setWidthFull();
        row1.getStyle().set("flex-wrap", "wrap");

        HorizontalLayout row2 = new HorizontalLayout(classBox, budgetField, deadlinePicker, priorityBox, searchBtn);
        row2.setWidthFull();
        row2.setAlignItems(FlexComponent.Alignment.BASELINE);
        row2.getStyle().set("flex-wrap", "wrap");

        VerticalLayout form = new VerticalLayout(row1, row2);
        form.addClassName("rc-glass-card");
        form.setWidthFull();

        categoryCards.addClassName("rc-grid-responsive");
        return form;
    }

    private VerticalLayout buildResultsSection() {
        configureGrid(eligibleGrid);
        H3 heading = new H3("Eligible Trains (Meeting All Criteria)");
        heading.getStyle().set("margin", "0");

        VerticalLayout section = new VerticalLayout(heading, eligibleGrid);
        section.addClassName("rc-glass-card");
        section.setWidthFull();
        return section;
    }

    private VerticalLayout buildAlternativeSection() {
        configureGrid(alternativeGrid);
        H3 heading = new H3("Alternatives (Arrive After Your Hard Deadline)");
        heading.getStyle().set("margin", "0").set("color", "#FFB547");

        alternativeSection.add(heading, alternativeGrid);
        alternativeSection.addClassName("rc-glass-card");
        alternativeSection.setWidthFull();
        alternativeSection.setVisible(false);
        return alternativeSection;
    }

    private void configureGrid(Grid<RecommendedTrainOption> grid) {
        grid.addColumn(RecommendedTrainOption::trainNumber).setHeader("Train #").setAutoWidth(true);
        grid.addColumn(RecommendedTrainOption::trainName).setHeader("Train Name").setFlexGrow(1);
        grid.addColumn(o -> o.departureTime() + " → " + o.arrivalTime()).setHeader("Timing").setAutoWidth(true);
        grid.addColumn(RecommendedTrainOption::formattedDuration).setHeader("Duration").setAutoWidth(true);
        grid.addColumn(RecommendedTrainOption::evaluatedClass).setHeader("Class").setAutoWidth(true);
        grid.addColumn(o -> "₹" + o.fare()).setHeader("Fare").setAutoWidth(true);
        grid.addColumn(o -> o.availableSeats() + " (Demo)").setHeader("Available").setAutoWidth(true);
        grid.addComponentColumn(o -> {
            Button selectBtn = new Button("Select Berth", ev ->
                    com.vaadin.flow.component.UI.getCurrent().navigate(AvailabilityAndBerthView.class, o.trainId()));
            selectBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            return selectBtn;
        }).setHeader("Action").setAutoWidth(true);
        grid.setAllRowsVisible(true);
    }

    private void renderResults(TrainRecommendationResponse res) {
        categoryCards.removeAll();
        addCategoryCard("Best Overall", res.bestOverall(), "#238BFF");
        addCategoryCard("Fastest Train", res.fastest(), "#46D7FF");
        addCategoryCard("Cheapest Train", res.cheapest(), "#16C784");
        addCategoryCard("Earliest Arrival", res.earliestArrival(), "#FFB547");
        addCategoryCard("Most Suitable", res.mostSuitable(), "#46D7FF");

        eligibleGrid.setItems(res.allEligible());
        if (!res.alternativesAfterDeadline().isEmpty()) {
            alternativeGrid.setItems(res.alternativesAfterDeadline());
            alternativeSection.setVisible(true);
        } else {
            alternativeSection.setVisible(false);
        }
    }

    private void addCategoryCard(String label, RecommendedTrainOption opt, String accentHex) {
        if (opt == null) {
            return;
        }
        Span tag = new Span(label.toUpperCase());
        tag.getStyle().set("color", accentHex).set("font-size", "0.75rem").set("font-weight", "700");

        H4 trainTitle = new H4(opt.trainNumber() + " · " + opt.trainName());
        trainTitle.getStyle().set("margin", "0.2rem 0");

        Paragraph metrics = new Paragraph("Arrives " + opt.arrivalTime() + " · " + opt.formattedDuration()
                + " · " + opt.evaluatedClass() + " · ₹" + opt.fare());
        metrics.getStyle().set("margin", "0").set("font-size", "0.88rem");

        Paragraph why = new Paragraph(opt.explanation());
        why.addClassName("rc-muted");
        why.getStyle().set("margin", "0.35rem 0 0 0").set("font-size", "0.82rem");

        VerticalLayout card = new VerticalLayout(tag, trainTitle, metrics, why);
        card.addClassName("rc-glass-card");
        card.setSpacing(false);
        categoryCards.add(card);
    }
}
