package ua.ztu.mapz.habittracker.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Звичка та її машина станів (ЛР5), записи, нагадування й цілі (ЛР2). */
public final class Habit implements ProgressTracking {
    private final int id;
    private final String name;
    private final String description;
    private final String periodicity;
    private final RegisteredUser owner;
    private final Category category;
    private HabitState state = HabitState.DRAFT;
    private boolean active;
    private String currentPeriodId;
    private HabitState historyState;
    private final List<CompletionRecord> records = new ArrayList<>();
    private final List<Reminder> reminders = new ArrayList<>();
    private final List<Goal> goals = new ArrayList<>();

    public Habit(int id, String name, String description, String periodicity, RegisteredUser owner, Category category, String periodId) {
        if (id <= 0 || name == null || name.isBlank() || periodicity == null || periodicity.isBlank())
            throw new IllegalArgumentException("Звичка має мати ID, назву й періодичність");
        if (owner == null || category == null || periodId == null || periodId.isBlank())
            throw new IllegalArgumentException("Звичка має мати власника, категорію та період");
        this.id=id; this.name=name.trim(); this.description=description == null ? "" : description;
        this.periodicity=periodicity.trim(); this.owner=owner; this.category=category; this.currentPeriodId=periodId;
        owner.attachHabit(this);
        category.addHabit(this);
    }

    /** T1 створити(): Чернетка → Активна/Очікує виконання. */
    public void create() {
        require(HabitState.DRAFT, HabitEvent.CREATE);
        if (name.isBlank()) throw new IllegalArgumentException("Назва звички обов'язкова");
        changeState(HabitState.WAITING);
    }

    /** T2 позначитиВиконаною(): Очікує → Період виконано. */
    public CompletionRecord markCompleted(String recordId, String periodId) {
        require(HabitState.WAITING, HabitEvent.MARK_COMPLETED);
        if (!currentPeriodId.equals(periodId)) throw new IllegalArgumentException("Запис має стосуватися поточного періоду");
        if (records.stream().anyMatch(r -> r.getPeriodId().equals(periodId))) throw new IllegalArgumentException("За цей період запис уже існує");
        CompletionRecord record = new CompletionRecord(recordId, this, periodId);
        records.add(record);
        changeState(HabitState.PERIOD_DONE);
        return record;
    }

    /** T3 новийПеріод(): Період виконано → Очікує; охорона δ ≤ 0 і новий ID періоду. */
    public void startNewPeriod(String newPeriodId, long deltaMinutes) {
        require(HabitState.PERIOD_DONE, HabitEvent.NEW_PERIOD);
        if (deltaMinutes > 0) throw new IllegalArgumentException("Новий період ще не настав (δ > 0)");
        if (newPeriodId == null || newPeriodId.isBlank() || newPeriodId.equals(currentPeriodId))
            throw new IllegalArgumentException("Новий період має відрізнятися від поточного");
        currentPeriodId = newPeriodId;
        changeState(HabitState.WAITING);
    }

    /** T4 призупинити(): Активна → Призупинена; запам'ятати підстан. */
    public void pause() {
        if (state != HabitState.WAITING && state != HabitState.PERIOD_DONE) throw new TransitionRejectedException(state, HabitEvent.PAUSE);
        historyState = state;
        changeState(HabitState.PAUSED);
    }

    /** T5 відновити(): Призупинена → H; повернути збережений підстан. */
    public void resume() {
        require(HabitState.PAUSED, HabitEvent.RESUME);
        if (historyState != HabitState.WAITING && historyState != HabitState.PERIOD_DONE)
            throw new IllegalStateException("Історія активного підстану втрачена");
        HabitState restore = historyState;
        historyState = null;
        changeState(restore);
    }

    /** T6 архівувати(): Активна → Архівована. */
    public void archive() {
        if (state != HabitState.WAITING && state != HabitState.PERIOD_DONE) throw new TransitionRejectedException(state, HabitEvent.ARCHIVE);
        changeState(HabitState.ARCHIVED);
    }

    /** T7 відновитиЗАрхіву(): Архівована → Активна/Очікує з новим періодом. */
    public void restoreFromArchive(String newPeriodId) {
        require(HabitState.ARCHIVED, HabitEvent.RESTORE_FROM_ARCHIVE);
        if (newPeriodId == null || newPeriodId.isBlank() || newPeriodId.equals(currentPeriodId))
            throw new IllegalArgumentException("Для відновлення потрібен новий період");
        currentPeriodId = newPeriodId;
        changeState(HabitState.WAITING);
    }

    /** T8 видалити(): будь-який незавершений стан → кінцевий стан. */
    public void delete() {
        if (state == HabitState.DELETED) throw new TransitionRejectedException(state, HabitEvent.DELETE);
        if (state == HabitState.PAUSED) historyState = null;
        changeState(HabitState.DELETED);
        category.removeHabit(this);
        owner.removeHabit(this);
    }

    /** I1 отриматиПрогрес(): внутрішня дія; не змінює стан. */
    @Override public double getProgress() { return state == HabitState.PERIOD_DONE ? 100.0 : 0.0; }
    @Override public void updateProgress(double value) {
        if (value == 100.0 && state == HabitState.WAITING) markCompleted("record-" + UUID.randomUUID(), currentPeriodId);
        else if (value == 0.0 && state == HabitState.WAITING) return;
        else if (value == 100.0 && state == HabitState.PERIOD_DONE) return;
        else throw new IllegalArgumentException("Прогрес визначається станом звички");
    }

    /** UML-операція оновити(): виконує одну з визначених діаграмою подій. */
    public void update(HabitEvent event) {
        switch (event) {
            case PAUSE -> pause();
            case RESUME -> resume();
            case ARCHIVE -> archive();
            case DELETE -> delete();
            case GET_PROGRESS -> { require(HabitState.WAITING, HabitEvent.GET_PROGRESS); getProgress(); }
            default -> throw new IllegalArgumentException("Для події потрібні додаткові параметри: " + event);
        }
    }

    /** Перевантаження оновлення для подій, що потребують параметрів. */
    public void update(HabitEvent event, String recordId, String periodId, long deltaMinutes) {
        switch (event) {
            case MARK_COMPLETED -> markCompleted(recordId, periodId);
            case NEW_PERIOD -> startNewPeriod(periodId, deltaMinutes);
            case RESTORE_FROM_ARCHIVE -> restoreFromArchive(periodId);
            default -> update(event);
        }
    }

    private void require(HabitState expected, HabitEvent event) {
        if (state != expected) throw new TransitionRejectedException(state, event);
    }
    private void changeState(HabitState next) {
        boolean wasActive = state == HabitState.WAITING || state == HabitState.PERIOD_DONE;
        boolean becomesActive = next == HabitState.WAITING || next == HabitState.PERIOD_DONE;
        // entry/exit дії складеного стану «Активна» виконуються лише на його межі.
        if (wasActive != becomesActive) active = becomesActive;
        state = next;
    }
    void addReminder(Reminder reminder) { if (!reminders.contains(reminder)) reminders.add(reminder); }
    public void addGoal(Goal goal) { if (!goals.contains(goal)) goals.add(goal); }
    public void attachGoal(Goal goal) { if (!goals.contains(goal)) { goals.add(goal); goal.attachHabit(this); } }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getPeriodicity() { return periodicity; }
    public String getStatus() { return state.name(); }
    public HabitState getState() { return state; }
    public boolean isActive() { return active; }
    public String getCurrentPeriodId() { return currentPeriodId; }
    public HabitState getHistoryState() { return historyState; }
    public RegisteredUser getOwner() { return owner; }
    public Category getCategory() { return category; }
    public List<CompletionRecord> getRecords() { return List.copyOf(records); }
    public List<Reminder> getReminders() { return List.copyOf(reminders); }
    public List<Goal> getGoals() { return List.copyOf(goals); }
}
