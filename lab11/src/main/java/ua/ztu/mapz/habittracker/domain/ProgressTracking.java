package ua.ztu.mapz.habittracker.domain;

/** Спільний контракт обчислення прогресу з діаграми класів ЛР2. */
public interface ProgressTracking {
    double getProgress();
    void updateProgress(double value);
}
