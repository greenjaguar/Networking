// ApiClient.java - Sends requests from the Swing interface to the server and handles responses.
package networking.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.SwingWorker;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class ApiClient {

    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final String address;
    private String token; // set after logging in, sent with every request so the server knows who we are

    public ApiClient(String address) {
        this.address = address;
    }

    public void setToken(String token) {
        this.token = token;
    }

    // Sends a request to the server; errors come back as exceptions with a readable message
    public JsonObject post(String path, JsonObject body) throws Exception {
        HttpResponse<String> response;
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://" + address + path))
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)));
            if (token != null) {
                request.header("Authorization", token);
            }
            response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new Exception("Can't reach the server at " + address + ". Is it running?");
        }
        JsonObject reply;
        try {
            reply = gson.fromJson(response.body(), JsonObject.class);
        } catch (RuntimeException e) {
            reply = null;
        }
        if (reply == null) {
            throw new Exception("Unexpected reply from " + address + ". Is it the Networking server?");
        }
        if (response.statusCode() != 200) {
            throw new Exception(text(reply, "error"));
        }
        return reply;
    }

    // Runs post() in the background so the window doesn't freeze, then calls onSuccess
    public void call(String path, JsonObject body, JLabel status, Consumer<JsonObject> onSuccess) {
        status.setText("Working...");
        new SwingWorker<JsonObject, Void>() {
            protected JsonObject doInBackground() throws Exception {
                return post(path, body);
            }

            protected void done() {
                try {
                    JsonObject reply = get();
                    status.setText(" ");
                    onSuccess.accept(reply);
                } catch (Exception e) {
                    status.setText(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
                }
            }
        }.execute();
    }

    // Missing or null values come back as ""
    public static String text(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : "";
    }
}
