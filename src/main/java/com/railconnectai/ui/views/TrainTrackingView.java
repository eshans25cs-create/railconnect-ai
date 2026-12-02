package com.railconnectai.ui.views;

import com.railconnectai.tracking.TrackingService;
import com.railconnectai.tracking.TrackingService.LiveTrainStatusResponse;
import com.railconnectai.tracking.TrackingService.NodeState;
import com.railconnectai.tracking.TrackingService.RouteNodeDto;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainService;
import com.railconnectai.ui.layout.MainLayout;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.util.List;
import java.util.Locale;

@Route(value = "tracking", layout = MainLayout.class)
@PageTitle("Live Train Tracking | RAILCONNECT AI")
@AnonymousAllowed
public class TrainTrackingView extends VerticalLayout {

    private final TrackingService trackingService;
    private final VerticalLayout statusCard = new VerticalLayout();

    public TrainTrackingView(TrainService trainService, TrackingService trackingService) {
        this.trackingService = trackingService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1100px").set("margin", "0 auto");

        Span badge = new Span("SIMULATED TRAIN TRACKING · DEMO MODE");
        badge.addClassName("rc-demo-badge");

        H2 title = new H2("Live Train Tracking & Corridor Map");
        title.getStyle().set("margin", "0.25rem 0 0 0");

        List<Train> trains = trainService.getAllActiveTrains();
        ComboBox<Train> trainBox = new ComboBox<>("Select Train");
        trainBox.setWidth("320px");
        trainBox.setItems(trains);
        trainBox.setItemLabelGenerator(t -> t.getTrainNumber() + " - " + t.getTrainName());
        if (!trains.isEmpty()) {
            trainBox.setValue(trains.get(0));
        }

        Button trackBtn = new Button("Track Live Status", VaadinIcon.MAP_MARKER.create(), e -> {
            if (trainBox.getValue() != null) {
                renderTracking(trainBox.getValue().getTrainNumber());
            }
        });
        trackBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout controls = new HorizontalLayout(trainBox, trackBtn);
        controls.setAlignItems(FlexComponent.Alignment.BASELINE);
        controls.getStyle().set("flex-wrap", "wrap");

        VerticalLayout topCard = new VerticalLayout(badge, title, controls);
        topCard.addClassName("rc-glass-card");
        topCard.setWidthFull();

        statusCard.addClassName("rc-glass-card");
        statusCard.setWidthFull();
        add(topCard, statusCard);

        if (!trains.isEmpty()) {
            renderTracking(trains.get(0).getTrainNumber());
        }
    }

    private void renderTracking(String trainNumber) {
        LiveTrainStatusResponse status = trackingService.trackTrain(trainNumber);
        statusCard.removeAll();

        H3 heading = new H3(status.trainNumber() + " · " + status.trainName());
        heading.getStyle().set("margin", "0");

        Paragraph route = new Paragraph("Route: " + status.sourceCode() + " → " + status.destinationCode()
                + " | Current: " + status.currentStation()
                + " | Next Station: " + status.nextStation());
        Paragraph timing = new Paragraph("Scheduled: " + status.scheduledDeparture() + " – " + status.scheduledArrival()
                + " | Status: " + status.statusNote());
        timing.addClassName("rc-muted");

        ProgressBar progress = new ProgressBar(0, 100, status.journeyProgressPercent());
        progress.setWidthFull();
        Span progressLabel = new Span("Journey Progress: " + status.journeyProgressPercent() + "%");
        progressLabel.addClassName("rc-muted");

        // 1. Pure-Java SVG Corridor Map with Station Nodes & Live Train Marker
        Div mapFrame = new Div(new Html(buildCorridorMapSvg(status)));
        mapFrame.addClassName("rc-map-frame");

        // 2. Interactive Station Nodes Timeline
        Div nodesRow = new Div();
        nodesRow.addClassName("rc-route-nodes");
        for (RouteNodeDto node : status.routeNodes()) {
            nodesRow.add(createNodeCard(node));
        }

        statusCard.add(heading, route, timing, mapFrame, nodesRow, progress, progressLabel);
    }

    private Div createNodeCard(RouteNodeDto node) {
        Div dot = new Div();
        dot.addClassName("rc-node-dot");

        Span code = new Span(node.stationCode());
        code.getStyle().set("font-weight", "700").set("font-size", "0.9rem");

        Span city = new Span(node.city());
        city.addClassName("rc-muted");
        city.getStyle().set("font-size", "0.78rem");

        Span dist = new Span(node.distanceKm() + " km · " + node.state().name());
        dist.getStyle().set("font-size", "0.72rem").set("color", switch (node.state()) {
            case PASSED -> "#16C784";
            case CURRENT -> "#46D7FF";
            case UPCOMING -> "#A8B3C4";
        });

        Div item = new Div(dot, code, city, dist);
        item.addClassName("rc-node-item");
        item.addClassName(switch (node.state()) {
            case PASSED -> "rc-node-passed";
            case CURRENT -> "rc-node-current";
            case UPCOMING -> "rc-node-upcoming";
        });
        return item;
    }

    private String buildCorridorMapSvg(LiveTrainStatusResponse status) {
        List<RouteNodeDto> nodes = status.routeNodes();
        double minLon = 68.0, maxLon = 92.0;
        double minLat = 10.0, maxLat = 32.0;
        int width = 820, height = 260, pad = 42;

        StringBuilder points = new StringBuilder();
        StringBuilder nodesSvg = new StringBuilder();

        double trainX = pad;
        double trainY = height / 2.0;

        for (int i = 0; i < nodes.size(); i++) {
            RouteNodeDto n = nodes.get(i);
            double x = pad + ((n.longitude() - minLon) / (maxLon - minLon)) * (width - 2 * pad);
            double y = height - pad - ((n.latitude() - minLat) / (maxLat - minLat)) * (height - 2 * pad);
            points.append(String.format(Locale.US, "%.1f,%.1f ", x, y));

            String fill = switch (n.state()) {
                case PASSED -> "#16C784";
                case CURRENT -> "#238BFF";
                case UPCOMING -> "#475569";
            };
            String stroke = n.state() == NodeState.CURRENT ? "#46D7FF" : "#FFFFFF";
            int radius = n.state() == NodeState.CURRENT ? 9 : 6;

            if (n.state() == NodeState.CURRENT) {
                trainX = x;
                trainY = y;
            }

            nodesSvg.append(String.format(Locale.US,
                    "<circle cx='%.1f' cy='%.1f' r='%d' fill='%s' stroke='%s' stroke-width='2'/>",
                    x, y, radius, fill, stroke));
            nodesSvg.append(String.format(Locale.US,
                    "<text x='%.1f' y='%.1f' fill='#FFFFFF' font-size='11' font-weight='700' text-anchor='middle'>%s</text>",
                    x, y - 14, n.stationCode()));
            nodesSvg.append(String.format(Locale.US,
                    "<text x='%.1f' y='%.1f' fill='#A8B3C4' font-size='9' text-anchor='middle'>%s</text>",
                    x, y + 20, n.city()));
        }

        return """
                <svg viewBox="0 0 820 260" width="100%%" height="240" xmlns="http://www.w3.org/2000/svg">
                  <defs>
                    <linearGradient id="routeGrad" x1="0%%" y1="0%%" x2="100%%" y2="0%%">
                      <stop offset="0%%" stop-color="#16C784"/>
                      <stop offset="60%%" stop-color="#238BFF"/>
                      <stop offset="100%%" stop-color="#46D7FF"/>
                    </linearGradient>
                  </defs>
                  <g stroke="rgba(255,255,255,0.06)" stroke-width="1">
                    <line x1="0" y1="65" x2="820" y2="65"/>
                    <line x1="0" y1="130" x2="820" y2="130"/>
                    <line x1="0" y1="195" x2="820" y2="195"/>
                    <line x1="205" y1="0" x2="205" y2="260"/>
                    <line x1="410" y1="0" x2="410" y2="260"/>
                    <line x1="615" y1="0" x2="615" y2="260"/>
                  </g>
                  <text x="16" y="24" fill="#46D7FF" font-size="11" font-weight="600">INDIA CORRIDOR RADAR MAP (SIMULATED DEMO NODES)</text>
                  <polyline fill="none" stroke="url(#routeGrad)" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" points="%s"/>
                  %s
                  <circle cx="%.1f" cy="%.1f" r="15" fill="rgba(70,215,255,0.22)" stroke="#46D7FF" stroke-width="1.5"/>
                </svg>
                """.formatted(points.toString().trim(), nodesSvg.toString(), trainX, trainY);
    }
}
