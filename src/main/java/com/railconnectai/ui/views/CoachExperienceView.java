package com.railconnectai.ui.views;

import com.railconnectai.availability.AvailabilityService;
import com.railconnectai.availability.AvailabilityService.SeatAvailabilityDto;
import com.railconnectai.coaches.CoachMediaService;
import com.railconnectai.coaches.CoachMediaService.CoachLayoutResponse;
import com.railconnectai.coaches.CoachMediaService.CoachMediaResponse;
import com.railconnectai.coaches.CoachMediaService.CoachSummary;
import com.railconnectai.seats.SeatStatus;
import com.railconnectai.ui.layout.MainLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.time.LocalDate;
import java.util.List;

@Route(value = "coach-experience", layout = MainLayout.class)
@PageTitle("Immersive Coach Experience | RAILCONNECT AI")
@AnonymousAllowed
public class CoachExperienceView extends VerticalLayout implements HasUrlParameter<Long> {

    private final CoachMediaService coachMediaService;
    private final AvailabilityService availabilityService;

    private final ComboBox<CoachSummary> coachBox = new ComboBox<>("Select Coach");
    private final ComboBox<String> soundBox = new ComboBox<>("Ambient Soundscape");
    private final Div exteriorContainer = new Div();
    private final Div panoramicStage = new Div();
    private final VerticalLayout berthInfoPanel = new VerticalLayout();
    private final Span bayIndicator = new Span();

    private CoachLayoutResponse currentLayout;
    private CoachMediaResponse currentMedia;
    private List<SeatAvailabilityDto> currentSeats = List.of();
    private SeatAvailabilityDto selectedSeat;
    private int currentBay = 1;
    private double zoomLevel = 1.0;

    public CoachExperienceView(CoachMediaService coachMediaService,
                               AvailabilityService availabilityService) {
        this.coachMediaService = coachMediaService;
        this.availabilityService = availabilityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        add(
                buildHeader(),
                buildControlBar(),
                exteriorContainer,
                buildPanoramicViewport(),
                berthInfoPanel
        );
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Long coachId) {
        List<CoachSummary> coaches = coachMediaService.listAllDemoCoaches();
        coachBox.setItems(coaches);
        coachBox.setItemLabelGenerator(CoachSummary::label);

        if (coachId != null) {
            coaches.stream().filter(c -> c.coachId().equals(coachId)).findFirst().ifPresent(coachBox::setValue);
        } else if (!coaches.isEmpty()) {
            coachBox.setValue(coaches.get(0));
        }
        loadSelectedCoach();
    }

    private VerticalLayout buildHeader() {
        Span badge = new Span("JAVA-ONLY PANORAMIC SIMULATION · DEMO DATA");
        badge.addClassName("rc-demo-badge");

        H2 title = new H2("Immersive Coach Experience & Walkthrough");
        title.getStyle().set("margin", "0.25rem 0 0 0");

        Paragraph notice = new Paragraph(
                "Explore coach exteriors, panoramic bay walkthroughs, window/aisle indicators, and server-side berth selection."
        );
        notice.addClassName("rc-muted");
        notice.getStyle().set("margin", "0");

        VerticalLayout header = new VerticalLayout(badge, title, notice);
        header.addClassName("rc-glass-card");
        header.setWidthFull();
        return header;
    }

    private VerticalLayout buildControlBar() {
        coachBox.setWidth("320px");
        coachBox.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                currentBay = 1;
                selectedSeat = null;
                loadSelectedCoach();
            }
        });

        soundBox.setItems("Muted", "LHB AC Cabin Hum", "Station Ambience");
        soundBox.setValue("Muted");
        soundBox.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                Notification.show("Ambient audio profile set to: " + e.getValue(), 2200, Notification.Position.BOTTOM_END);
            }
        });

        Button zoomOut = new Button("1.0x", e -> setZoom(1.0));
        Button zoomMid = new Button("1.15x", e -> setZoom(1.15));
        Button zoomIn = new Button("1.3x", e -> setZoom(1.3));
        zoomOut.addThemeVariants(ButtonVariant.LUMO_SMALL);
        zoomMid.addThemeVariants(ButtonVariant.LUMO_SMALL);
        zoomIn.addThemeVariants(ButtonVariant.LUMO_SMALL);

        HorizontalLayout row = new HorizontalLayout(coachBox, soundBox, zoomOut, zoomMid, zoomIn);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.BASELINE);
        row.getStyle().set("flex-wrap", "wrap");

        VerticalLayout card = new VerticalLayout(row);
        card.addClassName("rc-glass-card");
        card.setWidthFull();

        berthInfoPanel.addClassName("rc-glass-card");
        berthInfoPanel.setWidthFull();
        berthInfoPanel.setVisible(false);

        return card;
    }

    private VerticalLayout buildPanoramicViewport() {
        Button prevBayBtn = new Button("Previous Bay", VaadinIcon.ARROW_LEFT.create(), e -> {
            if (currentLayout != null && currentBay > 1) {
                currentBay--;
                renderBayView();
            }
        });
        Button nextBayBtn = new Button("Next Bay", VaadinIcon.ARROW_RIGHT.create(), e -> {
            if (currentLayout != null && currentBay < currentLayout.totalBays()) {
                currentBay++;
                renderBayView();
            }
        });
        nextBayBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout navRow = new HorizontalLayout(prevBayBtn, bayIndicator, nextBayBtn);
        navRow.setAlignItems(FlexComponent.Alignment.CENTER);
        navRow.setWidthFull();
        navRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        HorizontalLayout legend = new HorizontalLayout(
                createLegendBadge("Available (Demo)", "rc-seat-available"),
                createLegendBadge("Occupied", "rc-seat-occupied"),
                createLegendBadge("Selected", "rc-seat-selected"),
                createLegendBadge("Blocked", "rc-seat-blocked")
        );
        legend.getStyle().set("flex-wrap", "wrap");

        panoramicStage.addClassName("rc-panoramic-stage");

        Div viewport = new Div(panoramicStage);
        viewport.addClassName("rc-panoramic-viewport");
        viewport.setWidthFull();

        VerticalLayout container = new VerticalLayout(navRow, legend, viewport);
        container.addClassName("rc-glass-card");
        container.setWidthFull();
        return container;
    }

    private Span createLegendBadge(String text, String cssClass) {
        Span badge = new Span(text);
        badge.addClassNames("rc-seat-btn", cssClass);
        return badge;
    }

    private void loadSelectedCoach() {
        CoachSummary selected = coachBox.getValue();
        if (selected == null) {
            return;
        }
        currentLayout = coachMediaService.getCoachLayout(selected.coachId());
        currentMedia = coachMediaService.getCoachMedia(selected.coachId());
        currentSeats = availabilityService.getCoachSeats(selected.coachId(), LocalDate.now().plusDays(1));
        renderExteriorView();
        renderBayView();
    }

    private void renderExteriorView() {
        exteriorContainer.removeAll();
        exteriorContainer.setWidthFull();

        H3 extTitle = new H3(currentLayout.trainNumber() + " · " + currentLayout.trainName()
                + " — Coach " + currentLayout.coachNumber() + " (" + currentLayout.coachClass() + ")");
        extTitle.getStyle().set("margin", "0");

        Paragraph extDesc = new Paragraph(
                "Exterior: " + currentMedia.exteriorStyle()
                        + " | Interior: " + currentMedia.interiorAmbiance()
                        + " | " + currentMedia.simulationNotice()
        );
        extDesc.addClassName("rc-muted");
        extDesc.getStyle().set("margin", "0.25rem 0 0 0").set("font-size", "0.86rem");

        Div windowStrip = new Div();
        windowStrip.addClassName("rc-coach-window-strip");
        for (int i = 1; i <= currentLayout.totalBays(); i++) {
            Div win = new Div();
            win.addClassName("rc-coach-window");
            if (i == currentBay) {
                win.getStyle().set("border-color", "#FFFFFF").set("box-shadow", "0 0 10px #46D7FF");
            }
            windowStrip.add(win);
        }

        Div exterior = new Div(extTitle, extDesc, windowStrip);
        exterior.addClassName("rc-coach-exterior");
        exteriorContainer.add(exterior);
    }

    private void renderBayView() {
        panoramicStage.removeAll();
        if (currentLayout == null) {
            return;
        }
        bayIndicator.setText("Bay " + currentBay + " of " + currentLayout.totalBays()
                + " · " + currentLayout.description());

        int perBay = currentLayout.berthsPerBay();
        int startBerth = (currentBay - 1) * perBay + 1;
        int endBerth = Math.min(currentLayout.totalBerths(), currentBay * perBay);

        List<SeatAvailabilityDto> baySeats = currentSeats.stream()
                .filter(s -> s.berthNumber() >= startBerth && s.berthNumber() <= endBerth)
                .toList();

        Div mainRow = new Div();
        mainRow.addClassName("rc-seat-grid");

        Div aisle = new Div();
        aisle.addClassName("rc-aisle-strip");
        aisle.setText("WALKTHROUGH AISLE · BAY " + currentBay + " · WINDOW & SIDE INDICATORS");

        Div sideRow = new Div();
        sideRow.addClassName("rc-seat-grid");

        for (SeatAvailabilityDto seat : baySeats) {
            boolean isSelected = selectedSeat != null && selectedSeat.berthNumber() == seat.berthNumber();
            String indicator = seat.windowSide() ? " [Window]" : " [Aisle]";
            Button btn = new Button("#" + seat.berthNumber() + " " + seat.berthType() + indicator);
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
                renderBayView();
                showBerthDetails();
            });

            if (seat.berthType().startsWith("SIDE")) {
                sideRow.add(btn);
            } else {
                mainRow.add(btn);
            }
        }

        VerticalLayout bayCard = new VerticalLayout(mainRow, aisle, sideRow);
        bayCard.addClassName("rc-bay-card");
        bayCard.setSpacing(true);
        panoramicStage.add(bayCard);
        renderExteriorView();
    }

    private void showBerthDetails() {
        if (selectedSeat == null || currentLayout == null) {
            return;
        }
        berthInfoPanel.removeAll();
        berthInfoPanel.setVisible(true);

        H3 title = new H3("Berth Inspection — " + currentLayout.coachNumber() + " #" + selectedSeat.berthNumber());
        title.getStyle().set("margin", "0");

        Paragraph info = new Paragraph(
                "Position: " + selectedSeat.berthType()
                        + (selectedSeat.windowSide() ? " | Window Side" : " | Aisle Side")
                        + (selectedSeat.accessible() ? " | Door-Accessible" : "")
                        + " | Status: Available (Demo)"
        );

        Button confirmBtn = new Button("Confirm Preferred Berth (Ready for Phase 6 Booking)", e ->
                Notification.show("Berth " + currentLayout.coachNumber() + "-" + selectedSeat.berthNumber()
                        + " confirmed in coach walkthrough.", 3500, Notification.Position.BOTTOM_END));
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        berthInfoPanel.add(title, info, confirmBtn);
    }

    private void setZoom(double scale) {
        this.zoomLevel = scale;
        panoramicStage.getStyle().set("transform", "scale(" + zoomLevel + ")");
    }
}
