package ua.ztu.mapz.habittracker.domain;

import java.time.LocalDate;
import java.util.List;

/** Звіт аналітики за вибраний період. */
public final class AnalyticsReport {
    private final int id;
    private final String period;
    private final List<Habit> habits;
    private final LocalDate createdAt;
    private double completionPercentage;

    public AnalyticsReport(int id, String period, List<Habit> habits, LocalDate createdAt) {
        if (id <= 0 || period == null || period.isBlank() || habits == null || createdAt == null)
            throw new IllegalArgumentException("Некоректні дані звіту");
        this.id=id; this.period=period; this.habits=List.copyOf(habits); this.createdAt=createdAt;
    }
    public void generate() { calculateStatistics(); }
    public void calculateStatistics() {
        completionPercentage = habits.isEmpty() ? 0 : habits.stream().mapToDouble(Habit::getProgress).average().orElse(0);
    }
    public int getId() { return id; }
    public String getPeriod() { return period; }
    public double getCompletionPercentage() { return completionPercentage; }
    public LocalDate getCreatedAt() { return createdAt; }
}
