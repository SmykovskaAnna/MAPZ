package ua.ztu.mapz.habittracker.domain;

/** Подія не має переходу з поточного стану; об'єкт при цьому не змінюється. */
public final class TransitionRejectedException extends IllegalStateException {
    public TransitionRejectedException(HabitState state, HabitEvent event) {
        super("Подія " + event + " не дозволена у стані " + state);
    }
}
