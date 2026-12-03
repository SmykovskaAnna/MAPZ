package ua.ztu.mapz.habittracker.domain;

import java.util.ArrayList;
import java.util.List;

/** Ціль може бути пов'язана з кількома звичками та реалізує ProgressTracking. */
public final class Goal implements ProgressTracking {
    private final int id;
    private final String name;
    private final double targetValue;
    private double currentValue;
    private final List<Habit> habits = new ArrayList<>();

    public Goal(int id, String name, double targetValue) {
        if (id <= 0 || name == null || name.isBlank() || !Double.isFinite(targetValue) || targetValue <= 0)
            throw new IllegalArgumentException("Ціль має мати ID, назву та додатне цільове значення");
        this.id=id; this.name=name.trim(); this.targetValue=targetValue;
    }
    @Override public double getProgress() { return Math.min(100.0, currentValue / targetValue * 100.0); }
    @Override public void updateProgress(double value) {
        if (!Double.isFinite(value) || value < 0 || value > targetValue) throw new IllegalArgumentException("Прогрес має бути в межах 0..ціль");
        currentValue=value;
    }
    public boolean checkAchievement() { return currentValue >= targetValue; }
    void attachHabit(Habit habit) { if (!habits.contains(habit)) habits.add(habit); }
    public int getId() { return id; }
    public String getName() { return name; }
    public double getTargetValue() { return targetValue; }
    public double getCurrentValue() { return currentValue; }
    public List<Habit> getHabits() { return List.copyOf(habits); }
}
