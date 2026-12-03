package ua.ztu.mapz.habittracker.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.ztu.mapz.habittracker.domain.Category;
import ua.ztu.mapz.habittracker.domain.HabitState;
import ua.ztu.mapz.habittracker.domain.RegisteredUser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HabitCreationWorkflowTest {
    private static final HabitCreationWorkflow.Form GOOD = new HabitCreationWorkflow.Form("Читати", "10 сторінок", "щодня");
    private static final HabitCreationWorkflow.Form BAD = new HabitCreationWorkflow.Form(" ", "", "щодня");
    private static HabitCreationWorkflow workflow() {
        int id=(int)(System.nanoTime()%1_000_000)+1;
        return new HabitCreationWorkflow(new RegisteredUser(id,"Анна","workflow"+id+"@example.test","password","Europe/Warsaw"),new Category(id,"Здоров'я",""));
    }
    @Test @DisplayName("ТК-20 Коректна форма без нагадування")
    void tk20ValidWithoutReminder() { var r=workflow().create(List.of(GOOD),false,false,false); assertEquals(HabitCreationWorkflow.Status.CREATED,r.status()); assertEquals(HabitState.WAITING,r.habit().getState()); assertNull(r.reminder()); }
    @Test @DisplayName("ТК-21 Помилку виправлено до ліміту")
    void tk21CorrectedBeforeLimit() { var r=workflow().create(List.of(BAD,GOOD),false,true,true); assertEquals(HabitCreationWorkflow.Status.CREATED,r.status()); assertEquals(2,r.attempts()); assertNotNull(r.reminder()); assertTrue(r.reminder().isActive()); }
    @Test @DisplayName("ТК-22 Ліміт трьох некоректних спроб")
    void tk22ThreeInvalidAttempts() { var r=workflow().create(List.of(BAD,BAD,BAD),false,false,false); assertEquals(HabitCreationWorkflow.Status.REJECTED,r.status()); assertEquals(3,r.attempts()); assertNull(r.habit()); }
    @Test @DisplayName("ТК-23 Тайм-аут очікування виправлення")
    void tk23CorrectionTimeout() { var r=workflow().create(List.of(BAD),true,false,false); assertEquals(HabitCreationWorkflow.Status.TIMED_OUT,r.status()); assertNull(r.habit()); }
    @Test @DisplayName("ТК-24 Сервіс сповіщень підтверджує нагадування")
    void tk24ReminderConfirmed() { var r=workflow().create(List.of(GOOD),false,true,true); assertEquals(HabitCreationWorkflow.Status.CREATED,r.status()); assertTrue(r.habit().getReminders().contains(r.reminder())); }
    @Test @DisplayName("ТК-25 Тайм-аут підтвердження нагадування")
    void tk25ReminderPending() { var r=workflow().create(List.of(GOOD),false,true,false); assertEquals(HabitCreationWorkflow.Status.CREATED_REMINDER_PENDING,r.status()); assertNotNull(r.reminder()); assertFalse(r.reminder().isActive()); }
}
