# Простежуваність «модель → код → тест»

| № | Елемент моделі | Код | Перевірка |
|---:|---|---|---|
| 1 | Абстрактний `Користувач` | `domain.User` | Перевірки конструктора в `User` |
| 2 | `ЗареєстрованийКористувач` успадковує користувача | `domain.RegisteredUser extends User` | ТК-20, ТК-21 |
| 3 | Реєстрація та вхід | `RegisteredUser.register/login` | Тест інваріантів/облікового запису |
| 4 | Користувач має 0..* звичок | `RegisteredUser.habits`, `Habit.owner` | ТК-01; ТК-10–ТК-14 |
| 5 | Створення звички | `RegisteredUser.createHabit`, `Habit.create` | ТК-01, ТК-20–ТК-22 |
| 6 | Категорія агрегує звички | `Category.habits`, `Habit.category` | ТК-01; тест асоціації |
| 7 | Композиція звички із записами | `Habit.records`, `CompletionRecord.habit` | ТК-02; інваріант запису |
| 8 | Один запис для пари звичка/період | `Habit.markCompleted` | Інваріант «один запис за період» |
| 9 | Ін'єктивність ID запису з Z | `CompletionRecord.USED_IDS` | Інваріант унікального ID |
| 10 | Стан Чернетка | `HabitState.DRAFT` | ТК-01, ТК-10, ТК-15 |
| 11 | T1 створити: Чернетка → Активна/Очікує | `Habit.create` | ТК-01 |
| 12 | T2 очікує → період виконано | `Habit.markCompleted` | ТК-02 |
| 13 | T3 новий період, δ ≤ 0 | `Habit.startNewPeriod` | ТК-03, ТК-04, ТК-05 |
| 14 | T4 активний → призупинений, зберегти H | `Habit.pause/historyState` | ТК-06, ТК-07; інваріант історії |
| 15 | T5 призупинений → збережений підстан | `Habit.resume` | ТК-06, ТК-07 |
| 16 | T6 активний → архівований | `Habit.archive` | ТК-08, ТК-09 |
| 17 | T7 архівований → активний з новим періодом | `Habit.restoreFromArchive` | ТК-08, ТК-09 |
| 18 | T8 видалити з незавершених станів | `Habit.delete`, `HabitState.DELETED` | ТК-10–ТК-14 |
| 19 | I1 внутрішня дія прогресу | `Habit.getProgress/update(GET_PROGRESS)` | ТК-19; приховані шляхи |
| 20 | Заборонена подія не змінює стан | `TransitionRejectedException` | 39 параметризованих прихованих шляхів |
| 21 | Інтерфейс прогресу | `ProgressTracking`, `Habit`, `Goal` | ТК-19; тести інваріантів |
| 22 | Ціль: цільове й поточне значення | `Goal.updateProgress/checkAchievement` | Тест меж значення цілі |
| 23 | Нагадування звички та власника | `Reminder`, списки в `Habit`/`RegisteredUser` | ТК-21, ТК-24, ТК-25 |
| 24 | Формування аналітичного звіту | `AnalyticsReport`, `RegisteredUser.viewStatistics` | Тест агрегації станів звичок |
| 25 | BPMN: перевірка форми, ліміт 3, тайм-аут 15 хв | `HabitCreationWorkflow` | ТК-20–ТК-23 |
| 26 | BPMN: опційне нагадування і тайм-аут 30 с | `HabitCreationWorkflow`, `Reminder.markPendingRetry` | ТК-24, ТК-25 |
| 27 | Серверний застосунок і MySQL із ЛР9 | `HabitTrackerApp`, `JdbcEventLog`, Docker Compose | Smoke test у `deploy_review` |
| 28 | Захист від некоректних значень цілі | `Goal` constructor/updateProgress | Тест інваріантів |