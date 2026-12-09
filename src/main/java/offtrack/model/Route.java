package offtrack.model;

import java.util.*;

public final class Route {
    private final List<String> locationIds;
    public Route(List<String> locationIds) {
        List<String> copy = new ArrayList<>(locationIds);
        if (new HashSet<>(copy).size() != copy.size()) {
            throw new IllegalArgumentException("A route cannot revisit the same location.");
        }
        this.locationIds = Collections.unmodifiableList(copy);
    }
    public List<String> getLocationIds() { return locationIds; }
    public int getRoadSegmentCount() { return Math.max(0, locationIds.size() - 1); }
    public boolean isEmpty() { return locationIds.isEmpty(); }

    public static Route via(Route firstLeg, Route secondLeg) {
        if (firstLeg == null || secondLeg == null || firstLeg.isEmpty() || secondLeg.isEmpty()) {
            throw new IllegalArgumentException("Both route legs must be available.");
        }
        List<String> combined = new ArrayList<>(firstLeg.getLocationIds());
        List<String> second = secondLeg.getLocationIds();
        if (!combined.get(combined.size() - 1).equals(second.get(0))) {
            throw new IllegalArgumentException("Route legs do not meet at the waypoint.");
        }
        combined.addAll(second.subList(1, second.size()));
        return new Route(combined);
    }
}
