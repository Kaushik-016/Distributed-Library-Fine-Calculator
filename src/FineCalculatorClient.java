import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Scanner;

/**
 * Distributed Library Fine Calculator — Client
 *
 * Communicates with FineCalculatorServer purely over HTTP using
 * java.net.HttpURLConnection — no third-party HTTP or JSON libraries.
 */
public class FineCalculatorClient {

    private static final String SERVER_URL = "http://localhost:8080";

    public static void main(String[] args) throws IOException {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Library Catalog ===");
        System.out.println(sendGet("/books"));

        System.out.print("Enter Book ID: ");
        String bookId = scanner.nextLine().trim();

        System.out.print("Enter Return Date (YYYY-MM-DD): ");
        String returnDate = scanner.nextLine().trim();

        String endpoint = "/calculateFine?bookId=" + bookId + "&returnDate=" + returnDate;

        System.out.println("\n=== Fine Calculation Result ===");
        System.out.println(sendGet(endpoint));
    }

    private static String sendGet(String path) throws IOException {
        URL url = URI.create(SERVER_URL + path).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        int status = conn.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                status < 400 ? conn.getInputStream() : conn.getErrorStream()));

        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line).append("\n");
        }
        reader.close();
        conn.disconnect();

        return response.toString();
    }
}
