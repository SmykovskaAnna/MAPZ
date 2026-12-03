package ua.ztu.mapz.habittracker.domain;

import java.time.LocalTime;
import java.util.Set;

/** Нагадування належить звичці та її зареєстрованому власнику. */
public final class Reminder {
    private final int id;
    private final Habit habit;
    private final RegisteredUser owner;
    private LocalTime time;
    private boolean active;
    private Set<java.time.DayOfWeek> days;

    public Reminder(int id, Habit habit, RegisteredUser owner, LocalTime time, Set<java.time.DayOfWeek> days) {
        if (id <= 0 || habit == null || owner == null) throw new IllegalArgumentException("Некоректне нагадування");
        if (habit.getOwner() != owner) throw new IllegalArgumentException("Нагадування має належати власнику звички");
        this.id=id; this.habit=habit; this.owner=owner; configure(time, days);
        habit.addReminder(this); owner.addReminder(this);
    }
    public void configure(LocalTime time, Set<java.time.DayOfWeek> days) {
        if (time == null || days == null || days.isEmpty()) throw new IllegalArgumentException("Задайте час і хоча б один день");
        this.time=time; this.days=Set.copyOf(days); this.active=true;
    }
    public void send() { if (!active) throw new IllegalStateException("Нагадування не активне"); }
    /** Позначає нагадування неактивним до повторної реєстрації у зовнішньому сервісі. */
    public void markPendingRetry() { active = false; }
    public int getId() { return id; }
    public Habit getHabit() { return habit; }
    public RegisteredUser getOwner() { return owner; }
    public LocalTime getTime() { return time; }
    public boolean isActive() { return active; }
    public Set<java.time.DayOfWeek> getDays() { return days; }
}
