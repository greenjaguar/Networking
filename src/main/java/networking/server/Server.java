package networking.server;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** The Networking server. Clients send HTTP requests and get JSON replies. */
public class Server {

    private static final Gson gson = new Gson();
    private final HttpServer http;

    public Server(int port) throws IOException {
        http = HttpServer.create(new InetSocketAddress(port), 0);
        http.createContext("/api/health", exchange -> sendJson(exchange, 200, Map.of("status", "ok")));
        // Any other address gets a JSON error instead of Java's default HTML page.
        http.createContext("/", exchange -> sendJson(exchange, 404, Map.of("error", "Not found")));
    }

    public void start() {
        http.start();
    }

    public void stop() {
        http.stop(0);
    }

    public int port() {
        return http.getAddress().getPort();
    }

    private static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        new Server(port).start();

        System.out.println("Networking server running on port " + port);
        System.out.println("This computer:   localhost:" + port);
        System.out.println("Other computers: " + networkAddress() + ":" + port);
        System.out.println("Press Ctrl+C to stop.");
    }

    /** This computer's address on the local network, e.g. 192.168.1.20. */
    private static String networkAddress() throws IOException {
        for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            // Skip loopback and VPN tunnels, which other computers can't reach.
            if (!network.isUp() || network.isLoopback() || network.isPointToPoint()) {
                continue;
            }
            for (InetAddress address : Collections.list(network.getInetAddresses())) {
                if (address instanceof Inet4Address) {
                    return address.getHostAddress();
                }
            }
        }
        return "(not connected to a network)";
    }
}
