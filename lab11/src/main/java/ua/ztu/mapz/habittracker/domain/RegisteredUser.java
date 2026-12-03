package ua.ztu.mapz.habittracker.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Зареєстрований користувач і його зв'язки за діаграмою класів ЛР2. */
public final class RegisteredUser extends User {
    private static int nextHabitId = 1;
    private final LocalDate registrationDate;
    private boolean active;
    private final String timeZone;
    private final List<Habit> habits = new ArrayList<>();
    private final List<Goal> goals = new ArrayList<>();
    private final List<AnalyticsReport> reports = new ArrayList<>();
    private final List<Reminder> reminders = new ArrayList<>();

    public RegisteredUser(int id, String name, String email, String password, String timeZone) {
        super(id, name, email, password);
        if (timeZone == null || timeZone.isBlank() || !java.time.ZoneId.getAvailableZoneIds().contains(timeZone))
            throw new IllegalArgumentException("Невідомий часовий пояс");
        this.timeZone = timeZone;
        this.registrationDate = LocalDate.now();
        this.active = true;
    }

    public void register() { active = true; }
    public boolean login(String email, String password) {
        return active && this.email.equalsIgnoreCase(email == null ? "" : email.trim()) && this.password.equals(password);
    }
    public boolean validateData() { return name != null && !name.isBlank() && email != null && email.contains("@"); }

    public Habit createHabit(String name, String description, String periodicity, Category category, String periodId) {
        Habit habit = new Habit(nextHabitId++, name, description, periodicity, this, category, periodId);
        habit.create();
        attachHabit(habit);
        return habit;
    }

    public AnalyticsReport viewStatistics(String period) {
        AnalyticsReport report = new AnalyticsReport(reports.size() + 1, period, habits, LocalDate.now());
        report.generate();
        reports.add(report);
        return report;
    }

    public void addGoal(Goal goal) { if (!goals.contains(goal)) goals.add(goal); }
    void attachHabit(Habit habit) { if (!habits.contains(habit)) habits.add(habit); }
    void removeHabit(Habit habit) { habits.remove(habit); }
    void addReminder(Reminder reminder) { if (!reminders.contains(reminder)) reminders.add(reminder); }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public boolean isActive() { return active; }
    public String getTimeZone() { return timeZone; }
    public List<Habit> getHabits() { return List.copyOf(habits); }
    public List<Goal> getGoals() { return List.copyOf(goals); }
    public List<AnalyticsReport> getReports() { return List.copyOf(reports); }
    public List<Reminder> getReminders() { return List.copyOf(reminders); }
}
