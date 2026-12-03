package ua.ztu.mapz.habittracker.domain;

import java.util.ArrayList;
import java.util.List;

/** Категорія групує звички; її зв'язок зі звичкою є агрегацією. */
public final class Category {
    private final int id;
    private final String name;
    private final String description;
    private final List<Habit> habits = new ArrayList<>();

    public Category(int id, String name, String description) {
        if (id <= 0 || name == null || name.isBlank()) throw new IllegalArgumentException("Некоректна категорія");
        this.id = id; this.name = name.trim(); this.description = description == null ? "" : description;
    }
    void addHabit(Habit habit) { if (!habits.contains(habit)) habits.add(habit); }
    void removeHabit(Habit habit) { habits.remove(habit); }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<Habit> getHabits() { return List.copyOf(habits); }
}
