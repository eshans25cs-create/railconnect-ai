package com.railconnectai.ui.views;

import com.railconnectai.stations.Station;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainService;
import com.railconnectai.ui.layout.MainLayout;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.util.List;

@Route(value = "", layout = MainLayout.class)
@PageTitle("RAILCONNECT AI | Smart Railway Booking & Passenger Safety")
@AnonymousAllowed
public class LandingView extends VerticalLayout {

    private final TrainService trainService;
    private final Grid<Train> previewGrid = new Grid<>(Train.class, false);

    public LandingView(TrainService trainService) {
        this.trainService = trainService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        add(buildHeroSection(), buildFeatureGrid(), buildDemoTrainExplorer());
    }

    private VerticalLayout buildHeroSection() {
        Span pill = new Span("INDIA · INDIAN RAILWAYS · DEMO SIMULATION");
        pill.addClassName("rc-pill-success");

        H1 title = new H1("Your Journey. Your Intelligence. Your Safety.");
        title.addClassName("rc-hero-title");

        Paragraph subtitle = new Paragraph(
                "RAILCONNECT AI unifies AI-assisted train recommendations, real-time seat availability, "
                        + "interactive coach exploration, passenger-approved UPI booking, and dedicated safety reporting "
                        + "in a pure Java platform."
        );
        subtitle.addClassName("rc-muted");
        subtitle.getStyle().set("max-width", "760px").set("font-size", "1.05rem");

        Button startBtn = new Button("Open Passenger Dashboard", VaadinIcon.ARROW_RIGHT.create(),
                e -> UI.getCurrent().navigate(DashboardView.class));
        startBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);

        Button registerBtn = new Button("Create Passenger Account",
                e -> UI.getCurrent().navigate(RegisterView.class));
        registerBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST, ButtonVariant.LUMO_LARGE);

        HorizontalLayout ctaRow = new HorizontalLayout(startBtn, registerBtn);
        ctaRow.setSpacing(true);
        ctaRow.getStyle().set("flex-wrap", "wrap");

        VerticalLayout hero = new VerticalLayout(pill, title, subtitle, ctaRow);
        hero.addClassName("rc-hero");
        hero.setSpacing(true);
        return hero;
    }

    private Div buildFeatureGrid() {
        Div grid = new Div();
        grid.addClassName("rc-grid-responsive");

        grid.add(
                createFeatureCard(VaadinIcon.SPARK_LINE, "AI Train & Berth Intelligence",
                        "Compare fastest, cheapest, and arrival-deadline trains with transparent AI explanations."),
                createFeatureCard(VaadinIcon.CUBE, "Immersive Coach Experience",
                        "Explore LHB & Vande Bharat coach interiors, window/aisle indicators, and server-side berth selection."),
                createFeatureCard(VaadinIcon.CHECK_CIRCLE, "Passenger-Approved Booking",
                        "AI prepares and recommends; you review, approve, and pay via verified UPI sandbox workflows."),
                createFeatureCard(VaadinIcon.SHIELD, "Safety & Luggage Protection",
                        "Dedicated lost luggage reports, evidence uploads, and confidential security incident tracking.")
        );
        return grid;
    }

    private VerticalLayout createFeatureCard(VaadinIcon iconType, String titleText, String descText) {
        Icon icon = iconType.create();
        icon.setColor("#46D7FF");
        icon.setSize("24px");

        H3 title = new H3(titleText);
        title.getStyle().set("margin", "0.25rem 0").set("font-size", "1.05rem");

        Paragraph desc = new Paragraph(descText);
        desc.addClassName("rc-muted");
        desc.getStyle().set("margin", "0").set("font-size", "0.9rem");

        VerticalLayout card = new VerticalLayout(icon, title, desc);
        card.addClassName("rc-glass-card");
        card.setPadding(true);
        card.setSpacing(false);
        return card;
    }

    private VerticalLayout buildDemoTrainExplorer() {
        H2 heading = new H2("Live Demo Schedule Preview (MySQL Seeded Data)");
        heading.getStyle().set("margin", "0").set("font-size", "1.25rem");

        List<Station> stations = trainService.getAllStations();

        ComboBox<Station> sourceBox = new ComboBox<>("From Station");
        sourceBox.setItems(stations);
        sourceBox.setItemLabelGenerator(Station::getDisplayLabel);
        sourceBox.setPlaceholder("All Origins");
        sourceBox.setClearButtonVisible(true);

        ComboBox<Station> destBox = new ComboBox<>("To Station");
        destBox.setItems(stations);
        destBox.setItemLabelGenerator(Station::getDisplayLabel);
        destBox.setPlaceholder("All Destinations");
        destBox.setClearButtonVisible(true);

        Button searchBtn = new Button("Search Demo Trains", VaadinIcon.SEARCH.create(), e -> {
            String src = sourceBox.getValue() != null ? sourceBox.getValue().getCode() : null;
            String dst = destBox.getValue() != null ? destBox.getValue().getCode() : null;
            previewGrid.setItems(trainService.searchTrains(src, dst));
        });
        searchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout filterBar = new HorizontalLayout(sourceBox, destBox, searchBtn);
        filterBar.setAlignItems(FlexComponent.Alignment.BASELINE);
        filterBar.setWidthFull();
        filterBar.getStyle().set("flex-wrap", "wrap");

        previewGrid.addColumn(Train::getTrainNumber).setHeader("Train #").setAutoWidth(true);
        previewGrid.addColumn(Train::getTrainName).setHeader("Train Name").setFlexGrow(1);
        previewGrid.addColumn(t -> t.getSourceStation().getCode() + " → " + t.getDestinationStation().getCode())
                .setHeader("Route").setAutoWidth(true);
        previewGrid.addColumn(t -> t.getDepartureTime() + " - " + t.getArrivalTime())
                .setHeader("Timing").setAutoWidth(true);
        previewGrid.addColumn(Train::getFormattedDuration).setHeader("Duration").setAutoWidth(true);
        previewGrid.addColumn(Train::getSupportedClasses).setHeader("Classes").setAutoWidth(true);
        previewGrid.setAllRowsVisible(true);
        previewGrid.setItems(trainService.getAllActiveTrains());

        VerticalLayout container = new VerticalLayout(heading, filterBar, previewGrid);
        container.addClassName("rc-glass-card");
        container.setWidthFull();
        return container;
    }
}
