package offtrack.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import offtrack.db.OffTrackDatabase;
import offtrack.model.*;
import offtrack.repository.IncidentRepository;
import offtrack.service.*;
import offtrack.util.*;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Embedded HTTP REST API and Static Web Server for OffTrack.
 * Uses Java standard library com.sun.net.httpserver.HttpServer (no external dependencies).
 */
public final class HttpApiServer {
    public static final int DEFAULT_PORT = 8080;

    private final int port;
    private final HttpServer server;
    private final CityMap map;
    private final MapService mapService;
    private final RouteService routeService;
    private final RoadClosureService roadClosureService;
    private final IncidentRepository incidentRepository;
    private final DispatchService dispatchService;
    private final MapReportService mapReportService;
    private final OffTrackConfiguration configuration;
    private final OffTrackDatabase database;
    private final Path webRoot;

    public HttpApiServer(int port) throws IOException {
        this.port = port;
        this.configuration = new OffTrackConfiguration();
        this.database = new OffTrackDatabase();
        this.database.initialize();
        this.map = MapLoader.loadCampusSample();
        this.mapService = new MapService(map);
        this.routeService = new RouteService(map);
        this.roadClosureService = new RoadClosureService(map, new ClosureFileStore(configuration.closureDataFile()));
        this.roadClosureService.attachDatabase(database);
        this.incidentRepository = new IncidentRepository();
        this.dispatchService = new DispatchService(mapService, routeService, configuration.medicalCentreId(), incidentRepository);
        this.dispatchService.attachDatabase(database);
        this.mapReportService = new MapReportService(mapService, incidentRepository);
        this.webRoot = Paths.get("web").toAbsolutePath().normalize();

        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newCachedThreadPool());

        registerRoutes();
    }

    private void registerRoutes() {
        // API routes
        server.createContext(ApiEndpoints.LOGIN, new LoginHandler());
        server.createContext(ApiEndpoints.STATUS, new StatusHandler());
        server.createContext(ApiEndpoints.LOCATIONS, new LocationsHandler());
        server.createContext(ApiEndpoints.ROADS, new RoadsHandler());
        server.createContext(ApiEndpoints.SUMMARY, new SummaryHandler());
        server.createContext(ApiEndpoints.ROUTE, new RouteHandler());
        server.createContext(ApiEndpoints.CLOSURES, new ClosuresHandler());
        server.createContext(ApiEndpoints.CLOSURES_CLOSE, new CloseRoadHandler());
        server.createContext(ApiEndpoints.CLOSURES_REOPEN, new ReopenRoadHandler());
        server.createContext(ApiEndpoints.DISPATCH, new DispatchHandler());
        server.createContext(ApiEndpoints.DISPATCHES, new DispatchesHandler());

        // Static files fallback
        server.createContext(ApiEndpoints.STATIC_ROOT, new StaticFileHandler(webRoot));
    }

    public void start() {
        server.start();
        System.out.println("======================================================");
        System.out.println(" OffTrack Web Server running at: http://localhost:" + port);
        System.out.println(" API Endpoints: http://localhost:" + port + "/api/status");
        System.out.println(" Static Web UI: http://localhost:" + port + "/");
        System.out.println("======================================================");
    }

    public void stop() {
        server.stop(0);
        System.out.println("OffTrack Web Server stopped.");
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) { }
        }
        try {
            HttpApiServer server = new HttpApiServer(port);
            server.start();
            System.out.println("Press Ctrl+C to terminate.");
        } catch (IOException e) {
            System.err.println("Failed to start server on port " + port + ": " + e.getMessage());
        }
    }

    // ----------------------------------------------------
    // Handlers
    // ----------------------------------------------------

    private class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", "ok");
            data.put("application", "OffTrack Emergency Route Navigation");
            data.put("version", "2.0.0");
            data.put("medicalCentreId", configuration.medicalCentreId());
            data.put("mapName", configuration.mapName());
            data.put("databaseConnected", database.isConnected());
            data.put("timestamp", System.currentTimeMillis());
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(data));
        }
    }

    private class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpExchangeUtils.sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String body = HttpExchangeUtils.readRequestBody(exchange);
            Map<String, String> req = HttpJsonUtils.parseSimpleJson(body);
            String email = req.get("email");
            String password = req.get("password");

            if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"Email and password are required.\"}");
                return;
            }

            if (!database.isConnected()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 503, "{\"error\":\"MySQL database is not connected. Fill DB_USER and DB_PASSWORD in DatabaseConfig.java and restart the server.\"}");
                return;
            }

            try {
                Map<String, String> user = database.authenticateUser(email, password);
                if (user == null) {
                    HttpExchangeUtils.sendJsonResponse(exchange, 401, "{\"error\":\"Invalid email or password.\"}");
                    return;
                }
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("authenticated", true);
                res.put("email", user.get("email"));
                res.put("fullName", user.get("fullName"));
                res.put("role", user.get("role"));
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            } catch (Exception e) {
                HttpExchangeUtils.sendJsonResponse(exchange, 500, "{\"error\":\"Database authentication error: " + HttpJsonUtils.escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private class LocationsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            List<Map<String, Object>> list = new ArrayList<>();

            // Rough map positions shared with the Leaflet campus demonstration.
            Map<String, double[]> coordinates = new HashMap<>();
            coordinates.put("A", new double[]{30.51450, 76.65960}); // Main Gate, near the south access road
            coordinates.put("B", new double[]{30.51472, 76.66218}); // Pie Girls Hostel
            coordinates.put("C", new double[]{30.51728, 76.66053}); // Le Corbusier Block
            coordinates.put("D", new double[]{30.51770, 76.66010}); // Library
            coordinates.put("E", new double[]{30.51625, 76.66050}); // Turing Block
            coordinates.put("F", new double[]{30.51780, 76.65734}); // Neelam Hospital
            coordinates.put("G", new double[]{30.51395, 76.66043}); // Martin Luther Block
            coordinates.put("H", new double[]{30.51395, 76.65982}); // Rockefeller Block
            coordinates.put("I", new double[]{30.51644, 76.65921}); // Newton Block
            coordinates.put("J", new double[]{30.51568, 76.65951}); // De Morgan Block
            coordinates.put("K", new double[]{30.51584, 76.66116}); // Einstein Hall, within Galileo Block
            coordinates.put("L", new double[]{30.51507, 76.65909}); // Pythagoras Block
            coordinates.put("M", new double[]{30.51580, 76.66109}); // Galileo Block
            coordinates.put("N", new double[]{30.51725, 76.65953}); // Campus Park
            coordinates.put("O", new double[]{30.51535, 76.65941}); // Campus Hall
            coordinates.put("P", new double[]{30.51492, 76.65981}); // Square 1
            coordinates.put("Q", new double[]{30.51365, 76.66163}); // Boys Hostel
            coordinates.put("R", new double[]{30.51580, 76.65714}); // Exploratorium
            coordinates.put("S", new double[]{30.51577, 76.65811}); // Sportorium
            coordinates.put("T", new double[]{30.51668, 76.65800}); // Football Ground
            coordinates.put("U", new double[]{30.51610, 76.65866}); // Volleyball Court
            coordinates.put("V", new double[]{30.51645, 76.66000}); // Edison Block
            coordinates.put("W", new double[]{30.51570, 76.66065}); // Fleming Block
            coordinates.put("X", new double[]{30.51773, 76.65898}); // Admissions Block
            coordinates.put("Y", new double[]{30.51457, 76.66045}); // T-point junction from supplied map markup

            for (Location loc : map.getLocations()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", loc.getId());
                item.put("name", loc.getName());
                item.put("type", loc.getType().name());
                item.put("isMedicalCentre", loc.getId().equalsIgnoreCase(configuration.medicalCentreId()));
                double[] coordinate = coordinates.getOrDefault(loc.getId(), new double[]{30.5163, 76.6601});
                item.put("lat", coordinate[0]);
                item.put("lng", coordinate[1]);
                list.add(item);
            }
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(list));
        }
    }

    private class RoadsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            List<Map<String, Object>> list = new ArrayList<>();
            for (Road road : map.getRoads()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", road.getId());
                item.put("from", road.getFirstLocationId());
                item.put("to", road.getSecondLocationId());
                item.put("blocked", road.isBlocked());
                list.add(item);
            }
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(list));
        }
    }

    private class SummaryHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            MapStatistics stats = mapReportService.statistics();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("locations", stats.getLocations());
            data.put("roads", stats.getRoads());
            data.put("blockedRoads", stats.getBlockedRoads());
            data.put("activeClosures", roadClosureService.listClosures().size());
            data.put("totalDispatches", dispatchService.history().size());
            data.put("medicalCentreId", configuration.medicalCentreId());
            data.put("mapName", configuration.mapName());
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(data));
        }
    }

    private class RouteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpExchangeUtils.sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String body = HttpExchangeUtils.readRequestBody(exchange);
            Map<String, String> req = HttpJsonUtils.parseSimpleJson(body);
            String from = req.get("from");
            String to = req.get("to");
            boolean dfs = "dfs".equalsIgnoreCase(req.get("algorithm"));

            if (from == null || to == null || from.trim().isEmpty() || to.trim().isEmpty()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"Start and destination locations are required.\"}");
                return;
            }

            try {
                Route route = routeService.find(new RouteRequest(from, to), dfs);
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("found", true);
                res.put("from", from.toUpperCase());
                res.put("to", to.toUpperCase());
                res.put("algorithm", dfs ? "DFS" : "BFS");
                res.put("path", route.getLocationIds());
                res.put("roadSegments", route.getRoadSegmentCount());
                res.put("travelTimeMinutes", route.getRoadSegmentCount() * 2);
                res.put("formatted", new RouteFormatter().format(route, map));
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            } catch (Exception e) {
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("found", false);
                res.put("from", from.toUpperCase());
                res.put("to", to.toUpperCase());
                res.put("error", e.getMessage());
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            }
        }
    }

    private class ClosuresHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            List<Map<String, Object>> list = new ArrayList<>();
            for (RoadClosure closure : roadClosureService.listClosures()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("roadId", closure.getRoadId());
                item.put("reason", closure.getReason());
                item.put("reportedAt", closure.getReportedAt().toString());
                list.add(item);
            }
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(list));
        }
    }

    private class CloseRoadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpExchangeUtils.sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String body = HttpExchangeUtils.readRequestBody(exchange);
            Map<String, String> req = HttpJsonUtils.parseSimpleJson(body);
            String roadId = req.get("roadId");
            String reason = req.getOrDefault("reason", "Reported obstacle / safety closure");

            if (roadId == null || roadId.trim().isEmpty()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"roadId is required.\"}");
                return;
            }

            try {
                roadClosureService.close(roadId.trim(), reason);
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("success", true);
                res.put("roadId", roadId.toUpperCase());
                res.put("blocked", true);
                res.put("reason", reason);
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            } catch (Exception e) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"" + HttpJsonUtils.escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private class ReopenRoadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpExchangeUtils.sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String body = HttpExchangeUtils.readRequestBody(exchange);
            Map<String, String> req = HttpJsonUtils.parseSimpleJson(body);
            String roadId = req.get("roadId");

            if (roadId == null || roadId.trim().isEmpty()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"roadId is required.\"}");
                return;
            }

            try {
                roadClosureService.reopen(roadId.trim());
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("success", true);
                res.put("roadId", roadId.toUpperCase());
                res.put("blocked", false);
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            } catch (Exception e) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"" + HttpJsonUtils.escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private class DispatchHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                HttpExchangeUtils.sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String body = HttpExchangeUtils.readRequestBody(exchange);
            Map<String, String> req = HttpJsonUtils.parseSimpleJson(body);
            String locationId = req.get("locationId");
            String description = req.getOrDefault("description", "Medical Emergency");
            String prioStr = req.getOrDefault("priority", "CRITICAL").toUpperCase();
            Priority priority;
            try {
                priority = Priority.valueOf(prioStr);
            } catch (IllegalArgumentException e) {
                priority = Priority.CRITICAL;
            }

            if (locationId == null || locationId.trim().isEmpty()) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"locationId is required.\"}");
                return;
            }

            try {
                DispatchReceipt receipt = dispatchService.dispatch(locationId.trim(), description, priority);
                DispatchRecord record = receipt.getRecord();
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("success", true);
                res.put("id", record.getId());
                res.put("status", record.getStatus().name());
                res.put("vehicle", record.getVehicle().getVehicleType() + " " + record.getVehicle().getVehicleId());
                res.put("priority", priority.name());
                res.put("incidentLocation", locationId.toUpperCase());
                res.put("destination", configuration.medicalCentreId());
                res.put("description", description);
                res.put("path", record.getRoute().getLocationIds());
                res.put("segments", record.getRoute().getRoadSegmentCount());
                res.put("etaMinutes", record.getEta().getEstimatedMinutes());
                res.put("etaString", record.getEta().toString());
                HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(res));
            } catch (Exception e) {
                HttpExchangeUtils.sendJsonResponse(exchange, 400, "{\"error\":\"" + HttpJsonUtils.escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private class DispatchesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (HttpExchangeUtils.handleCors(exchange)) return;
            List<Map<String, Object>> list = new ArrayList<>();
            for (DispatchRecord record : dispatchService.history()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", record.getId());
                item.put("status", record.getStatus().name());
                item.put("vehicle", record.getVehicle().getVehicleType() + " " + record.getVehicle().getVehicleId());
                item.put("incidentId", record.getIncident().getId());
                item.put("locationId", record.getIncident().getLocationId());
                item.put("description", record.getIncident().getDescription());
                item.put("priority", record.getIncident().getPriority().name());
                item.put("path", record.getRoute().getLocationIds());
                item.put("etaMinutes", record.getEta().getEstimatedMinutes());
                item.put("reportedAt", record.getIncident().getReportedAt().toString());
                list.add(item);
            }
            HttpExchangeUtils.sendJsonResponse(exchange, 200, HttpJsonUtils.toJson(list));
        }
    }
}
