package ua.ztu.mapz.habittracker.domain;

/** Події переходів діаграми станів HabitTracker. */
public enum HabitEvent {
    CREATE, MARK_COMPLETED, NEW_PERIOD, PAUSE, RESUME, ARCHIVE, RESTORE_FROM_ARCHIVE, DELETE, GET_PROGRESS
}
