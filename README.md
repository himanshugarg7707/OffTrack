# OffTrack: Emergency Route Navigation & Web Dashboard

OffTrack is an interactive Java project for campus emergency route finding and ambulance dispatch. It features both a modular Java console application and a modern, high-performance web dashboard that connects directly to the Java backend via a built-in REST API server.

---

## Quick Start & Running

Requires Java JDK 8 or newer. From the repository root:

### 1. Compile the Java Project

```sh
javac -d out $(find src/main/java -name '*.java')
```

### 2. Launching the Application

#### Option A: Launch with Modern Web Frontend (Recommended)

Start the built-in Java HTTP server:

```sh
java -cp out offtrack.server.HttpApiServer
```
*Or using the flag:*
```sh
java -cp out offtrack.Main --web
```

Then open your browser at **`http://localhost:8080/`**.

#### Option B: Launch Terminal Console

```sh
java -cp out offtrack.Main
```
*(You can also start the web server from the console menu anytime by choosing option `11`!)*

#### Option C: Standalone Web Mode

You can also directly open `web/index.html` in any browser or with VS Code Live Server. The frontend features an intelligent dual-mode engine: it automatically connects to the Java backend on `localhost:8080` when running, and gracefully provides interactive client simulation when offline.

---

## Web Frontend Features

- **Prototype sign-in and session navigation**:
  - Sign in before opening the dashboard and sign out to return to the landing page. Demo-only session state is stored in the current browser tab; it does not authenticate users on the Java server.
- **Interactive Campus Map (Leaflet and OpenStreetMap)**:
  - Pannable OpenStreetMap basemap with separate campus destinations for the named blocks, Pie Girls Hostel, Library, Park, Hall, Square 1 Food Court, Main Gate, and Neelam Hospital. Demo pins and graph links are approximate.
  - Manage road closures from the Roads panel; map links show current open or closed status.
  - Select a map pin or choose a named place from the route and dispatch forms.
  - Neelam Hospital route node: marked for emergency dispatch at Neelam Hospital (`F`).
- **Vehicle Simulation (Ambulance Animation 🚑)**:
  - Smooth animation of the emergency vehicle following the selected graph path node-by-node.
- **Pathfinding Engine (BFS vs DFS)**:
  - Toggle between Breadth-First Search (fewest road segments) and Depth-First Search (alternate exploratory route).
  - Computed routes are highlighted on the map and summarized in the Route Finder panel.
- **Emergency Ambulance Dispatch System**:
  - Dispatch emergency ambulances with priority ratings (`CRITICAL`, `HIGH`, `NORMAL`).
  - Generates tracking receipts (`DSP-X`), estimated time of arrival (ETA), and dispatches vehicle `AMB-01`.
- **Road Management & Live Closures**:
  - Real-time road status table with one-click Close and Reopen controls.
  - Active road closures log.
- **Campus Analytics & Location Directory**:
  - Real-time KPI summary counters (Locations, Active Roads, Closures, Dispatches).
  - Searchable campus location directory and full dispatch history log.

---

## Package Architecture

```text
src/main/java/offtrack/
├── Main.java               # Application launcher (console or --web)
├── exception/             # Domain and storage exceptions
├── model/                 # Map, route, incident, vehicle, and dispatch models
├── repository/            # Generic repositories and in-memory collections
├── server/                # Embedded Java HTTP REST API & static file server
│   └── HttpApiServer.java
├── service/               # BFS/DFS routing, dispatch, closures, reporting
├── ui/                    # Terminal console menu and input
└── util/                  # Sample map loader, validation, file persistence

web/                       # Modern Web Frontend
├── index.html             # Semantic HTML5 dashboard
├── styles.css             # Glassmorphism, emergency dark theme & responsive styles
└── app.js                 # Frontend application & interactive SVG controller

data/                      # Persisted road closure records
```

---

## Modern Web Guidance Compliance

The frontend was built adhering to modern web development standards:
- **Semantic HTML5 & Accessibility**: Landmark regions (`<header>`, `<nav>`, `<main>`, `<section>`, `<footer>`), descriptive labels, keyboard accessible regions (`tabindex="0"` on scrollable wrappers), and single `<h1>` hierarchy.
- **Native Modal Dialogs**: Standard `<dialog>` element with `.showModal()`, `method="dialog"`, and `::backdrop` styling.
- **Responsive Container Queries**: Data tables adapt between wide desktop layouts and mobile card views using modern `@container` queries and sticky headers.

---

## Team Work Division & Linked Data Flow (4 Partners — 19 Files Each)

All **76 project files** (excluding `README.md` and `.gitignore`) are divided equally into **19 files per partner**, where each partner owns a complete functional module and its end-to-end data flow.

### 1. Himanshu — Database Persistence, JDBC, Console & Login UI (19 Files)
- **Owned Task:** MySQL JDBC setup, schema & seed bootstrapping, user authentication DAO, closure/dispatch persistence, console menu driver, and login portal UI.
- **Files (19):**
  - `lib/mysql-connector-j-8.4.0.jar`
  - `sql/schema.sql`, `sql/seed.sql`
  - `src/main/java/offtrack/db/DatabaseConfig.java`, `DatabaseSeeder.java`, `DatabaseAuthDao.java`, `OffTrackDatabase.java`
  - `src/main/java/offtrack/util/ClosureFileStore.java`, `OffTrackConfiguration.java`
  - `src/main/java/offtrack/repository/Repository.java`, `InMemoryRepository.java`, `RoadClosureRepository.java`
  - `src/main/java/offtrack/exception/StorageException.java`, `DuplicateRecordException.java`
  - `src/main/java/offtrack/ui/OffTrackConsole.java`, `ConsoleInput.java`, `ConsoleMenu.java`
  - `web/index.html`, `web/login.css`
- **Full Linked Data Flow:**
  1. `web/index.html` + `web/login.css` render the sign-in form and pass credentials (`email`, `password`) to `web/login.js` → `POST /api/login` in `HttpApiServer`.
  2. `HttpApiServer` calls `OffTrackDatabase.authenticateUser()` → `DatabaseAuthDao.authenticateUser()` → `DatabaseConfig.getConnection()` (via `lib/mysql-connector-j-8.4.0.jar`) to query `users` created by `DatabaseSeeder` / `sql/schema.sql` & `sql/seed.sql`.
  3. On startup, `OffTrackDatabase.initialize()` connects via `DatabaseConfig.getServerConnection()`, creates `offtrack_db`, runs `DatabaseSeeder.createTables()` and `DatabaseSeeder.seedDefaultData()`, and loads/saves `road_closures` and `dispatch_records` (with `ClosureFileStore` + `RoadClosureRepository` as file/in-memory fallback).
  4. `OffTrackConsole` (`ConsoleMenu` + `ConsoleInput`) reads `OffTrackConfiguration` and drives the same services in CLI mode.

---

### 2. Alankrit — Campus Graph Models, Map Loader & Session Security (19 Files)
- **Owned Task:** Core campus graph entities, location/road repositories, Chitkara University coordinate & road network loader, input validation, and browser session authentication flow.
- **Files (19):**
  - `src/main/java/offtrack/Main.java`
  - `src/main/java/offtrack/model/CityMap.java`, `Location.java`, `LocationType.java`, `Road.java`, `RoadClosure.java`, `Route.java`, `PathNode.java`, `MapStatistics.java`, `RouteRequest.java`, `RouteSummary.java`
  - `src/main/java/offtrack/repository/LocationRepository.java`, `RoadRepository.java`
  - `src/main/java/offtrack/util/MapLoader.java`, `InputValidator.java`
  - `src/main/java/offtrack/exception/LocationNotFoundException.java`, `RoadNotFoundException.java`
  - `web/login.js`, `web/dashboard-session.js`
- **Full Linked Data Flow:**
  1. `Main.java` launches either `HttpApiServer` (`--web`) or `OffTrackConsole`.
  2. `MapLoader.loadCampusSample()` constructs `CityMap` populated with `Location` nodes (`A`–`Y`, typed by `LocationType`) and `Road` edges (`R1`–`R30`) stored in `LocationRepository` and `RoadRepository`.
  3. Incoming IDs are checked by `InputValidator` (throwing `LocationNotFoundException` or `RoadNotFoundException` if missing); route computations produce `Route`, `PathNode`, `RouteSummary`, and `MapStatistics`.
  4. On the frontend, `web/login.js` posts credentials to `/api/login`, saves the authenticated user into `sessionStorage` (`offtrackDemoSession`), redirects to `web/dashboard.html`, and `web/dashboard-session.js` guards dashboard access and handles sign-out.

---

### 3. Diya — Pathfinding Engine (BFS/DFS), Road Closures & Dashboard Layout (19 Files)
- **Owned Task:** Shortest-path and exploratory graph search (`BFS`/`DFS`), live road closure toggling, ETA/route reporting, vehicle models, and the Dashboard HTML + campus map dataset.
- **Files (19):**
  - `src/main/java/offtrack/service/RouteStrategy.java`, `BFSRouteFinder.java`, `DFSRouteFinder.java`, `RouteService.java`, `RouteFormatter.java`, `RouteReportService.java`, `ETAEstimator.java`, `MapService.java`, `MapReportService.java`, `RoadClosureService.java`
  - `src/main/java/offtrack/model/TravelTime.java`, `TrafficEstimate.java`, `Ambulance.java`, `EmergencyVehicle.java`
  - `src/main/java/offtrack/exception/OffTrackException.java`, `NoRouteException.java`, `InvalidInputException.java`
  - `web/campus-data.js`, `web/dashboard.html`
- **Full Linked Data Flow:**
  1. `MapService` wraps `CityMap` to serve locations, roads, and `MapReportService` statistics; `RoadClosureService` blocks/reopens `Road` edges and syncs state to both `ClosureFileStore` and `OffTrackDatabase`.
  2. `RouteService` delegates to `RouteStrategy` implementations (`BFSRouteFinder` for shortest open path, `DFSRouteFinder` for alternate path) skipping blocked roads, throwing `NoRouteException` if unreachable.
  3. `ETAEstimator` computes `TravelTime` / `TrafficEstimate` for `Ambulance` (`EmergencyVehicle`), and `RouteFormatter` / `RouteReportService` format the path output.
  4. `web/dashboard.html` renders the cockpit layout and loads `web/campus-data.js` (`OFFTRACK_CAMPUS_LOCATIONS`, `OFFTRACK_CAMPUS_ROADS`) as the client map dataset.

---

### 4. Yuvraj — Emergency Dispatch, REST API Server & Interactive Map UI (19 Files)
- **Owned Task:** Ambulance dispatch workflow, incident priority tracking, embedded Java HTTP REST API server, JSON/CORS/static utilities, and the interactive Leaflet map & dashboard controller.
- **Files (19):**
  - `src/main/java/offtrack/model/Incident.java`, `IncidentPriorityComparator.java`, `Priority.java`, `DispatchRecord.java`, `DispatchReceipt.java`, `DispatchStatus.java`
  - `src/main/java/offtrack/repository/DispatchRepository.java`, `IncidentRepository.java`
  - `src/main/java/offtrack/exception/DispatchException.java`, `VehicleNotFoundException.java`
  - `src/main/java/offtrack/service/DispatchService.java`, `DispatchIdGenerator.java`, `DispatchReportFormatter.java`
  - `src/main/java/offtrack/server/HttpApiServer.java`, `HttpExchangeUtils.java`, `HttpJsonUtils.java`, `StaticFileHandler.java`
  - `web/app.js`, `web/styles.css`
- **Full Linked Data Flow:**
  1. `HttpApiServer` uses `StaticFileHandler` to serve `web/*` assets and `HttpExchangeUtils` / `HttpJsonUtils` to handle CORS and JSON across `/api/status`, `/api/login`, `/api/locations`, `/api/roads`, `/api/summary`, `/api/route`, `/api/closures/*`, `/api/dispatch`, and `/api/dispatches`.
  2. `POST /api/dispatch` invokes `DispatchService.dispatch()`, which creates an `Incident` (ordered by `Priority` / `IncidentPriorityComparator`), calls `RouteService.shortest()` to Neelam Hospital (`F`), generates IDs via `DispatchIdGenerator`, stores `DispatchRecord` + `DispatchReceipt` in `IncidentRepository` / `DispatchRepository`, and persists to `OffTrackDatabase` (`DispatchException` on failure).
  3. `web/app.js` + `web/styles.css` render the Leaflet Esri map, draw road/closure overlays from `web/campus-data.js` + `/api/roads`, animate the ambulance marker along computed routes, and update dispatch/closure tables in real time.
