package offtrack.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Serves static web UI assets from the configured web root directory
 * with basic path-traversal protection and index.html fallback.
 */
public final class StaticFileHandler implements HttpHandler {

    private final Path webRoot;

    public StaticFileHandler(Path webRoot) {
        this.webRoot = webRoot;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpExchangeUtils.handleCors(exchange)) return;
        URI uri = exchange.getRequestURI();
        String pathStr = uri.getPath();
        if (pathStr == null || pathStr.equals("/")) {
            pathStr = "/index.html";
        }

        // Sanitize path against directory traversal
        Path target = webRoot.resolve(pathStr.substring(1)).normalize();
        if (!target.startsWith(webRoot) || !Files.exists(target) || Files.isDirectory(target)) {
            // If not found in web/, try index.html
            target = webRoot.resolve("index.html");
            if (!Files.exists(target)) {
                String err = "<h1>404 Not Found</h1><p>Web UI files not found at: " + webRoot + "</p>";
                byte[] bytes = err.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }
        }

        String contentType = HttpExchangeUtils.probeContentType(target.getFileName().toString());
        byte[] fileBytes = Files.readAllBytes(target);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
        exchange.sendResponseHeaders(200, fileBytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(fileBytes);
        }
    }
}
