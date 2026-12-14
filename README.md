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

---

## Rubric-Aligned Evaluation & Viva Guide (25 Marks)

### A. Final Project Implementation (15 Marks) & B. Project Demonstration / Viva (10 Marks)

| Partner | Functional Completeness & Integration (7M) | Reliability, Validation & Exceptions (4M) | GitHub, Docs & Modularity (4M) | Viva Demo, Java Concepts & Debugging Decisions (10M) |
| :--- | :--- | :--- | :--- | :--- |
| **Himanshu** | MySQL JDBC bootstrap (`OffTrackDatabase`, `DatabaseSeeder`), `DatabaseAuthDao`, `ClosureFileStore`, `OffTrackConsole`, `web/index.html`, `web/login.css` | Try-with-resources on JDBC, SQL transactions (`commit`/`rollback`), `StorageException`, `DuplicateRecordException`, graceful in-memory fallback | 3 spaced commits on `Himanshu` merged to `main`; `sql/schema.sql`, `sql/seed.sql`, JDBC setup docs | **Demo:** Live MySQL login (`dispatcher@chitkara.edu.in`) & CLI mode.<br>**Concepts:** JDBC, File I/O, Generics (`Repository<K, V>`), `LinkedHashMap`.<br>**Fix:** MySQL classpath (`out:lib/mysql-connector-j-8.4.0.jar`) & modularizing `DatabaseSeeder`/`DatabaseAuthDao`. |
| **Alankrit** | `Main`, `CityMap`, `Location`, `Road`, `Route`, `MapLoader`, `LocationRepository`, `RoadRepository`, `web/login.js`, `web/dashboard-session.js` | `InputValidator` range/empty checks, duplicate/self-loop/cycle guards in `CityMap`/`Road`/`Route`, `LocationNotFoundException`, `RoadNotFoundException` | 3 spaced commits on `Alankrit` merged to `main`; graph model & session flow docs | **Demo:** `Main --web` startup, sessionStorage redirect & location directory.<br>**Concepts:** OOP/Enums (`LocationType`), Collections, Streams (`CityMap.blockedRoadCount()`).<br>**Fix:** Adding `http://localhost:8080/api/login` fallback in `login.js`. |
| **Diya** | `BFSRouteFinder`, `DFSRouteFinder`, `RouteStrategy`, `RouteService`, `RoadClosureService`, `MapService`, `ETAEstimator`, `web/dashboard.html`, `web/campus-data.js` | `OffTrackException` hierarchy, `NoRouteException` on disconnected paths, `InvalidInputException`, loop-free waypoint checks | 3 spaced commits on `Diya` merged to `main`; extracted `web/campus-data.js` | **Demo:** BFS vs DFS route comparison, closing a road & live rerouting.<br>**Concepts:** Strategy Pattern (`RouteStrategy`), Inheritance (`Ambulance extends EmergencyVehicle`), `Queue`/`Stack`, Lambdas/Streams (`MapService`, `RouteFormatter`).<br>**Fix:** Syncing closures across memory, file store, and MySQL. |
| **Yuvraj** | `DispatchService`, `DispatchIdGenerator`, `Incident`, `DispatchRecord`, `HttpApiServer`, `StaticFileHandler`, `web/app.js`, `web/styles.css` | CORS headers (`HttpExchangeUtils`), path-traversal guard (`StaticFileHandler`), HTTP `400`/`401`/`405`/`500`/`503` handling, `DispatchException` | 3 spaced commits on `Yuvraj` merged to `main`; extracted `HttpExchangeUtils`, `HttpJsonUtils`, `StaticFileHandler` | **Demo:** Ambulance dispatch to Neelam Hospital (`F`), animated route & dispatch log.<br>**Concepts:** Concurrency (`Executors.newCachedThreadPool()`, `AtomicInteger`), `IncidentPriorityComparator`, `HttpServer`.<br>**Fix:** Switching Leaflet tiles from OSM/CARTO (`403`/API key errors) to Esri World Street Map. |

---

## Core Java Concepts & Design Decisions

- **OOP & Design Patterns:** `RouteStrategy` interface (`BFSRouteFinder`, `DFSRouteFinder`) decouples pathfinding algorithms from `RouteService`; `Ambulance extends EmergencyVehicle`; `Repository<K, V>` implemented by `InMemoryRepository<K, V>`.
- **Collections & Generics:** `HashMap` / `LinkedHashMap` for graph adjacency and JSON payloads, `ArrayDeque` for BFS, `List` / `Set` for DFS and route steps, and `IncidentPriorityComparator` for priority sorting.
- **Concurrency:** `HttpApiServer` handles concurrent HTTP requests using `Executors.newCachedThreadPool()`, and `DispatchIdGenerator` uses `AtomicInteger` for thread-safe ID generation (`INC-X`, `DSP-X`).
- **Lambdas & Streams:** Used in `CityMap.blockedRoadCount()`, `MapService` (sorting/filtering locations), `RoadClosureService.listOpenRoads()`, `MapReportService`, `RouteFormatter`, and `OffTrackConsole`.
- **Exception Handling:** Custom `OffTrackException` (`RuntimeException`) hierarchy (`LocationNotFoundException`, `RoadNotFoundException`, `NoRouteException`, `DispatchException`, `InvalidInputException`, `StorageException`, `DuplicateRecordException`, `VehicleNotFoundException`) cleanly separates domain errors from HTTP/console presentation.
- **JDBC & File Persistence:** `OffTrackDatabase` persists users, locations, roads, closures, incidents, and dispatches in MySQL 8+ while falling back to `ClosureFileStore` (`data/closures.txt`) and in-memory repositories if MySQL is not running.

---

## Verification & Known Limitations

- **Build & Runtime Verification:** Compiled cleanly with `javac -cp "lib/mysql-connector-j-8.4.0.jar" -d out $(find src/main/java -name '*.java')`; verified `GET /api/status` (`200 OK`, `"databaseConnected":true`) and `POST /api/login` (`200 OK`, `"authenticated":true`) against MySQL `offtrack_db`.
- **Limitations:** Campus coordinates and road segments are illustrative demo data around Chitkara University; demo credentials are seeded in plaintext for local academic demonstration; client-side offline simulation is a fallback when the Java backend is stopped.
