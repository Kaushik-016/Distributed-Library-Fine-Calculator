import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/**
 * Distributed Library Fine Calculator — Server
 *
 * Exposes two HTTP endpoints using only the JDK's built-in HTTP server
 * (com.sun.net.httpserver), with no third-party frameworks:
 *
 *   GET /books                                  -> full catalog
 *   GET /calculateFine?bookId=X&returnDate=Y     -> fine computation
 *
 * The catalog (the "data source") is loaded from data/library_data.csv
 * at startup and held in memory.
 */
public class FineCalculatorServer {

    private static final double FINE_RATE_PER_DAY = 5.0;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    // bookId -> {title, dueDate}
    private static final Map<String, String[]> library = new HashMap<>();

    public static void main(String[] args) throws IOException {
        loadLibraryData("data/library_data.csv");

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/books", new BooksHandler());
        server.createContext("/calculateFine", new FineHandler());
        server.setExecutor(null); // default single-threaded executor
        server.start();

        System.out.println("Library Fine Calculator server running on http://localhost:8080");
        System.out.println("Loaded " + library.size() + " book records from data source.");
    }

    private static void loadLibraryData(String path) throws IOException {
        for (String line : Files.readAllLines(Paths.get(path))) {
            if (line.isBlank() || line.startsWith("bookId")) continue;
            String[] parts = line.split(",");
            if (parts.length == 3) {
                library.put(parts[0].trim(), new String[]{parts[1].trim(), parts[2].trim()});
            }
        }
    }

    static class BooksHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            StringBuilder body = new StringBuilder("bookId,title,dueDate\n");
            for (Map.Entry<String, String[]> entry : library.entrySet()) {
                body.append(entry.getKey()).append(",")
                    .append(entry.getValue()[0]).append(",")
                    .append(entry.getValue()[1]).append("\n");
            }
            sendResponse(exchange, 200, body.toString());
        }
    }

    static class FineHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
            String bookId = params.get("bookId");
            String returnDateStr = params.get("returnDate");

            if (bookId == null || returnDateStr == null || !library.containsKey(bookId)) {
                sendResponse(exchange, 400, "error=Invalid bookId or missing/invalid returnDate\n");
                return;
            }

            try {
                String title = library.get(bookId)[0];
                LocalDate dueDate = LocalDate.parse(library.get(bookId)[1], DATE_FORMAT);
                LocalDate returnDate = LocalDate.parse(returnDateStr, DATE_FORMAT);

                long daysLate = Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
                double fine = daysLate * FINE_RATE_PER_DAY;

                StringBuilder body = new StringBuilder();
                body.append("bookId=").append(bookId).append("\n");
                body.append("title=").append(title).append("\n");
                body.append("dueDate=").append(dueDate).append("\n");
                body.append("returnDate=").append(returnDate).append("\n");
                body.append("daysLate=").append(daysLate).append("\n");
                body.append("fine=").append(fine).append("\n");

                sendResponse(exchange, 200, body.toString());
            } catch (Exception e) {
                sendResponse(exchange, 400, "error=Malformed date. Use YYYY-MM-DD.\n");
            }
        }
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) map.put(kv[0], kv[1]);
        }
        return map;
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/plain");
        byte[] bytes = response.getBytes();
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
