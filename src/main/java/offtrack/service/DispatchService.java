package offtrack.service;

import offtrack.db.OffTrackDatabase;
import offtrack.exception.DispatchException;
import offtrack.model.*;
import offtrack.repository.*;

public final class DispatchService {
    private final MapService maps;
    private final RouteService routes;
    private final DispatchRepository dispatches = new DispatchRepository();
    private final IncidentRepository incidents;
    private final DispatchIdGenerator ids = new DispatchIdGenerator();
    private final ETAEstimator eta = new ETAEstimator();
    private final String medicalCentreId;
    private OffTrackDatabase database;

    public DispatchService(MapService maps, RouteService routes, String medicalCentreId, IncidentRepository incidents) {
        this.maps = maps; this.routes = routes; this.medicalCentreId = medicalCentreId; this.incidents = incidents;
    }

    public void attachDatabase(OffTrackDatabase database) {
        this.database = database;
        if (database != null && database.isConnected()) {
            for (DispatchRecord record : database.loadDispatches()) {
                incidents.save(record.getIncident().getId(), record.getIncident());
                dispatches.save(record.getId(), record);
            }
            ids.syncSequences(database.nextDispatchSequence(), database.nextIncidentSequence());
        }
    }

    public synchronized DispatchReceipt dispatch(String locationId, String description, Priority priority) {
        maps.requireLocation(locationId); maps.requireLocation(medicalCentreId);
        Incident incident = new Incident(ids.nextIncident(), locationId, description, priority);
        try {
            Route route = routes.shortest(locationId, medicalCentreId);
            DispatchRecord record = new DispatchRecord(ids.next(), incident, new Ambulance("AMB-01"), route, eta.estimate(route));
            incidents.save(incident.getId(), incident); dispatches.save(record.getId(), record);
            if (database != null && database.isConnected()) database.saveDispatch(record);
            startTripTrackerThread(record);
            return new DispatchReceipt(record);
        } catch (RuntimeException exception) {
            if (exception instanceof DispatchException) throw exception;
            throw new DispatchException("Could not dispatch: " + exception.getMessage());
        }
    }

    /**
     * Spawns a background daemon Thread to simulate ambulance transit and mark the dispatch COMPLETED.
     */
    private void startTripTrackerThread(DispatchRecord record) {
        Thread tracker = new Thread(() -> {
            long delayMs = Math.max(3000L, record.getEta().getEstimatedMinutes() * 1500L);
            try {
                Thread.sleep(delayMs);
                record.complete();
                if (database != null && database.isConnected()) {
                    database.markDispatchCompleted(record.getId());
                }
                System.out.println("[THREAD:" + Thread.currentThread().getName() + "] "
                        + record.getVehicle().getVehicleId() + " arrived; " + record.getId() + " marked COMPLETED.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "ambulance-tracker-" + record.getId());
        tracker.setDaemon(true);
        tracker.start();
    }
    public java.util.Collection<DispatchRecord> history() { return dispatches.findAll(); }
}
