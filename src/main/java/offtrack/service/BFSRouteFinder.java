package offtrack.service;

import offtrack.exception.NoRouteException;
import offtrack.model.*;
import java.util.*;

public final class BFSRouteFinder implements RouteStrategy {
    @Override public Route find(CityMap map, String startId, String destinationId) {
        Queue<PathNode> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(new PathNode(startId, null)); visited.add(startId);
        while (!queue.isEmpty()) {
            PathNode current = queue.remove();
            if (current.getLocationId().equals(destinationId)) return new Route(current.toPath());
            for (String next : map.openNeighbors(current.getLocationId())) if (visited.add(next)) queue.add(new PathNode(next, current));
        }
        throw new NoRouteException(startId, destinationId);
    }

    public Route findVia(CityMap map, String startId, String waypointId, String destinationId) {
        Queue<List<String>> queue = new ArrayDeque<>();
        Set<String> visitedStates = new HashSet<>();
        List<String> initial = new ArrayList<>();
        initial.add(startId);
        queue.add(initial);
        visitedStates.add(stateKey(initial));

        while (!queue.isEmpty()) {
            List<String> path = queue.remove();
            String current = path.get(path.size() - 1);
            if (current.equals(destinationId) && path.contains(waypointId)) return new Route(path);
            if (current.equals(destinationId)) continue;

            for (String next : map.openNeighbors(current)) {
                // A waypoint route must be a single simple path; revisiting a
                // junction would create a loop even if each leg is BFS-shortest.
                if (path.contains(next)) continue;
                List<String> extended = new ArrayList<>(path);
                extended.add(next);
                String key = stateKey(extended);
                if (visitedStates.add(key)) queue.add(extended);
            }
        }
        throw new NoRouteException("No loop-free route passes through " + waypointId + " from " + startId
                + " to " + destinationId + ". Choose a waypoint that does not require retracing a junction.");
    }

    private String stateKey(List<String> path) {
        List<String> visited = new ArrayList<>(path);
        Collections.sort(visited);
        return path.get(path.size() - 1) + "|" + String.join(",", visited);
    }
}
