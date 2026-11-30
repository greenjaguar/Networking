// Database.java - Creates the SQLite tables and provides methods for reading and updating stored data.
package networking.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Only the server talks to the database
public class Database {

    private final Connection conn;

    public Database(String file) throws SQLException {
        conn = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY,
                    username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    password TEXT NOT NULL,
                    role TEXT NOT NULL)""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS profiles (
                    user_id INTEGER PRIMARY KEY,
                    full_name TEXT, city TEXT, neighborhood TEXT, radius REAL NOT NULL,
                    school TEXT, major TEXT, interests TEXT,
                    job_title TEXT, company TEXT, industry TEXT, education TEXT, bio TEXT, linkedin TEXT,
                    available_now TEXT NOT NULL DEFAULT 'OFF')""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS slots (
                    id INTEGER PRIMARY KEY,
                    professional_id INTEGER NOT NULL,
                    date TEXT NOT NULL,
                    time TEXT NOT NULL,
                    status TEXT NOT NULL DEFAULT 'OPEN',
                    UNIQUE (professional_id, date, time))""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS meetings (
                    id INTEGER PRIMARY KEY,
                    student_id INTEGER NOT NULL,
                    professional_id INTEGER NOT NULL,
                    type TEXT NOT NULL,
                    slot_id INTEGER,
                    date TEXT NOT NULL,
                    time TEXT NOT NULL,
                    status TEXT NOT NULL,
                    proposed_cafe_id INTEGER,
                    student_approved INTEGER NOT NULL DEFAULT 0,
                    professional_approved INTEGER NOT NULL DEFAULT 0,
                    note TEXT)""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS cafes (
                    id INTEGER PRIMARY KEY,
                    meeting_id INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    address TEXT NOT NULL,
                    rank INTEGER,
                    student_miles REAL,
                    professional_miles REAL,
                    rating REAL,
                    reviews INTEGER,
                    score REAL)""");
        }
    }

    // Each row comes back as a map of column name -> value
    public List<Map<String, Object>> query(String sql, Object... params) {
        try (PreparedStatement st = prepare(sql, params); ResultSet rs = st.executeQuery()) {
            List<Map<String, Object>> rows = new ArrayList<>();
            ResultSetMetaData meta = rs.getMetaData();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // First row, or null if there isn't one
    public Map<String, Object> queryOne(String sql, Object... params) {
        List<Map<String, Object>> rows = query(sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    // Returns how many rows changed
    public int update(String sql, Object... params) {
        try (PreparedStatement st = prepare(sql, params)) {
            return st.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Returns the new row's id
    public long insert(String sql, Object... params) {
        update(sql, params);
        return ((Number) queryOne("SELECT last_insert_rowid() AS id").get("id")).longValue();
    }

    // Either every statement inside succeeds or none of them are saved (used for booking)
    public void transaction(Runnable work) {
        try {
            conn.setAutoCommit(false);
            try {
                work.run();
                conn.commit();
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private PreparedStatement prepare(String sql, Object... params) throws SQLException {
        PreparedStatement st = conn.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            st.setObject(i + 1, params[i]);
        }
        return st;
    }
}
