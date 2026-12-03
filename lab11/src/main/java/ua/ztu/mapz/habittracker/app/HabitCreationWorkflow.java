package ua.ztu.mapz.habittracker.app;

import ua.ztu.mapz.habittracker.domain.Category;
import ua.ztu.mapz.habittracker.domain.Habit;
import ua.ztu.mapz.habittracker.domain.RegisteredUser;
import ua.ztu.mapz.habittracker.domain.Reminder;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Спрощена реалізація сценарію створення звички з BPMN ЛР10. */
public final class HabitCreationWorkflow {
    private static final AtomicInteger REMINDER_IDS = new AtomicInteger(1);
    private final RegisteredUser owner;
    private final Category category;

    public HabitCreationWorkflow(RegisteredUser owner, Category category) {
        this.owner = owner;
        this.category = category;
    }

    public Result create(List<Form> submissions, boolean correctionTimedOut,
                         boolean reminderRequested, boolean reminderConfirmed) {
        int tries = 0;
        if (submissions != null) {
            for (Form form : submissions) {
                if (tries == 3) break;
                tries++;
                if (form != null && form.valid()) {
                    Habit habit = owner.createHabit(form.name(), form.description(), form.periodicity(), category,
                            "period-" + System.nanoTime());
                    if (reminderRequested) {
                        Reminder reminder = new Reminder(REMINDER_IDS.getAndIncrement(), habit, owner,
                                LocalTime.of(9, 0), Set.of(DayOfWeek.MONDAY));
                        if (!reminderConfirmed) reminder.markPendingRetry();
                        return new Result(reminderConfirmed ? Status.CREATED : Status.CREATED_REMINDER_PENDING,
                                habit, reminder, tries);
                    }
                    return new Result(Status.CREATED, habit, null, tries);
                }
            }
        }
        if (tries >= 3) return new Result(Status.REJECTED, null, null, tries);
        if (correctionTimedOut) return new Result(Status.TIMED_OUT, null, null, tries);
        return new Result(Status.WAITING_FOR_CORRECTION, null, null, tries);
    }

    public record Form(String name, String description, String periodicity) {
        public boolean valid() { return name != null && !name.isBlank() && periodicity != null && !periodicity.isBlank(); }
    }
    public enum Status { CREATED, CREATED_REMINDER_PENDING, WAITING_FOR_CORRECTION, TIMED_OUT, REJECTED }
    public record Result(Status status, Habit habit, Reminder reminder, int attempts) {}
}
