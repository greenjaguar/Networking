package networking.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

/** Sends requests to the Networking server. Call it from a background thread, never the Swing thread. */
public class ApiClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Gson gson = new Gson();
    private final String address;

    public ApiClient(String address) {
        this.address = address;
    }

    /** Sends a GET request and returns the JSON reply, or throws an exception with a readable message. */
    public JsonObject get(String path) throws Exception {
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://" + address + path))
                    .timeout(Duration.ofSeconds(8))
                    .build();
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new Exception("Can't reach the server at " + address + ". Is it running?");
        }

        JsonObject body;
        try {
            body = gson.fromJson(response.body(), JsonObject.class);
        } catch (JsonParseException e) {
            throw new Exception(address + " is not a Networking server.");
        }
        if (response.statusCode() != 200) {
            throw new Exception(body.get("error").getAsString());
        }
        return body;
    }
}
