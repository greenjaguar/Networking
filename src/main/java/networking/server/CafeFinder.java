// CafeFinder.java - Uses Google Maps data to find nearby coffee shops and rank them by distance and quality.
package networking.server;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class CafeFinder {

    private final HttpClient http = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final String apiKey;

    public CafeFinder(String apiKey) {
        this.apiKey = apiKey;
    }

    // Up to three cafes inside both people's travel radius, best first
    public List<Map<String, Object>> recommend(Map<String, Object> student, Map<String, Object> pro) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            throw new Exception("no Google API key is set");
        }

        double[] s = locate(student);
        double[] p = locate(pro);
        double sRadius = ((Number) student.get("radius")).doubleValue();
        double pRadius = ((Number) pro.get("radius")).doubleValue();
        // Any cafe that works has to be inside the smaller travel circle, so only search that one
        List<Map<String, Object>> cafes = sRadius <= pRadius ? search(s, sRadius) : search(p, pRadius);

        List<Map<String, Object>> ranked = new ArrayList<>();
        for (Map<String, Object> cafe : cafes) {
            double[] spot = (double[]) cafe.remove("location");
            double sMiles = miles(s, spot);
            double pMiles = miles(p, spot);
            if (sMiles > sRadius || pMiles > pRadius) {
                continue;
            }

            // Score = 50% student convenience + 20% professional convenience + 30% quality (each 0 to 1)
            double rating = (double) cafe.get("rating");
            int reviews = (int) cafe.get("reviews");
            double quality = 0.8 * (rating / 5) + 0.2 * Math.min(reviews, 500) / 500.0;
            double score = 0.5 * (1 - sMiles / sRadius) + 0.2 * (1 - pMiles / pRadius) + 0.3 * quality;
            cafe.put("student_miles", Math.round(sMiles * 100) / 100.0);
            cafe.put("professional_miles", Math.round(pMiles * 100) / 100.0);
            cafe.put("score", score);
            ranked.add(cafe);
        }

        ranked.sort((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")));
        return ranked.subList(0, Math.min(3, ranked.size()));
    }

    // Approximate center of a person's neighborhood (never an exact address)
    private double[] locate(Map<String, Object> person) throws Exception {
        String place = person.get("neighborhood") + ", " + person.get("city");
        JsonObject reply = send(HttpRequest.newBuilder(URI.create("https://maps.googleapis.com/maps/api/geocode/json"
                + "?address=" + URLEncoder.encode(place, StandardCharsets.UTF_8) + "&key=" + apiKey)));
        if (!reply.get("status").getAsString().equals("OK")) {
            throw new Exception("Google couldn't find " + place + ": " + reply.get("status").getAsString());
        }
        JsonObject loc = reply.getAsJsonArray("results").get(0).getAsJsonObject()
                .getAsJsonObject("geometry").getAsJsonObject("location");
        return new double[] {loc.get("lat").getAsDouble(), loc.get("lng").getAsDouble()};
    }

    // Cafes and coffee shops within a circle, from Google Places
    private List<Map<String, Object>> search(double[] center, double radiusMiles) throws Exception {
        // Locale.ROOT keeps decimals as "." on every computer; Google's max radius is 50 km
        String body = String.format(Locale.ROOT, """
                {"includedPrimaryTypes": ["cafe", "coffee_shop"], "maxResultCount": 20,
                 "locationRestriction": {"circle": {"center": {"latitude": %f, "longitude": %f}, "radius": %f}}}""",
                center[0], center[1], Math.min(50_000, radiusMiles * 1609.34));
        JsonObject reply = send(HttpRequest.newBuilder(URI.create("https://places.googleapis.com/v1/places:searchNearby"))
                .header("Content-Type", "application/json")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask",
                        "places.displayName,places.formattedAddress,places.location,places.rating,places.userRatingCount")
                .POST(HttpRequest.BodyPublishers.ofString(body)));

        List<Map<String, Object>> cafes = new ArrayList<>();
        if (!reply.has("places")) {
            return cafes;
        }
        for (JsonElement element : reply.getAsJsonArray("places")) {
            JsonObject place = element.getAsJsonObject();
            JsonObject loc = place.getAsJsonObject("location");
            Map<String, Object> cafe = new HashMap<>();
            cafe.put("name", place.getAsJsonObject("displayName").get("text").getAsString());
            cafe.put("address", place.get("formattedAddress").getAsString());
            cafe.put("location", new double[] {loc.get("latitude").getAsDouble(), loc.get("longitude").getAsDouble()});
            cafe.put("rating", place.has("rating") ? place.get("rating").getAsDouble() : 3.5);
            cafe.put("reviews", place.has("userRatingCount") ? place.get("userRatingCount").getAsInt() : 0);
            cafes.add(cafe);
        }
        return cafes;
    }

    private JsonObject send(HttpRequest.Builder request) throws Exception {
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new Exception("Google returned HTTP " + response.statusCode());
        }
        return gson.fromJson(response.body(), JsonObject.class);
    }

    // Straight-line distance in miles, not walking or driving distance
    private static double miles(double[] a, double[] b) {
        double dLat = Math.toRadians(b[0] - a[0]);
        double dLng = Math.toRadians(b[1] - a[1]);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a[0])) * Math.cos(Math.toRadians(b[0])) * Math.pow(Math.sin(dLng / 2), 2);
        return 3958.8 * 2 * Math.asin(Math.sqrt(h));
    }
}
