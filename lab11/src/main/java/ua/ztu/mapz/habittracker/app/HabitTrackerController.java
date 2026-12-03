package ua.ztu.mapz.habittracker.app;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

/** HTTP health endpoint і невеликий JDBC smoke-test для GitLab deploy job. */
@RestController
public final class HabitTrackerController {
    private final JdbcEventLog eventLog;
    public HabitTrackerController(JdbcEventLog eventLog) { this.eventLog=eventLog; }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        boolean healthy=eventLog.ping();
        return ResponseEntity.status(healthy ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(healthy ? "OK" : "DB unavailable");
    }
    @PostMapping("/events")
    public ResponseEntity<String> append(@RequestParam String habitId, @RequestParam(defaultValue="UPDATED") String event) {
        try { eventLog.append(habitId,event); return ResponseEntity.status(HttpStatus.CREATED).body("Збережено: " + event); }
        catch (SQLException e) { return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Помилка сховища даних"); }
    }
    @GetMapping("/events")
    public ResponseEntity<List<String>> getEvents(@RequestParam String habitId) {
        try { return ResponseEntity.ok(eventLog.findByHabit(habitId)); }
        catch (SQLException e) { return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(List.of("Помилка сховища даних")); }
    }
}
