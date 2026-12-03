package ua.ztu.mapz.habittracker.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class HabitStateMachineTest {
    private static final AtomicInteger IDS = new AtomicInteger(100);
    private static Fixture fixture() {
        int id=IDS.incrementAndGet();
        RegisteredUser user=new RegisteredUser(id,"Анна","anna"+id+"@example.test","password","Europe/Warsaw");
        Category category=new Category(id,"Здоров'я","Щоденні звички");
        Habit habit=new Habit(id,"Читати","10 сторінок","щодня",user,category,"p-"+id);
        return new Fixture(habit,user,category);
    }
    private static Habit inState(HabitState target) {
        Habit h=fixture().habit();
        if(target==HabitState.DRAFT)return h;
        h.create();
        if(target==HabitState.WAITING)return h;
        if(target==HabitState.PERIOD_DONE){h.markCompleted("setup-"+IDS.incrementAndGet(),h.getCurrentPeriodId());return h;}
        if(target==HabitState.PAUSED){h.pause();return h;}
        if(target==HabitState.ARCHIVED){h.archive();return h;}
        h.delete();return h;
    }
    private static void fire(Habit h,HabitEvent e) {
        switch(e) {
            case CREATE -> h.create();
            case MARK_COMPLETED -> h.markCompleted("event-"+IDS.incrementAndGet(),h.getCurrentPeriodId());
            case NEW_PERIOD -> h.startNewPeriod("next-"+IDS.incrementAndGet(),0);
            case PAUSE -> h.pause();
            case RESUME -> h.resume();
            case ARCHIVE -> h.archive();
            case RESTORE_FROM_ARCHIVE -> h.restoreFromArchive("restored-"+IDS.incrementAndGet());
            case DELETE -> h.delete();
            case GET_PROGRESS -> h.update(HabitEvent.GET_PROGRESS);
        }
    }

    @Test @DisplayName("ТК-01 Створити звичку з коректними даними — T1")
    void tk01_create() { Habit h=fixture().habit(); h.create(); assertEquals(HabitState.WAITING,h.getState()); assertTrue(h.isActive()); }

    @Test @DisplayName("ТК-02 Зафіксувати виконання поточного періоду — T2")
    void tk02_complete() { Habit h=inState(HabitState.WAITING); h.markCompleted("tk02-record",h.getCurrentPeriodId()); assertEquals(HabitState.PERIOD_DONE,h.getState()); assertEquals(1,h.getRecords().size()); }

    @Test @DisplayName("ТК-03 Новий період починається точно зараз — межа δ=0")
    void tk03_guardBoundary() { Habit h=inState(HabitState.PERIOD_DONE); h.startNewPeriod("tk03-next",0); assertEquals(HabitState.WAITING,h.getState()); }

    @Test @DisplayName("ТК-04 Новий період почався хвилину тому — δ=-1")
    void tk04_guardBelow() { Habit h=inState(HabitState.PERIOD_DONE); h.startNewPeriod("tk04-next",-1); assertEquals(HabitState.WAITING,h.getState()); }

    @Test @DisplayName("ТК-05 Новий період почнеться за хвилину — δ=+1")
    void tk05_guardAbove() { Habit h=inState(HabitState.PERIOD_DONE); String period=h.getCurrentPeriodId(); assertThrows(IllegalArgumentException.class,()->h.startNewPeriod("tk05-next",1)); assertEquals(HabitState.PERIOD_DONE,h.getState()); assertEquals(period,h.getCurrentPeriodId()); }

    @Test @DisplayName("ТК-06 Пауза й відновлення з підстану Очікує")
    void tk06_pauseWaitingHistory() { Habit h=inState(HabitState.WAITING); h.pause(); assertEquals(HabitState.WAITING,h.getHistoryState()); h.resume(); assertEquals(HabitState.WAITING,h.getState()); assertNull(h.getHistoryState()); }

    @Test @DisplayName("ТК-07 Пауза й відновлення з підстану Період виконано")
    void tk07_pauseDoneHistory() { Habit h=inState(HabitState.PERIOD_DONE); h.pause(); h.resume(); assertEquals(HabitState.PERIOD_DONE,h.getState()); }

    @Test @DisplayName("ТК-08 Архівувати та відновити звичку в очікуванні")
    void tk08_archiveWaiting() { Habit h=inState(HabitState.WAITING); h.archive(); h.restoreFromArchive("tk08-next"); assertEquals(HabitState.WAITING,h.getState()); }

    @Test @DisplayName("ТК-09 Архівувати та відновити виконаний період")
    void tk09_archiveDone() { Habit h=inState(HabitState.PERIOD_DONE); h.archive(); h.restoreFromArchive("tk09-next"); assertEquals(HabitState.WAITING,h.getState()); }

    @Test @DisplayName("ТК-10 Видалити чернетку")
    void tk10_deleteDraft() { Habit h=inState(HabitState.DRAFT); h.delete(); assertEquals(HabitState.DELETED,h.getState()); }
    @Test @DisplayName("ТК-11 Видалити звичку в очікуванні")
    void tk11_deleteWaiting() { Habit h=inState(HabitState.WAITING); h.delete(); assertEquals(HabitState.DELETED,h.getState()); }
    @Test @DisplayName("ТК-12 Видалити звичку після виконання")
    void tk12_deleteDone() { Habit h=inState(HabitState.PERIOD_DONE); h.delete(); assertEquals(HabitState.DELETED,h.getState()); }
    @Test @DisplayName("ТК-13 Видалити призупинену звичку")
    void tk13_deletePaused() { Habit h=inState(HabitState.PAUSED); h.delete(); assertEquals(HabitState.DELETED,h.getState()); }
    @Test @DisplayName("ТК-14 Видалити архівовану звичку")
    void tk14_deleteArchived() { Habit h=inState(HabitState.ARCHIVED); h.delete(); assertEquals(HabitState.DELETED,h.getState()); }

    @Test @DisplayName("ТК-15 Не можна позначити виконання в чернетці")
    void tk15_hiddenDraftComplete() { Habit h=inState(HabitState.DRAFT); assertThrows(TransitionRejectedException.class,()->h.markCompleted("tk15",h.getCurrentPeriodId())); assertEquals(HabitState.DRAFT,h.getState()); }
    @Test @DisplayName("ТК-16 Не можна призупинити архівовану звичку")
    void tk16_hiddenArchivedPause() { Habit h=inState(HabitState.ARCHIVED); assertThrows(TransitionRejectedException.class,h::pause); assertEquals(HabitState.ARCHIVED,h.getState()); }
    @Test @DisplayName("ТК-17 Не можна перейти до нового періоду зі стану Очікує")
    void tk17_hiddenWaitingNewPeriod() { Habit h=inState(HabitState.WAITING); assertThrows(TransitionRejectedException.class,()->h.startNewPeriod("tk17",0)); assertEquals(HabitState.WAITING,h.getState()); }
    @Test @DisplayName("ТК-18 Не можна відновити з архіву призупинену звичку")
    void tk18_hiddenPausedRestore() { Habit h=inState(HabitState.PAUSED); assertThrows(TransitionRejectedException.class,()->h.restoreFromArchive("tk18")); assertEquals(HabitState.PAUSED,h.getState()); }
    @Test @DisplayName("ТК-19 Отримання прогресу не змінює стан")
    void tk19_internalProgress() { Habit h=inState(HabitState.WAITING); assertEquals(0,h.getProgress()); h.update(HabitEvent.GET_PROGRESS); assertEquals(HabitState.WAITING,h.getState()); assertTrue(h.isActive()); }

    static Stream<Arguments> hiddenPaths() {
        Set<String> allowed=Set.of(
                "DRAFT:CREATE","DRAFT:DELETE",
                "WAITING:MARK_COMPLETED","WAITING:PAUSE","WAITING:ARCHIVE","WAITING:DELETE","WAITING:GET_PROGRESS",
                "PERIOD_DONE:NEW_PERIOD","PERIOD_DONE:PAUSE","PERIOD_DONE:ARCHIVE","PERIOD_DONE:DELETE",
                "PAUSED:RESUME","PAUSED:DELETE","ARCHIVED:RESTORE_FROM_ARCHIVE","ARCHIVED:DELETE");
        return java.util.Arrays.stream(HabitState.values()).flatMap(s->java.util.Arrays.stream(HabitEvent.values())
                .filter(e->!allowed.contains(s+":"+e)).map(e->Arguments.of(s,e)));
    }
    @ParameterizedTest(name="Прихований шлях {0} × {1} відхиляється без зміни стану")
    @MethodSource("hiddenPaths")
    void hiddenPathRejected(HabitState from,HabitEvent event) {
        Habit h=inState(from); HabitState before=h.getState(); boolean active=h.isActive(); HabitState history=h.getHistoryState();
        assertThrows(RuntimeException.class,()->fire(h,event));
        assertEquals(before,h.getState()); assertEquals(active,h.isActive()); assertEquals(history,h.getHistoryState());
    }

    @Test @DisplayName("Інваріант: не більше одного запису за звичку і період")
    void invariantOneRecordPerPeriod() { Habit h=inState(HabitState.WAITING); h.markCompleted("unique-one",h.getCurrentPeriodId()); assertEquals(1,h.getRecords().stream().filter(r->r.getPeriodId().equals(h.getCurrentPeriodId())).count()); }

    @Test @DisplayName("Інваріант: стан Період виконано має запис поточного періоду")
    void invariantDoneHasCurrentPeriodRecord() { Habit h=inState(HabitState.WAITING); h.markCompleted("unique-two",h.getCurrentPeriodId()); assertTrue(h.getRecords().stream().anyMatch(r->r.getPeriodId().equals(h.getCurrentPeriodId()))); }

    @Test @DisplayName("Інваріант: призупинення зберігає тільки активний підстан")
    void invariantPauseHistory() { Habit h=inState(HabitState.PERIOD_DONE); h.pause(); assertEquals(HabitState.PAUSED,h.getState()); assertEquals(HabitState.PERIOD_DONE,h.getHistoryState()); h.resume(); assertNull(h.getHistoryState()); }

    @Test @DisplayName("Інваріант Z: ID запису не можна повторно використати")
    void invariantUniqueRecordId() { Habit a=inState(HabitState.WAITING), b=inState(HabitState.WAITING); a.markCompleted("global-id-unique",a.getCurrentPeriodId()); assertThrows(IllegalArgumentException.class,()->b.markCompleted("global-id-unique",b.getCurrentPeriodId())); assertEquals(HabitState.WAITING,b.getState()); }

    private record Fixture(Habit habit, RegisteredUser user, Category category) {}
}
