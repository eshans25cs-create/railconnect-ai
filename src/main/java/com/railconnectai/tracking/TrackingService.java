package com.railconnectai.tracking;

import com.railconnectai.stations.Station;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TrackingService {

    private final TrainRepository trainRepository;

    public TrackingService(TrainRepository trainRepository) {
        this.trainRepository = trainRepository;
    }

    public enum NodeState {
        PASSED,
        CURRENT,
        UPCOMING
    }

    public record RouteNodeDto(
            String stationCode,
            String stationName,
            String city,
            double latitude,
            double longitude,
            int distanceKm,
            int progressThreshold,
            NodeState state
    ) {
    }

    public record LiveTrainStatusResponse(
            String trainNumber,
            String trainName,
            String sourceCode,
            String destinationCode,
            String currentStation,
            String nextStation,
            LocalTime scheduledDeparture,
            LocalTime scheduledArrival,
            int delayMinutes,
            int journeyProgressPercent,
            String statusNote,
            boolean simulated,
            Instant updatedAt,
            List<RouteNodeDto> routeNodes
    ) {
    }

    public LiveTrainStatusResponse trackTrain(String trainNumber) {
        Train train = trainRepository.findByActiveTrueOrderByDepartureTimeAsc().stream()
                .filter(t -> t.getTrainNumber().equalsIgnoreCase(trainNumber.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Train not found: " + trainNumber));

        int seed = Math.abs((train.getTrainNumber() + LocalTime.now().getHour()).hashCode());
        int progress = 25 + (seed % 65);
        int delay = (seed % 4 == 0) ? 12 : 0;

        List<RouteNodeDto> nodes = buildCorridorNodes(train, progress);
        RouteNodeDto currentNode = nodes.stream()
                .filter(n -> n.state() == NodeState.CURRENT)
                .findFirst()
                .orElse(nodes.get(0));
        int currentIdx = nodes.indexOf(currentNode);
        RouteNodeDto nextNode = (currentIdx + 1 < nodes.size()) ? nodes.get(currentIdx + 1) : nodes.get(nodes.size() - 1);

        return new LiveTrainStatusResponse(
                train.getTrainNumber(),
                train.getTrainName(),
                train.getSourceStation().getCode(),
                train.getDestinationStation().getCode(),
                currentNode.stationName() + " (" + currentNode.stationCode() + ")",
                nextNode.stationName() + " (" + nextNode.stationCode() + ")",
                train.getDepartureTime(),
                train.getArrivalTime(),
                delay,
                progress,
                delay > 0 ? "Running " + delay + " mins late (SIMULATED DEMO TRACKING)" : "Running On Time (SIMULATED DEMO TRACKING)",
                true,
                Instant.now(),
                nodes
        );
    }

    private List<RouteNodeDto> buildCorridorNodes(Train train, int progress) {
        Station src = train.getSourceStation();
        Station dst = train.getDestinationStation();

        double srcLat = src.getLatitude() != null ? src.getLatitude().doubleValue() : 28.64;
        double srcLon = src.getLongitude() != null ? src.getLongitude().doubleValue() : 77.21;
        double dstLat = dst.getLatitude() != null ? dst.getLatitude().doubleValue() : 18.96;
        double dstLon = dst.getLongitude() != null ? dst.getLongitude().doubleValue() : 72.82;

        String[][] midStops = corridorCheckpoints(src.getCode(), dst.getCode());
        int totalDist = train.getDistanceKm();

        List<RouteNodeDto> rawNodes = new ArrayList<>();
        rawNodes.add(makeNode(src.getCode(), src.getName(), src.getCity(), srcLat, srcLon, 0, 0, progress));

        for (int i = 0; i < midStops.length; i++) {
            double fraction = (i + 1.0) / (midStops.length + 1.0);
            int pct = (int) Math.round(fraction * 100);
            double lat = srcLat + (dstLat - srcLat) * fraction;
            double lon = srcLon + (dstLon - srcLon) * fraction;
            int dist = (int) Math.round(totalDist * fraction);
            rawNodes.add(makeNode(midStops[i][0], midStops[i][1], midStops[i][2], lat, lon, dist, pct, progress));
        }

        rawNodes.add(makeNode(dst.getCode(), dst.getName(), dst.getCity(), dstLat, dstLon, totalDist, 100, progress));

        // Mark exactly one node as CURRENT (the closest node <= progress)
        int currentIdx = 0;
        for (int i = 0; i < rawNodes.size(); i++) {
            if (rawNodes.get(i).progressThreshold() <= progress) {
                currentIdx = i;
            }
        }
        List<RouteNodeDto> finalNodes = new ArrayList<>(rawNodes.size());
        for (int i = 0; i < rawNodes.size(); i++) {
            RouteNodeDto n = rawNodes.get(i);
            NodeState state = i < currentIdx ? NodeState.PASSED : (i == currentIdx ? NodeState.CURRENT : NodeState.UPCOMING);
            finalNodes.add(new RouteNodeDto(n.stationCode(), n.stationName(), n.city(),
                    n.latitude(), n.longitude(), n.distanceKm(), n.progressThreshold(), state));
        }
        return finalNodes;
    }

    private RouteNodeDto makeNode(String code, String name, String city, double lat, double lon,
                                  int dist, int pct, int progress) {
        return new RouteNodeDto(code, name, city, lat, lon, dist, pct, NodeState.UPCOMING);
    }

    private String[][] corridorCheckpoints(String src, String dst) {
        if ("NDLS".equals(src) && "MMCT".equals(dst)) {
            return new String[][]{
                    {"MTJ", "Mathura Junction", "Mathura"},
                    {"KOTA", "Kota Junction", "Kota"},
                    {"BRC", "Vadodara Junction", "Vadodara"}
            };
        }
        if ("NDLS".equals(src) && "HYB".equals(dst)) {
            return new String[][]{
                    {"AGC", "Agra Cantt", "Agra"},
                    {"BPL", "Bhopal Junction", "Bhopal"},
                    {"NGP", "Nagpur Junction", "Nagpur"}
            };
        }
        if ("NDLS".equals(src) && "HWH".equals(dst)) {
            return new String[][]{
                    {"CNB", "Kanpur Central", "Kanpur"},
                    {"PRYJ", "Prayagraj Junction", "Prayagraj"},
                    {"DHN", "Dhanbad Junction", "Dhanbad"}
            };
        }
        return new String[][]{
                {"SEC1", "Corridor Junction 1", "Midpoint North"},
                {"SEC2", "Corridor Junction 2", "Central Hub"},
                {"SEC3", "Corridor Junction 3", "Approach"}
        };
    }
}
