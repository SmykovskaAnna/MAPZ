package ua.ztu.mapz.habittracker.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {
    private static final AtomicInteger IDS=new AtomicInteger(8000);
    private static RegisteredUser user() { int id=IDS.incrementAndGet(); return new RegisteredUser(id,"Анна","domain"+id+"@example.test","secret","Europe/Warsaw"); }
    @Test @DisplayName("Асоціації власник—звичка—категорія двосторонні")
    void associationsStayLinked() {
        RegisteredUser u=user(); Category c=new Category(IDS.incrementAndGet(),"Здоров'я","");
        Habit h=u.createHabit("Прогулянка","","щодня",c,"association-period");
        assertSame(u,h.getOwner()); assertSame(c,h.getCategory()); assertTrue(u.getHabits().contains(h)); assertTrue(c.getHabits().contains(h));
        h.delete(); assertFalse(u.getHabits().contains(h)); assertFalse(c.getHabits().contains(h));
    }
    @Test @DisplayName("Обліковий запис приймає коректний вхід і відхиляє хибний пароль")
    void accountLogin() { RegisteredUser u=user(); assertTrue(u.login(u.getEmail(),"secret")); assertFalse(u.login(u.getEmail(),"wrong")); assertTrue(u.validateData()); }
    @Test @DisplayName("Нагадування належить і звичці, і користувачу")
    void reminderAssociations() {
        RegisteredUser u=user(); Category c=new Category(IDS.incrementAndGet(),"Рух",""); Habit h=u.createHabit("Розминка","","щодня",c,"reminder-period");
        Reminder r=new Reminder(IDS.incrementAndGet(),h,u,LocalTime.of(9,0),Set.of(DayOfWeek.MONDAY,DayOfWeek.WEDNESDAY));
        assertTrue(h.getReminders().contains(r)); assertTrue(u.getReminders().contains(r)); assertTrue(r.isActive()); r.send();
    }
    @Test @DisplayName("Ціль відстежує прогрес і не приймає значення поза межами")
    void goalBoundsAndLinks() {
        RegisteredUser u=user(); Category c=new Category(IDS.incrementAndGet(),"Навчання",""); Habit h=u.createHabit("Читати","","щодня",c,"goal-period");
        Goal g=new Goal(IDS.incrementAndGet(),"30 днів читання",30); u.addGoal(g); h.attachGoal(g); g.updateProgress(15);
        assertEquals(50.0,g.getProgress()); assertFalse(g.checkAchievement()); assertTrue(g.getHabits().contains(h)); assertThrows(IllegalArgumentException.class,()->g.updateProgress(31));
    }
    @Test @DisplayName("Звіт обчислює середній прогрес за звичками")
    void reportAverage() {
        RegisteredUser u=user(); Category c=new Category(IDS.incrementAndGet(),"Здоров'я","");
        Habit waiting=u.createHabit("Вода","","щодня",c,"report-one");
        Habit done=u.createHabit("Сон","","щодня",c,"report-two"); done.markCompleted("report-record",done.getCurrentPeriodId());
        AnalyticsReport r=u.viewStatistics("сьогодні"); assertEquals(50.0,r.getCompletionPercentage()); assertEquals(1,r.getId());
    }
    @Test @DisplayName("Запис зберігає дату, період і коментар")
    void completionRecordDetails() {
        RegisteredUser u=user(); Category c=new Category(IDS.incrementAndGet(),"Звички",""); Habit h=u.createHabit("Вода","","щодня",c,"record-period");
        CompletionRecord r=h.markCompleted("record-details",h.getCurrentPeriodId()); r.addComment("Виконано після прогулянки");
        assertNotNull(r.getDate()); assertEquals(h,r.getHabit()); assertTrue(r.isCompleted()); assertEquals("Виконано після прогулянки",r.getComment()); r.cancelExecution(); assertFalse(r.isCompleted());
    }
}
