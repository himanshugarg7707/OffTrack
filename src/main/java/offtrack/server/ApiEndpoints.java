package offtrack.server;

/**
 * REST API endpoint path constants for HttpApiServer.
 */
public final class ApiEndpoints {
    public static final String LOGIN = "/api/login";
    public static final String STATUS = "/api/status";
    public static final String LOCATIONS = "/api/locations";
    public static final String ROADS = "/api/roads";
    public static final String SUMMARY = "/api/summary";
    public static final String ROUTE = "/api/route";
    public static final String CLOSURES = "/api/closures";
    public static final String CLOSURES_CLOSE = "/api/closures/close";
    public static final String CLOSURES_REOPEN = "/api/closures/reopen";
    public static final String DISPATCH = "/api/dispatch";
    public static final String DISPATCHES = "/api/dispatches";
    public static final String STATIC_ROOT = "/";

    private ApiEndpoints() { }
}
