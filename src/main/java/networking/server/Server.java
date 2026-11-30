// Server.java - Handles client requests, user accounts, profiles, availability and meeting actions.
package networking.server;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Reader;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class Server {

    private static final Gson gson = new Gson();
    private static final DateTimeFormatter MINUTES = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HttpServer http;
    private final Database db;
    private final CafeFinder cafeFinder;
    private final Map<String, Long> sessions = new HashMap<>(); // login token -> user id

    public Server(int port, String dbFile, String googleKey) throws Exception {
        db = new Database(dbFile);
        cafeFinder = new CafeFinder(googleKey);
        http = HttpServer.create(new InetSocketAddress(port), 0);
        // Requests are handled one at a time, so two students can't book the same slot at once
        http.createContext("/", this::handle);
    }

    public void start() {
        http.start();
    }

    public void stop() {
        http.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        int status = 200;
        Object reply;
        try {
            String json = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            JsonObject body = json.isBlank() ? new JsonObject() : gson.fromJson(json, JsonObject.class);
            reply = route(exchange.getRequestURI().getPath(), body,
                    exchange.getRequestHeaders().getFirst("Authorization"));
        } catch (ApiError e) {
            status = 400;
            reply = Map.of("error", e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            status = 500;
            reply = Map.of("error", "Server error. Please try again.");
        }

        byte[] bytes = gson.toJson(reply).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private Object route(String path, JsonObject body, String token) {
        return switch (path) {
            case "/api/health" -> Map.of("status", "ok");
            case "/api/register" -> register(body);
            case "/api/login" -> login(body);
            case "/api/profile" -> profile(user(token));
            case "/api/profile/save" -> saveProfile(user(token), body);
            case "/api/available-now" -> setAvailableNow(user(token), body);
            case "/api/slots" -> slots(user(token));
            case "/api/slots/add" -> addSlot(user(token), body);
            case "/api/slots/delete" -> deleteSlot(user(token), body);
            case "/api/search" -> search(user(token), body);
            case "/api/meetings" -> meetings(user(token));
            case "/api/meetings/request" -> requestMeeting(user(token), body);
            case "/api/meetings/respond" -> respond(user(token), body);
            case "/api/meetings/cancel" -> cancel(user(token), body);
            case "/api/meetings/approve" -> approve(user(token), body);
            case "/api/meetings/propose" -> propose(user(token), body);
            default -> throw new ApiError("Not found");
        };
    }

    // Accounts

    private Object register(JsonObject body) {
        String username = text(body, "username");
        String role = text(body, "role");
        check(!username.isEmpty() && !text(body, "password").isEmpty(), "Enter a username and password.");
        check(!text(body, "full_name").isEmpty(), "Enter your full name.");
        check(db.queryOne("SELECT id FROM users WHERE username = ?", username) == null, "That username is taken.");

        long id = db.insert("INSERT INTO users (username, password, role) VALUES (?, ?, ?)",
                username, text(body, "password"), role);
        // Full name is set once here and can't be changed later
        db.update("INSERT INTO profiles (user_id, full_name, radius) VALUES (?, ?, ?)",
                id, text(body, "full_name"), role.equals("Student") ? 2 : 5);
        return startSession(id);
    }

    private Object login(JsonObject body) {
        Map<String, Object> user = db.queryOne("SELECT id FROM users WHERE username = ? AND password = ?",
                text(body, "username"), text(body, "password"));
        check(user != null, "Wrong username or password.");
        return startSession(((Number) user.get("id")).longValue());
    }

    private Object startSession(long userId) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userId);
        Map<String, Object> user = db.queryOne("SELECT u.role, p.full_name, "
                + "(p.school IS NOT NULL OR p.job_title IS NOT NULL) AS profile_complete "
                + "FROM users u JOIN profiles p ON p.user_id = u.id WHERE u.id = ?", userId);
        user.put("token", token);
        return user;
    }

    // Finds the logged-in user from their token, so nobody can act as someone else
    private Map<String, Object> user(String token) {
        Long id = token == null ? null : sessions.get(token);
        check(id != null, "Please log in again.");
        expireMeetNowRequests();
        return db.queryOne("SELECT id, role FROM users WHERE id = ?", id);
    }

    // Cancels Meet Now requests nobody answered within 30 minutes
    private void expireMeetNowRequests() {
        String cutoff = LocalDateTime.now().minusMinutes(30).format(MINUTES);
        for (Map<String, Object> m : db.query("SELECT * FROM meetings WHERE type = 'MEET_NOW' "
                + "AND status = 'PENDING' AND date || ' ' || time <= ?", cutoff)) {
            db.update("UPDATE meetings SET status = 'CANCELLED', note = 'No reply within 30 minutes.' WHERE id = ?",
                    m.get("id"));
            db.update("UPDATE profiles SET available_now = 'OFF' WHERE user_id = ?", m.get("professional_id"));
        }
    }

    // Profiles

    private Map<String, Object> profile(Map<String, Object> user) {
        return db.queryOne("SELECT * FROM profiles WHERE user_id = ?", user.get("id"));
    }

    private Object saveProfile(Map<String, Object> user, JsonObject body) {
        boolean student = isStudent(user);
        String[] required = student
                ? new String[] {"school", "major", "city", "neighborhood"}
                : new String[] {"job_title", "company", "industry", "education", "city", "neighborhood"};
        for (String field : required) {
            check(!text(body, field).isEmpty(), "Please fill in " + field.replace('_', ' ') + ".");
        }

        double radius;
        try {
            radius = Double.parseDouble(text(body, "radius"));
        } catch (NumberFormatException e) {
            throw new ApiError("Travel radius must be a number of miles.");
        }

        if (student) {
            db.update("UPDATE profiles SET city = ?, neighborhood = ?, radius = ?, school = ?, major = ?, "
                    + "interests = ? WHERE user_id = ?", text(body, "city"), text(body, "neighborhood"), radius,
                    text(body, "school"), text(body, "major"), text(body, "interests"), user.get("id"));
        } else {
            db.update("UPDATE profiles SET city = ?, neighborhood = ?, radius = ?, job_title = ?, company = ?, "
                    + "industry = ?, education = ?, bio = ?, linkedin = ? WHERE user_id = ?",
                    text(body, "city"), text(body, "neighborhood"), radius, text(body, "job_title"),
                    text(body, "company"), text(body, "industry"), text(body, "education"), text(body, "bio"),
                    text(body, "linkedin"), user.get("id"));
        }
        return profile(user);
    }

    // Professional availability

    private Object setAvailableNow(Map<String, Object> user, JsonObject body) {
        requireProfessional(user);
        check(!"RESERVED".equals(profile(user).get("available_now")),
                "A student has asked to meet now. Accept or decline it in Meetings first.");
        boolean on = body.get("on").getAsBoolean();
        db.update("UPDATE profiles SET available_now = ? WHERE user_id = ?", on ? "OPEN" : "OFF", user.get("id"));
        return slots(user);
    }

    private Object slots(Map<String, Object> user) {
        return Map.of(
                "slots", db.query("SELECT * FROM slots WHERE professional_id = ? AND date || ' ' || time > ? "
                        + "ORDER BY date, time", user.get("id"), now()),
                "availableNow", profile(user).get("available_now"));
    }

    private Object addSlot(Map<String, Object> user, JsonObject body) {
        requireProfessional(user);
        check(profile(user).get("job_title") != null, "Complete your profile first.");
        LocalDateTime start = LocalDateTime.of(LocalDate.parse(text(body, "date")),
                LocalTime.parse(text(body, "time")));
        check(start.isAfter(LocalDateTime.now()), "Slots must be in the future.");
        check(db.queryOne("SELECT id FROM slots WHERE professional_id = ? AND date = ? AND time = ?",
                user.get("id"), text(body, "date"), text(body, "time")) == null,
                "You already have a slot at that time.");

        db.insert("INSERT INTO slots (professional_id, date, time) VALUES (?, ?, ?)",
                user.get("id"), text(body, "date"), text(body, "time"));
        return slots(user);
    }

    private Object deleteSlot(Map<String, Object> user, JsonObject body) {
        long slotId = number(body, "slotId");
        check(db.update("DELETE FROM slots WHERE id = ? AND professional_id = ? AND status = 'OPEN'",
                slotId, user.get("id")) == 1, "Only your own open slots can be deleted.");
        return slots(user);
    }

    // Discovery

    // Matching professionals, each with their open future slots
    private Object search(Map<String, Object> user, JsonObject body) {
        check(isStudent(user), "Only students can search for professionals.");
        boolean meetNow = body.has("meetNow") && body.get("meetNow").getAsBoolean();
        List<Map<String, Object>> pros = db.query("""
                SELECT u.id, p.full_name, p.job_title, p.company, p.industry, p.city, p.neighborhood,
                       p.education, p.bio, p.available_now
                FROM users u JOIN profiles p ON p.user_id = u.id
                WHERE u.role = 'Professional' AND p.job_title IS NOT NULL
                  AND p.industry LIKE ? AND p.job_title LIKE ? AND p.city LIKE ?
                  AND (? = 0 OR p.available_now = 'OPEN')
                ORDER BY p.full_name""",
                "%" + text(body, "industry") + "%", "%" + text(body, "jobTitle") + "%",
                "%" + text(body, "city") + "%", meetNow ? 1 : 0);
        for (Map<String, Object> pro : pros) {
            pro.put("slots", db.query("SELECT * FROM slots WHERE professional_id = ? AND status = 'OPEN' "
                    + "AND date || ' ' || time > ? ORDER BY date, time", pro.get("id"), now()));
        }
        return Map.of("professionals", pros);
    }

    // Meeting requests

    private Object requestMeeting(Map<String, Object> user, JsonObject body) {
        check(isStudent(user), "Only students can request meetings.");
        check(profile(user).get("school") != null, "Complete your profile before requesting a meeting.");
        long proId = number(body, "professionalId");
        long slotId = body.has("slotId") ? number(body, "slotId") : 0;

        db.transaction(() -> {
            String[] when = now().split(" ");
            // The UPDATE only works if the time is still OPEN, so the first request wins
            if (slotId > 0) {
                check(db.update("UPDATE slots SET status = 'RESERVED' WHERE id = ? AND professional_id = ? "
                        + "AND status = 'OPEN' AND date || ' ' || time > ?", slotId, proId, now()) == 1,
                        "Already taken. Another student reserved this time first.");
                Map<String, Object> slot = db.queryOne("SELECT date, time FROM slots WHERE id = ?", slotId);
                when = new String[] {(String) slot.get("date"), (String) slot.get("time")};
            } else {
                check(db.update("UPDATE profiles SET available_now = 'RESERVED' WHERE user_id = ? "
                        + "AND available_now = 'OPEN'", proId) == 1,
                        "Already taken. This professional is no longer free.");
            }
            db.insert("INSERT INTO meetings (student_id, professional_id, type, slot_id, date, time, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 'PENDING')", user.get("id"), proId,
                    slotId > 0 ? "SCHEDULED" : "MEET_NOW", slotId > 0 ? slotId : null, when[0], when[1]);
        });
        return Map.of("message", "Request sent. See the Meetings tab for the reply.");
    }

    private Object respond(Map<String, Object> user, JsonObject body) {
        requireProfessional(user);
        Map<String, Object> meeting = meeting(user, body);
        check("PENDING".equals(meeting.get("status")), "This request is no longer pending.");
        if (body.get("accept").getAsBoolean()) {
            db.update("UPDATE meetings SET status = 'LOCATION_NEEDED' WHERE id = ?", meeting.get("id"));
            db.update("UPDATE slots SET status = 'BOOKED' WHERE id = ?", meeting.get("slot_id"));
            db.update("UPDATE profiles SET available_now = 'OFF' WHERE user_id = ? AND available_now = 'RESERVED'",
                    user.get("id"));
            recommendCafes(meeting);
        } else {
            db.update("UPDATE meetings SET status = 'DECLINED' WHERE id = ?", meeting.get("id"));
            release(meeting);
        }
        return meetings(user);
    }

    private Object cancel(Map<String, Object> user, JsonObject body) {
        Map<String, Object> meeting = meeting(user, body);
        check(List.of("PENDING", "LOCATION_NEEDED", "CONFIRMED").contains(meeting.get("status")),
                "This meeting is already closed.");
        db.update("UPDATE meetings SET status = 'CANCELLED', note = NULL WHERE id = ?", meeting.get("id"));
        release(meeting);
        return meetings(user);
    }

    // Reopens a declined or cancelled time, unless it has already passed
    private void release(Map<String, Object> meeting) {
        db.update("UPDATE slots SET status = 'OPEN' WHERE id = ? AND date || ' ' || time > ?",
                meeting.get("slot_id"), now());
        if ("MEET_NOW".equals(meeting.get("type"))) {
            db.update("UPDATE profiles SET available_now = 'OPEN' WHERE user_id = ? AND available_now = 'RESERVED'",
                    meeting.get("professional_id"));
        }
    }

    // Only finds the user's own meetings, so nobody can change someone else's
    private Map<String, Object> meeting(Map<String, Object> user, JsonObject body) {
        Map<String, Object> meeting = db.queryOne(
                "SELECT * FROM meetings WHERE id = ? AND (student_id = ? OR professional_id = ?)",
                number(body, "meetingId"), user.get("id"), user.get("id"));
        check(meeting != null, "Meeting not found.");
        return meeting;
    }

    private Object meetings(Map<String, Object> user) {
        boolean student = isStudent(user);
        String me = student ? "student_id" : "professional_id";
        String other = student ? "professional_id" : "student_id";
        List<Map<String, Object>> rows = db.query("SELECT m.*, p.full_name AS other_name FROM meetings m "
                + "JOIN profiles p ON p.user_id = m." + other + " WHERE m." + me + " = ? ORDER BY m.id DESC",
                user.get("id"));

        for (Map<String, Object> row : rows) {
            // Ranked cafes first, then any typed-in suggestions
            row.put("cafes", db.query("SELECT * FROM cafes WHERE meeting_id = ? ORDER BY rank IS NULL, rank",
                    row.get("id")));
            row.put("my_approval", row.get(student ? "student_approved" : "professional_approved"));
        }
        return Map.of("meetings", rows);
    }

    // Coffee shops

    // Runs once when the professional accepts; the top cafe becomes the first proposal
    private void recommendCafes(Map<String, Object> meeting) {
        String note = null;
        try {
            List<Map<String, Object>> cafes = cafeFinder.recommend(
                    db.queryOne("SELECT * FROM profiles WHERE user_id = ?", meeting.get("student_id")),
                    db.queryOne("SELECT * FROM profiles WHERE user_id = ?", meeting.get("professional_id")));
            for (int i = 0; i < cafes.size(); i++) {
                Map<String, Object> c = cafes.get(i);
                long cafeId = db.insert("INSERT INTO cafes (meeting_id, name, address, rank, student_miles, "
                        + "professional_miles, rating, reviews, score) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        meeting.get("id"), c.get("name"), c.get("address"), i + 1, c.get("student_miles"),
                        c.get("professional_miles"), c.get("rating"), c.get("reviews"), c.get("score"));
                if (i == 0) {
                    db.update("UPDATE meetings SET proposed_cafe_id = ? WHERE id = ?", cafeId, meeting.get("id"));
                }
            }
            if (cafes.isEmpty()) {
                note = "No coffee shops are inside both travel radii. Suggest one below.";
            }
        } catch (Exception e) {
            note = "Coffee shop search is unavailable (" + e.getMessage() + "). Suggest one below.";
        }
        db.update("UPDATE meetings SET note = ? WHERE id = ?", note, meeting.get("id"));
    }

    private Object approve(Map<String, Object> user, JsonObject body) {
        Map<String, Object> meeting = meeting(user, body);
        check("LOCATION_NEEDED".equals(meeting.get("status")), "This meeting isn't waiting for a location.");
        check(meeting.get("proposed_cafe_id") != null, "There is no location to approve yet.");
        String mine = isStudent(user) ? "student_approved" : "professional_approved";
        db.update("UPDATE meetings SET " + mine + " = 1 WHERE id = ?", meeting.get("id"));
        db.update("UPDATE meetings SET status = 'CONFIRMED' WHERE id = ? "
                + "AND student_approved = 1 AND professional_approved = 1", meeting.get("id"));
        return meetings(user);
    }

    // Whoever suggests a cafe approves it, so only the other person has to approve it
    private Object propose(Map<String, Object> user, JsonObject body) {
        Map<String, Object> meeting = meeting(user, body);
        check("LOCATION_NEEDED".equals(meeting.get("status")), "This meeting isn't waiting for a location.");
        long cafeId;
        if (body.has("cafeId")) {
            cafeId = number(body, "cafeId");
        } else {
            check(!text(body, "name").isEmpty() && !text(body, "address").isEmpty(),
                    "Enter the coffee shop's name and address.");
            cafeId = db.insert("INSERT INTO cafes (meeting_id, name, address) VALUES (?, ?, ?)",
                    meeting.get("id"), text(body, "name"), text(body, "address"));
        }

        String mine = isStudent(user) ? "student_approved" : "professional_approved";
        String theirs = isStudent(user) ? "professional_approved" : "student_approved";
        db.update("UPDATE meetings SET proposed_cafe_id = ?, " + mine + " = 1, " + theirs + " = 0 WHERE id = ?",
                cafeId, meeting.get("id"));
        return meetings(user);
    }

    // Small helpers

    // An error message that gets sent back to the user
    static class ApiError extends RuntimeException {
        ApiError(String message) {
            super(message);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new ApiError(message);
        }
    }

    private static boolean isStudent(Map<String, Object> user) {
        return "Student".equals(user.get("role"));
    }

    private static void requireProfessional(Map<String, Object> user) {
        check(!isStudent(user), "Only professionals can do that.");
    }

    private static String text(JsonObject body, String key) {
        return body.has(key) && !body.get(key).isJsonNull() ? body.get(key).getAsString().trim() : "";
    }

    private static long number(JsonObject body, String key) {
        return Long.parseLong(text(body, key));
    }

    // "yyyy-MM-dd HH:mm" sorts correctly as text, so times can be compared in SQL
    private static String now() {
        return LocalDateTime.now().format(MINUTES);
    }

    // Starting the server

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        String key = googleKey();
        new Server(port, "networking.db", key).start();

        System.out.println("Networking server running on port " + port);
        System.out.println("This computer:   localhost:" + port);
        System.out.println("Other computers: " + networkAddress() + ":" + port);
        if (key == null || key.isBlank()) {
            System.out.println("No Google API key found: add one to config/server.properties to get coffee shops.");
        }
        System.out.println("Press Ctrl+C to stop.");
    }

    // Reads the Google key from the environment or config/server.properties
    private static String googleKey() throws IOException {
        String key = System.getenv("GOOGLE_MAPS_API_KEY");
        Path file = Path.of("config", "server.properties");
        if ((key == null || key.isBlank()) && Files.exists(file)) {
            Properties settings = new Properties();
            try (Reader in = Files.newBufferedReader(file)) {
                settings.load(in);
            }
            key = settings.getProperty("GOOGLE_MAPS_API_KEY");
        }
        return key;
    }

    // The address other computers on the network can use (skips loopback and VPN)
    private static String networkAddress() throws IOException {
        for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (network.isUp() && !network.isLoopback() && !network.isPointToPoint()) {
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (address instanceof Inet4Address) {
                        return address.getHostAddress();
                    }
                }
            }
        }
        return "(not connected to a network)";
    }
}
