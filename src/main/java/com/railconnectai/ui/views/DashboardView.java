package com.railconnectai.ui.views;

import com.railconnectai.security.SecurityService;
import com.railconnectai.stations.Station;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.List;

@Route(value = "dashboard", layout = MainLayout.class)
@PageTitle("Passenger Dashboard | RAILCONNECT AI")
@PermitAll
public class DashboardView extends VerticalLayout {

    private final SecurityService securityService;
    private final TrainService trainService;
    private final Grid<Train> trainGrid = new Grid<>(Train.class, false);

    public DashboardView(SecurityService securityService, TrainService trainService) {
        this.securityService = securityService;
        this.trainService = trainService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        add(
                buildWelcomeBanner(),
                buildQuickActions(),
                buildSearchAndScheduleSection(),
                buildStatusSummaryRow()
        );
    }

    private VerticalLayout buildWelcomeBanner() {
        String name = securityService.getAuthenticatedUser()
                .map(User::getFullName)
                .orElse("Passenger");

        H2 welcome = new H2("Welcome back, " + name);
        welcome.getStyle().set("margin", "0");

        Paragraph sub = new Paragraph("DEMO MODE active — Simulated Indian Railways data & sandbox services ready.");
        sub.addClassName("rc-muted");
        sub.getStyle().set("margin", "0.25rem 0 0 0");

        VerticalLayout banner = new VerticalLayout(welcome, sub);
        banner.addClassName("rc-glass-card");
        banner.setWidthFull();
        return banner;
    }

    private Div buildQuickActions() {
        Div grid = new Div();
        grid.addClassName("rc-grid-responsive");

        grid.add(
                createNavActionCard(VaadinIcon.TRAIN, "Book a Train", "AI recommendations & train search", TrainSearchView.class),
                createNavActionCard(VaadinIcon.MAP_MARKER, "Track a Train", "Live simulated journey progress", TrainTrackingView.class),
                createNavActionCard(VaadinIcon.TICKET, "My Bookings", "View PNRs & download demo tickets", MyBookingsView.class),
                createNavActionCard(VaadinIcon.SUITCASE, "Report Lost Luggage", "Upload photos & track recovery", LuggageReportView.class),
                createNavActionCard(VaadinIcon.SHIELD, "Report an Incident", "Confidential safety & SOS reporting", IncidentReportView.class),
                createNavActionCard(VaadinIcon.COMMENT_O, "Ask AI Assistant", "Smart journey & policy Q&A", AiAssistantView.class)
        );
        return grid;
    }

    private VerticalLayout createNavActionCard(VaadinIcon iconType, String titleText, String descText,
                                               Class<? extends com.vaadin.flow.component.Component> targetView) {
        VerticalLayout card = createQuickActionCard(iconType, titleText, descText);
        card.getElement().removeAllChildren();
        Icon icon = iconType.create();
        icon.setColor("#238BFF");
        icon.setSize("22px");
        H4 title = new H4(titleText);
        title.getStyle().set("margin", "0.35rem 0 0.15rem 0");
        Paragraph desc = new Paragraph(descText);
        desc.addClassName("rc-muted");
        desc.getStyle().set("margin", "0").set("font-size", "0.84rem");
        VerticalLayout navCard = new VerticalLayout(icon, title, desc);
        navCard.addClassName("rc-quick-action-card");
        navCard.setSpacing(false);
        navCard.addClickListener(e -> com.vaadin.flow.component.UI.getCurrent().navigate(targetView));
        return navCard;
    }

    private VerticalLayout createQuickActionCard(VaadinIcon iconType, String titleText, String descText) {
        Icon icon = iconType.create();
        icon.setColor("#238BFF");
        icon.setSize("22px");

        H4 title = new H4(titleText);
        title.getStyle().set("margin", "0.35rem 0 0.15rem 0");

        Paragraph desc = new Paragraph(descText);
        desc.addClassName("rc-muted");
        desc.getStyle().set("margin", "0").set("font-size", "0.84rem");

        VerticalLayout card = new VerticalLayout(icon, title, desc);
        card.addClassName("rc-quick-action-card");
        card.setSpacing(false);
        card.addClickListener(e ->
                Notification.show(titleText + " will be activated in its upcoming phase.", 2800, Notification.Position.BOTTOM_END));
        return card;
    }

    private VerticalLayout buildSearchAndScheduleSection() {
        H3 heading = new H3("Train Search & Demo Availability Preview");
        heading.getStyle().set("margin", "0");

        List<Station> stations = trainService.getAllStations();

        ComboBox<Station> fromBox = new ComboBox<>("Origin Station");
        fromBox.setItems(stations);
        fromBox.setItemLabelGenerator(Station::getDisplayLabel);
        fromBox.setClearButtonVisible(true);

        ComboBox<Station> toBox = new ComboBox<>("Destination Station");
        toBox.setItems(stations);
        toBox.setItemLabelGenerator(Station::getDisplayLabel);
        toBox.setClearButtonVisible(true);

        Button searchBtn = new Button("Find Trains", VaadinIcon.SEARCH.create(), e -> {
            String src = fromBox.getValue() != null ? fromBox.getValue().getCode() : null;
            String dst = toBox.getValue() != null ? toBox.getValue().getCode() : null;
            trainGrid.setItems(trainService.searchTrains(src, dst));
        });
        searchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout controls = new HorizontalLayout(fromBox, toBox, searchBtn);
        controls.setAlignItems(FlexComponent.Alignment.BASELINE);
        controls.getStyle().set("flex-wrap", "wrap");

        trainGrid.addColumn(Train::getTrainNumber).setHeader("Train #").setAutoWidth(true);
        trainGrid.addColumn(Train::getTrainName).setHeader("Name").setFlexGrow(1);
        trainGrid.addColumn(t -> t.getSourceStation().getCode() + " → " + t.getDestinationStation().getCode())
                .setHeader("Route").setAutoWidth(true);
        trainGrid.addColumn(t -> t.getDepartureTime() + " - " + t.getArrivalTime())
                .setHeader("Departure / Arrival").setAutoWidth(true);
        trainGrid.addColumn(Train::getFormattedDuration).setHeader("Duration").setAutoWidth(true);
        trainGrid.addColumn(Train::getSupportedClasses).setHeader("Classes").setAutoWidth(true);
        trainGrid.setAllRowsVisible(true);
        trainGrid.setItems(trainService.getAllActiveTrains());

        VerticalLayout card = new VerticalLayout(heading, controls, trainGrid);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        return card;
    }

    private Div buildStatusSummaryRow() {
        Div row = new Div();
        row.addClassName("rc-grid-responsive");

        VerticalLayout upcomingCard = new VerticalLayout(
                new H4("Upcoming Journey"),
                new Paragraph("No active bookings yet. Complete Phase 6 to create demo reservations.")
        );
        upcomingCard.addClassName("rc-glass-card");

        VerticalLayout notifCard = new VerticalLayout(
                new H4("Recent Notifications"),
                new Paragraph("Welcome to RAILCONNECT AI! Your account is active in DEMO MODE.")
        );
        notifCard.addClassName("rc-glass-card");

        row.add(upcomingCard, notifCard);
        return row;
    }
}
