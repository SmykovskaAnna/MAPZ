package ua.ztu.mapz.habittracker.app;

import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Інфраструктурний адаптер журналу подій у MySQL (контейнер ЛР9). */
@Component
public final class JdbcEventLog {
    private final String url = env("DB_URL", "jdbc:mysql://localhost:3306/habittracker");
    private final String user = requiredEnv("DB_USER");
    private final String password = requiredEnv("DB_PASSWORD");

    public void initialize() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS habit_event (id BIGINT PRIMARY KEY AUTO_INCREMENT, habit_id VARCHAR(100) NOT NULL, event_name VARCHAR(100) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        }
    }
    public void waitForDatabase() throws SQLException {
        for (int i=0;i<30;i++) {
            if (ping()) return;
            try { Thread.sleep(1000); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new SQLException("Очікування MySQL перервано", e); }
        }
        throw new SQLException("MySQL не відповідає після 30 спроб");
    }
    public boolean ping() {
        try (Connection c = connect(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT 1")) {
            return r.next() && r.getInt(1) == 1;
        } catch (SQLException e) { return false; }
    }
    public void append(String habitId, String event) throws SQLException {
        try (Connection c=connect(); PreparedStatement p=c.prepareStatement("INSERT INTO habit_event(habit_id,event_name) VALUES (?,?)")) {
            p.setString(1, habitId); p.setString(2, event); p.executeUpdate();
        }
    }
    public List<String> findByHabit(String habitId) throws SQLException {
        List<String> result = new ArrayList<>();
        try (Connection c=connect(); PreparedStatement p=c.prepareStatement("SELECT event_name FROM habit_event WHERE habit_id=? ORDER BY id")) {
            p.setString(1, habitId);
            try (ResultSet r=p.executeQuery()) { while(r.next()) result.add(r.getString(1)); }
        }
        return result;
    }
    private Connection connect() throws SQLException { return DriverManager.getConnection(url, user, password); }
    private static String env(String key, String fallback) { return System.getenv().getOrDefault(key, fallback); }
    private static String requiredEnv(String key) {
        String value=System.getenv(key);
        if(value==null || value.isBlank()) throw new IllegalStateException("Не задано змінну середовища " + key);
        return value;
    }
}
