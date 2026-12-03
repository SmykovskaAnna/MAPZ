package ua.ztu.mapz.habittracker.domain;

import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Запис виконання належить рівно одній звичці (композиція ЛР2). */
public final class CompletionRecord {
    private static final Set<String> USED_IDS = ConcurrentHashMap.newKeySet();
    private final String id;
    private final Habit habit;
    private final String periodId;
    private final LocalDate date;
    private boolean completed;
    private String comment;

    CompletionRecord(String id, Habit habit, String periodId) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID запису не може бути порожнім");
        if (habit == null || periodId == null || periodId.isBlank()) throw new IllegalArgumentException("Не задано звичку або період запису");
        if (!USED_IDS.add(id)) throw new IllegalArgumentException("Ідентифікатор запису вже використано");
        this.id = id; this.habit = habit; this.periodId = periodId; this.date = LocalDate.now(); this.completed = true;
    }
    public void markCompleted() { completed = true; }
    public void cancelExecution() { completed = false; }
    public void addComment(String comment) { this.comment = comment; }
    public String getId() { return id; }
    public Habit getHabit() { return habit; }
    public String getPeriodId() { return periodId; }
    public LocalDate getDate() { return date; }
    public boolean isCompleted() { return completed; }
    public String getComment() { return comment; }
}
