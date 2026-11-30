package networking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import networking.client.ApiClient;
import networking.server.Server;

class ServerTest {

    @Test
    void clientReachesServer() throws Exception {
        // Port 0 picks any free port, so the test never clashes with a running server.
        Server server = new Server(0);
        server.start();
        ApiClient api = new ApiClient("localhost:" + server.port());

        assertEquals("ok", api.get("/api/health").get("status").getAsString());
        server.stop();
    }

    @Test
    void unknownAddressReturnsError() throws Exception {
        Server server = new Server(0);
        server.start();
        ApiClient api = new ApiClient("localhost:" + server.port());

        Exception error = assertThrows(Exception.class, () -> api.get("/api/nothing"));
        assertEquals("Not found", error.getMessage());
        server.stop();
    }

    @Test
    void stoppedServerGivesClearError() throws Exception {
        Server server = new Server(0);
        server.start();
        ApiClient api = new ApiClient("localhost:" + server.port());
        server.stop();

        Exception error = assertThrows(Exception.class, () -> api.get("/api/health"));
        assertEquals("Can't reach the server at localhost:" + server.port() + ". Is it running?", error.getMessage());
    }
}
