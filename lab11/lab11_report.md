# Лабораторна робота №11
## Генерування коду з моделей за допомогою ШІ-агента та конвеєр CI/CD
 
**Студентка:** Смиковська Анна Володимирівна, ЗІПЗ-23-1  

**Система:** HabitTracker

**GitLab:** [GitLab](https://git.ztu.edu.ua/ipz/2023-2027/zipz-23-1/smykovska-anna/MAPZ.git)

## 1. Мета роботи

Навчитися перетворювати моделі курсового завдання на працездатний код за допомогою інструментів штучного інтелекту (**ШІ**) Google, зберігаючи **моделі джерелом істини**. Для цього потрібно зібрати всі артефакти попередніх робіт в одному репозиторії на git.ztu.edu.ua, сформулювати правила для ШІ-агента й згенерувати Java-код за діаграмою класів і діаграмою станів. Тест-кейси Лаб. 10 треба перетворити на автоматизовані тести JUnit, а розгортання змоделювати контейнерами Docker за діаграмою контейнерів Лаб. 9. Збирання, тестування й тестове розгортання має виконувати конвеєр **CI/CD** (*Continuous Integration / Continuous Delivery* — безперервна інтеграція та безперервна доставка) GitLab. Кожен згенерований елемент коду має бути простежено до елемента моделі й перевірено тестом.

## 2. Структура проєкту

Робоча копія проєкту створена в каталозі `lab11/`. У `models/` покладені діаграма класів ЛР2, діяльності ЛР4, станів ЛР5, Z-специфікація ЛР7, статична й динамічна Alloy-моделі ЛР8, діаграми контейнерів і модулів ЛР9, ADR, BPMN і CSV ЛР10. Повний перелік файлів є в [README](README.md).

Правила джерел істини, мапінгу моделей, іменування й перевірки зібрані в [AGENTS.md](AGENTS.md).

### 2.1. Текст `AGENTS.md`

```markdown
# Правила для ШІ-агента - HabitTracker, Лабораторна робота 11

Цей файл є інструкцією для агентів, які надалі працюватимуть із цим проєктом. Файли в `models/` - джерела істини предметної області.

## Джерела істини

| Джерело | Визначає |
|---|---|
| `models/lab02_classes.puml` | Класи, атрибути, методи, зв'язки та множинності |
| `models/lab04_activity_diagram.puml` | Послідовність дій і розгалуження сценаріїв, звіряти бізнес-процес із BPMN ЛР10 |
| `models/lab05_state_diagram.puml`, `models/lab10_diagram_state_numbered.puml` | Стани, переходи, охоронні умови, внутрішні дії, історію |
| `models/lab7_specification_Z.txt` | Передумови операцій, записи, періоди та результат відмови |
| `models/lab8_static_model.als`, `models/lab8_dynamics_model.als` | Інваріанти, композицію та поведінку трас |
| `models/lab9_diagram_containers.puml`, `models/lab9_diagram_module.puml` | Java 21, вебзастосунок, MySQL, модульний моноліт і зовнішній сервіс сповіщень |
| `models/lab10_process.bpmn`, `models/lab10_test_cases.csv` | Сценарій створення та джерело тестів ТК-01–ТК-25 |

## Правила реалізації

- Java 21, Maven, базовий пакет `ua.ztu.mapz.habittracker`, Java-ідентифікатори англійською, повідомлення - українською.
- Моделі не переписувати мовчки. Якщо виявлено розбіжність, зафіксувати її і запропонувати окреме уточнення.
- Кожен перехід станів має номер у Javadoc. Заборонена подія кидає `TransitionRejectedException` без зміни стану.
- Зберігати стан історії під час паузи, внутрішній перехід прогресу не запускає entry/exit.
- Перед зміною стану перевіряти всі передумови, після невдалого виклику об'єкт лишається незмінним.
- Тести походять із CSV ЛР10 і моделей, а не з припущень про бажану реалізацію. Для кожного CSV рядка потрібен тест із `@DisplayName("ТК-NN …")`.
- Паролі й токени не додавати до коду, compose-файлу або CI. Дані БД отримувати через змінні середовища.
- Зберігати напрямки залежностей без циклів на рівні модулів, нові сутності документувати в `docs/traceability.md`.

## Перевірки перед комітом

1. `mvn verify` - тести JUnit і звіт JaCoCo.
2. Звірити переходи та інваріанти з `models/` і простежуваністю.
3. `docker compose config` і `docker compose up --build`, перевірити `/health` та запис події в MySQL.
4. Переглянути `.gitlab-ci.yml`, щоб були звіт JUnit, покриття та smoke test.
```

## 3. Код із моделей

У `src/main/java/ua/ztu/mapz/habittracker/domain/` реалізовані всі класи та інтерфейс діаграми ЛР2: `User`, `RegisteredUser`, `Habit`, `Category`, `CompletionRecord`, `Reminder`, `Goal`, `AnalyticsReport`, `ProgressTracking`. Типи стану й подій оформлені enum-класами.

`Habit` реалізує T1–T8 і внутрішній перехід I1. T4 зберігає активний підстан в `historyState`, T5 повертає його й очищує історію. T3 має охорону `δ ≤ 0` і вимагає новий ідентифікатор періоду. Заборонені переходи кидають `TransitionRejectedException` без зміни стану. Додані перевірки: максимум один запис на звичку за період, унікальність ID запису, стан «Період виконано» лише після створення поточного запису, та коректність історії паузи.

`HabitCreationWorkflow` відтворює основні гілки BPMN: валідацію, до трьох спроб, тайм-аут виправлення та опційне нагадування. Якщо сервіс не підтверджує його реєстрацію, нагадування позначається для повторної спроби.

### 3.1. Приклади відповідності коду моделям

**T4–T5: пауза з поверненням до попереднього підстану.** У [діаграмі станів ЛР5](models/lab05_state_diagram.puml) і [нумерованій діаграмі ЛР10](models/lab10_diagram_state_numbered.puml) перехід до «Призупинена» зберігає історичний підстан `H`, а відновлення повертає до нього. Це реалізовано у [`Habit.pause()` і `Habit.resume()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java#L62-L76):

```java
historyState = state;
changeState(HabitState.PAUSED);
// ...
HabitState restore = historyState;
historyState = null;
changeState(restore);
```

Відповідні перевірки — ТК-06 і ТК-07 у `HabitStateMachineTest`.

**T3: початок нового періоду.** [Діаграма ЛР5](models/lab05_state_diagram.puml) текстово вимагає, щоб настав новий період; Z-специфікація вимагає відмінний ID, а ТК-03–ТК-05 ЛР10 задають часову межу. Метод [`Habit.startNewPeriod()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java#L52-L60) перевіряє обидві умови:

```java
if (deltaMinutes > 0) throw new IllegalArgumentException("Новий період ще не настав (δ > 0)");
if (newPeriodId == null || newPeriodId.isBlank() || newPeriodId.equals(currentPeriodId))
    throw new IllegalArgumentException("Новий період має відрізнятися від поточного");
```

Розбіжність між моделями описано як М2 у таблиці розділу 8; її остаточне формулювання потрібно погодити з викладачем.

**Сценарій створення звички.** [BPMN ЛР10](models/lab10_process.bpmn) передбачає повторні спроби заповнення форми та опційне налаштування нагадування. Цикл і ліміт спроб реалізовані в [`HabitCreationWorkflow.create()`](src/main/java/ua/ztu/mapz/habittracker/app/HabitCreationWorkflow.java#L25-L48):

```java
for (Form form : submissions) {
    if (tries == 3) break;
    tries++;
    if (form != null && form.valid()) {
        Habit habit = owner.createHabit(form.name(), form.description(), form.periodicity(), category,
                "period-" + System.nanoTime());
    }
}
if (tries >= 3) return new Result(Status.REJECTED, null, null, tries);
```

Якщо сервіс не підтверджує нагадування, воно позначається для повторної спроби реєстрації. Ці гілки перевіряються ТК-20–ТК-25 у `HabitCreationWorkflowTest`.

## 4. Тести

CSV ЛР10 містить 25 тест-кейсів, усі вони мають окремий JUnit-тест із `@DisplayName("ТК-NN …")`. Додано параметризовану перевірку всіх **39** заборонених комбінацій стану та події, чотири тести інваріантів і шість перевірок асоціацій та класів.

Файли тестів:

- `src/test/java/ua/ztu/mapz/habittracker/domain/HabitStateMachineTest.java`
- `src/test/java/ua/ztu/mapz/habittracker/domain/DomainModelTest.java`
- `src/test/java/ua/ztu/mapz/habittracker/app/HabitCreationWorkflowTest.java`

Запуск: `mvn verify`. Звіт JUnit: `target/surefire-reports/`, покриття JaCoCo: `target/site/jacoco/`.

Збережені попередні XML-звіти містять **74 тести без помилок і збоїв**, а звіт JaCoCo показує **67,7% покриття (203 із 300 рядків)**. Повторний запуск `mvn -o verify` у цьому середовищі завершився до запуску тестів: в офлайн-кеші відсутні залежності JaCoCo/Surefire.

## 5. Розгортання

Застосунок використовує Java 21, Spring Boot/Thymeleaf і MySQL відповідно до контейнерної діаграми ЛР9. Dockerfile використовує два етапи: Maven/JDK 21 для складання та JRE 21 для запуску. `docker-compose.yml` містить `app` і MySQL 8.4, перевірки здоров'я обох сервісів і volume для даних. Паролі беруться зі змінних `MYSQL_PASSWORD` та `MYSQL_ROOT_PASSWORD`, файл `.env` виключено з Git.

Spring Boot вебчастина має сторінку `/`, endpoint `/health` і `/events`, останній використовується для smoke test, який перевіряє запис події в MySQL. Діаграма розгортання створена за файлом, наданим разом із завданням, але технології адаптовані до HabitTracker і ЛР9: Java 21, Spring Boot/Thymeleaf, MySQL та модульний моноліт.

### 5.1 PlantUML-код

Файл джерела: [`docs/lab11_diagram_deployment.puml`](docs/lab11_diagram_deployment.puml). Векторний експорт: [`docs/lab11_diagram_deployment.svg`](docs/lab11_diagram_deployment.svg). Діаграми попередніх лабораторних експортовані в `models/diagrams/`.

```plantuml
@startuml
title Розгортання HabitTracker: робоче місце, GitLab CI/CD і review-середовище
skinparam defaultFontName "DejaVu Sans"
skinparam shadowing false
skinparam nodeBackgroundColor #F5F9FF
skinparam nodeBorderColor #2F6DB5
skinparam artifactBackgroundColor #FFFDF4
skinparam databaseBackgroundColor #E9F6E9

node "Компʼютер студентки" as workstation <<device>> {
  node "VS Code / ChatGPT" as ide <<executionEnvironment>> {
    artifact "репозиторій: models/, src/,\nAGENTS.md, Dockerfile,\ndocker-compose.yml, .gitlab-ci.yml" as source
  }
}

cloud "ChatGPT (OpenAI)" as chatgpt

node "git.ztu.edu.ua" as gitlab <<server>> {
  artifact "Git-репозиторій HabitTracker" as origin
  artifact "Конвеєр CI/CD\n(build → test → deploy)" as pipeline
  database "Container Registry\n(за наявності)" as registry
}

node "GitLab Runner" as runner <<device>> {
  node "Docker executor" as executor <<executionEnvironment>> {
    artifact "maven:3.9-eclipse-temurin-21\n(збирання, JUnit, JaCoCo)" as maven
    artifact "docker:27 + dind\n(smoke test розгортання)" as dind
  }
}

node "Review / staging" as staging <<device>> {
  node "Docker Engine" as engine <<executionEnvironment>> {
    node "контейнер app" as app <<container>> {
      artifact "habittracker.jar\n(Java 21)" as jar
    }
    node "контейнер db" as db <<container>> {
      database "MySQL 8\nсхема habittracker" as mysql
    }
  }
}

ide ..> chatgpt : запити агента / чату (HTTPS)
source --> origin : git push (HTTPS / SSH)
origin --> pipeline : запуск за комітом
pipeline --> runner : jobs
dind ..> registry : docker push (якщо доступний)
dind --> app : docker compose up --build
registry ..> app : docker pull
jar --> mysql : JDBC, TCP 3306
@enduml
```

### 5.2. `Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q verify

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /src/target/habittracker.jar /app/habittracker.jar
RUN addgroup -S app && adduser -S app -G app
USER app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -qO- http://localhost:8080/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/habittracker.jar"]
```

### 5.3. `docker-compose.yml`

```yaml
services:
  db:
    image: mysql:8.4
    environment:
      MYSQL_DATABASE: habittracker
      MYSQL_USER: habittracker
      MYSQL_PASSWORD: ${MYSQL_PASSWORD:?Set MYSQL_PASSWORD}
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:?Set MYSQL_ROOT_PASSWORD}
    volumes:
      - mysql-data:/var/lib/mysql
    healthcheck:
      test: ["CMD-SHELL", "mysqladmin ping -h localhost -u$${MYSQL_USER} -p$${MYSQL_PASSWORD} --silent"]
      interval: 5s
      timeout: 3s
      retries: 20
  app:
    build: .
    environment:
      DB_URL: jdbc:mysql://db:3306/habittracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      DB_USER: habittracker
      DB_PASSWORD: ${MYSQL_PASSWORD:?Set MYSQL_PASSWORD}
      SERVER_PORT: "8080"
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy
    healthcheck:
      test: ["CMD-SHELL", "wget -qO- http://localhost:8080/health >/dev/null"]
      interval: 10s
      timeout: 3s
      retries: 10
volumes:
  mysql-data:
```

**Результат локального smoke test:** `docker compose config -q` пройшов

## 6. CI/CD

Файл [.gitlab-ci.yml](.gitlab-ci.yml) має три етапи:

1. `build` - компіляція Java-коду;
2. `test` - `mvn verify`, звіт JUnit, JaCoCo та відсоток покриття;
3. `deploy` - запуск Compose у Docker-in-Docker, перевірка `/health` і запису/читання події.

Для запуску в GitLab потрібні CI/CD Variables `MYSQL_PASSWORD` і `MYSQL_ROOT_PASSWORD` та Docker Runner з `privileged = true`.

Нижче наведений фактичний вміст `.gitlab-ci.yml`:

```yaml
stages: [build, test, deploy]

variables:
  MAVEN_OPTS: "-Dmaven.repo.local=$CI_PROJECT_DIR/.m2/repository"
  MAVEN_CLI_OPTS: "--batch-mode --errors --no-transfer-progress"
  MYSQL_DATABASE: habittracker
  MYSQL_USER: habittracker
  DB_URL: jdbc:mysql://db:3306/habittracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
  DB_USER: habittracker

default:
  image: maven:3.9-eclipse-temurin-21
  cache:
    key: maven-$CI_COMMIT_REF_SLUG
    paths: [.m2/repository]

build:
  stage: build
  script:
    - mvn $MAVEN_CLI_OPTS -DskipTests compile

test:
  stage: test
  script:
    - mvn $MAVEN_CLI_OPTS verify
    - |
      awk -F, 'NR>1 {m+=$8; c+=$9} END {if (m+c>0) printf "Line coverage: %.1f%%\n", 100*c/(m+c); else exit 1}' target/site/jacoco/jacoco.csv
  coverage: '/Line coverage: (\d+\.\d+)%/'
  artifacts:
    when: always
    reports:
      junit: target/surefire-reports/TEST-*.xml
    paths: [target/site/jacoco/, target/habittracker.jar]
    expire_in: 1 week

deploy_review:
  stage: deploy
  image: docker:27-cli
  services:
    - name: docker:27-dind
      alias: docker
  variables:
    DOCKER_HOST: tcp://docker:2376
    DOCKER_TLS_CERTDIR: /certs
  environment:
    name: review
  before_script:
    - apk add --no-cache docker-cli-compose
  script:
    - docker compose up -d --build
    - |
      ready=0
      for i in $(seq 1 40); do
        if docker compose exec -T app wget -qO- http://localhost:8080/health >/dev/null; then
          ready=1
          break
        fi
        sleep 2
      done
      test "$ready" -eq 1
    - docker compose exec -T app wget -qO- --post-data='' 'http://localhost:8080/events?habitId=ci-smoke&event=STARTED'
    - docker compose exec -T app sh -c "wget -qO- 'http://localhost:8080/events?habitId=ci-smoke' | grep -q STARTED"
    - docker compose logs app
  after_script:
    - docker compose down -v
```

## 7. Простежуваність

Таблиця [«модель → код → тест»](docs/traceability.md) містить 28 рядків для класів, асоціацій, переходів, інваріантів, BPMN і контейнерів.

## 8. Протокол ШІ та розбіжності моделей

Нижче наведено короткий зміст завдань агенту, а не дослівну стенограму повідомлень. Очікувану поведінку визначали моделі HabitTracker.

Окремі файли за структурою еталонного проєкту: [протокол використання ШІ](docs/ai_protocol.md) та [розбіжності «модель — код»](docs/model_changes.md). У протоколі зафіксовано конкретні завдання, результат, спосіб перевірки й п'ять кодових дефектів; у файлі розбіжностей — п'ять пропозицій щодо узгодження моделей.

| Завдання агенту | Результат | Як перевірено |
|---|---|---|
| Підготувати структуру репозиторію ЛР11 для HabitTracker `` | Java/Maven-структура, `models/`, `docs/`, `src/`, Docker і CI конфігурації | Зіставлено з вимогами ЛР11 та моделями |
| Перенести класи й зв'язки діаграми ЛР2 у Java | Доменні класи HabitTracker та `ProgressTracking` | Зіставлено з `models/lab02_classes.puml`, тестами `DomainModelTest` і таблицею простежуваності |
| Реалізувати T1–T8 та I1 за ЛР5 і Z ЛР7, включно з передумовами й прихованими шляхами | Машина станів `Habit`, `historyState`, `TransitionRejectedException` | Зіставлено з моделями ЛР5/ЛР7 і тестами переходів та заборонених шляхів |
| Додати формальні інваріанти з Z ЛР7 та Alloy ЛР8 | Перевірки у `Habit`, `CompletionRecord`, `Goal` | Перевірено тестами у `HabitStateMachineTest` і `DomainModelTest` |
| Відтворити BPMN та перетворити всі тест-кейси ЛР10 на JUnit 5 | `HabitCreationWorkflow` і тести ТК-01–ТК-25 | Зіставлено CSV та BPMN з JUnit `@DisplayName` |
| Підготувати Docker/Compose і GitLab CI для Java/MySQL | Dockerfile, Compose, стадії build/test/deploy | `docker compose config -q` успішний |
| Скласти простежуваність та зафіксувати розбіжності моделей | 28-рядкова таблиця і пропозиції M1–M5 | Зіставлено моделі з кодом і тестами; моделі попередніх лабораторних не змінювалися |

### Кодові дефекти, знайдені під час перевірки результату ШІ

Нижче окремо наведено **п'ять дефектів логіки згенерованої реалізації**. Кожен пункт стосується поведінки Java-коду, має посилання на місце реалізації та спосіб перевірки.

| № | Дефект у коді до виправлення | Як виявлено | Виправлення та перевірка |
|---|---|---|---|
| К1 | T3 міг почати новий період до настання його часової межі | Зіставлення охорони T3 у [ЛР5](models/lab05_state_diagram.puml) із граничним ТК-05 (`δ=+1`) у [тестах](src/test/java/ua/ztu/mapz/habittracker/domain/HabitStateMachineTest.java) | [`Habit.startNewPeriod()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java) відхиляє `deltaMinutes > 0`; ТК-05 підтверджує виняток і незмінність стану та ID періоду |
| К2 | T3 міг прийняти порожній або той самий ID періоду, через що періоди не розрізнялися | Зіставлення передумови Z ЛР7 про новий період із методом `startNewPeriod()` | Метод [`Habit.startNewPeriod()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java) відхиляє `null`, порожній та поточний ID до зміни об'єкта; цю охорону перевірено переглядом коду |
| К3 | Пауза могла втратити підстан, і після відновлення звичка поверталася б не в той стан | Звірка переходів T4/T5 [діаграми ЛР5](models/lab05_state_diagram.puml) з послідовністю дій | [`Habit.pause()` і `Habit.resume()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java) зберігають/відновлюють історію; покрито ТК-06 і ТК-07 у [тестах](src/test/java/ua/ztu/mapz/habittracker/domain/HabitStateMachineTest.java) |
| К4 | Одна звичка могла отримати кілька записів виконання за той самий період | Перевірка інваріанта Z ЛР7 та повторного виклику операції завершення | [`Habit.markCompleted()`](src/main/java/ua/ztu/mapz/habittracker/domain/Habit.java) перевіряє наявність запису за період; покрито `invariantOneRecordPerPeriod()` у [тестах](src/test/java/ua/ztu/mapz/habittracker/domain/HabitStateMachineTest.java) |
| К5 | Той самий ID запису міг бути повторно призначений іншому запису | Перевірка передумови унікальності ID та спроби створити два записи з однаковим ID | [`CompletionRecord`](src/main/java/ua/ztu/mapz/habittracker/domain/CompletionRecord.java) відхиляє вже використаний ID; покрито `invariantUniqueRecordId()` у [тестах](src/test/java/ua/ztu/mapz/habittracker/domain/HabitStateMachineTest.java) |

### Окремі помилки документації, знайдені під час рев'ю

Ці пункти виправлені, але **не зараховуються** до п'яти дефектів коду з таблиці вище.

| № | Помилка документації | Як виявлено | Виправлення |
|---|---|---|---|
| Д1 | У `AGENTS.md` була помилкова назва `lab05_state_digram.puml` | Зіставлення посилань із файлами у `models/` | Назву виправлено |
| Д2 | Дерево README містило неточні назви моделей | Зіставлення дерева з переліком фактичних файлів | Назви README виправлено |
| Д3 | Звіт посилався на відсутній окремий файл розбіжностей | Перевірка `docs/` і цільових посилань | Додано [`docs/model_changes.md`](docs/model_changes.md), посилання тепер веде на наявний файл |

Під час перевірки виявили неоднозначності T1, T3 і T7 та розбіжність ТК-17 зі станом, з якого починається T3. Їх виявлено зіставленням діаграм, Z-специфікації, BPMN і CSV ЛР10; рішення та пропозиції наведено в таблиці нижче. Наприклад, діаграма T3 текстово вимагає настання нового періоду, Z — відмінного ID, а ТК-03–ТК-05 задають часову межу `δ ≤ 0`. Тому реалізацію перевіряли граничними тестами й не змінювали вихідні моделі мовчки.

| № | Розбіжність | Як поводиться код | Пропозиція щодо моделі |
|---|---|---|---|
| М1 | ЛР5 показує T1 `створити()` з Чернетки до Активної; Z ЛР7 окремо визначає створення Чернетки й активацію | `create()` переводить звичку з Чернетки в Очікує; BPMN має створення й подальшу активацію | Уточнити T1 як окремі кроки створення та активації |
| М2 | Умова T3 текстова в ЛР5, Z вимагає відмінний ID, ТК-03–05 задають `δ ≤ 0` | Перевіряються новий ID і `deltaMinutes <= 0` | Додати формальну умову `[δ ≤ 0 ∧ newPeriodId ≠ currentPeriodId]` до ЛР5 |
| М3 | ЛР5 повертає T7 до історичного підстану, Z вимагає новий період | Відновлення з архіву створює новий період і входить у Очікує | Уточнити параметр або дію переходу T7 на діаграмі |
| М4 | ТК-17 перевіряє новий період зі стану Очікує, а T3 на ЛР5 починається з Період виконано | T3 зі стану Очікує відхиляється | Уточнити ТК-17 як перевірку забороненого виклику T3 зі стану Очікує |
| М5 | ЛР2 задає `статус: String`, поведінкові моделі обмежують набір станів | У коді використано `HabitState`, `getStatus()` повертає рядкове подання | Замінити тип статусу в ЛР2 на enum `HabitState` |

### Роль людини та перевірка результатів ШІ

ШІ допомагав переносити вимоги моделей у код, тестові шаблони й конфігурації. Результати звірялися з діаграмами, Z/Alloy-специфікаціями та CSV ЛР10. Детальний [протокол ШІ](docs/ai_protocol.md) фіксує завдання, результати й перевірки; [таблиця простежуваності](docs/traceability.md) пов'язує моделі з кодом і тестами; [розбіжності й пропозиції](docs/model_changes.md) наведені окремим файлом.

## 9. Висновок

Підготовлено Java-проєкт HabitTracker, що включає класи ЛР2, реалізацію машини станів ЛР5, перевірки інваріантів, JUnit-тести з ЛР10, Docker-конфігурацію, діаграму розгортання і триетапний GitLab pipeline. ШІ прискорив перенесення моделей у повторюваний код і підготовку тестових та конфігураційних шаблонів. Водночас його початкові пропозиції не можна було приймати без звірки: зокрема, вимоги T3 у діаграмі станів, Z-специфікації та тест-кейсах виявилися неоднозначними. Це знайшли, зіставивши текст моделей із кодом і граничними тестами; питання зафіксовано як М2, а не приховано вибором однієї інтерпретації. Інші помилки й ризики перевірялися тестами та звіркою переходів і передумов із моделями. Моделі допомогли локалізувати такі розбіжності до конкретних станів, переходів та інваріантів.