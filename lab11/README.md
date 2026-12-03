# HabitTracker - лабораторна робота 11

![Java 21](https://img.shields.io/badge/Java-21-blue?logo=openjdk&logoColor=white)
![Spring Boot 3.4.2](https://img.shields.io/badge/Spring%20Boot-3.4.2-6DB33F?logo=springboot&logoColor=white)
![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![GitLab CI](https://img.shields.io/badge/GitLab%20CI-pipeline%20not%20run-lightgrey?logo=gitlab)

Навчальний репозиторій із Java-кодом і тестами, створеними на основі моделей HabitTracker. Предметна область і технології узгоджені з лабораторними роботами 01–10.

## Склад репозиторію

```text
lab11/
├── lab11_report.md                         звіт і опис всього репозиторію
├── AGENTS.md                         правила для ШІ-агента HabitTracker
├── README.md
├── pom.xml                           Java 21, Spring Boot, MySQL, JUnit 5, JaCoCo
├── Dockerfile                        багатоетапне збирання застосунку
├── docker-compose.yml                сервіси app + MySQL
├── .gitlab-ci.yml                    конвеєр build → test → deploy
├── .env.example                      приклад локальних змінних середовища
├── .gitignore
├── models/                           джерела істини з лабораторних 2–10
│   ├── ADR-001_модульний_моноліт.md
│   ├── lab02_classes.puml
│   ├── lab04_activity_diagram.puml
│   ├── lab05_state_diagram.puml
│   ├── lab7_specification_Z.txt
│   ├── lab8_static_model.als
│   ├── lab8_dynamics_model.als
│   ├── lab9_diagram_containers.puml
│   ├── lab9_diagram_module.puml
│   ├── lab10_diagram_state_numbered.puml
│   ├── lab10_process.bpmn
│   ├── lab10_diagram_BPMN.svg
│   ├── lab10_test_cases.csv
│   └── diagrams/                     SVG-експорти діаграм PlantUML
│       ├── lab02_classes.svg
│       ├── lab04_activity_diagram.svg
│       ├── lab05_state_diagram.svg
│       ├── lab9_diagram_containers.svg
│       ├── lab9_diagram_module.svg
│       └── lab10_diagram_state_numbered.svg
├── docs/
│   ├── screenshots/                 скріншоти тестів
│   ├── ai_protocol.md               завдання ШІ, результати та дефекти
│   ├── model_changes.md             розбіжності й пропозиції до моделей
│   ├── traceability.md               модель → код → тест
│   ├── lab11_diagram_deployment.puml
│   └── lab11_diagram_deployment.svg  векторний експорт діаграми розгортання
└── src/
    ├── main/java/ua/ztu/mapz/habittracker/
    │   ├── domain/                   класи предметної області й машина станів
    │   └── app/                      Spring Boot вебчастина та робота з MySQL
    ├── main/resources/templates/
    │   └── index.html                стартова сторінка HabitTracker
    └── test/java/ua/ztu/mapz/habittracker/
        ├── domain/                   тести моделей і переходів станів
        └── app/                      тести сценарію створення звички
```

## Локальна перевірка

Потрібні JDK 21 або новіший, Maven 3.9 та Docker Desktop.

```bash
mvn verify
```

Звіт JUnit створюється у `target/surefire-reports/`, JaCoCo - у `target/site/jacoco/`.

Для запуску контейнерів створіть `.env` на основі `.env.example`, задайте власні паролі та виконайте:

```bash
docker compose up --build
curl http://localhost:8080/health
curl -X POST 'http://localhost:8080/events?habitId=demo&event=CREATED'
curl 'http://localhost:8080/events?habitId=demo'
```

Spring Boot сторінка `/` і endpoint `/health` відповідають стеку контейнерної діаграми ЛР9. `/events` є простим smoke-test для JDBC-з'єднання та запису в MySQL. Машина станів і сценарій створення перевіряються JUnit-тестами.

## Діаграма розгортання

![Діаграма розгортання](docs/lab11_diagram_deployment.svg)

## SVG-діаграми моделей

- [Діаграма класів ЛР2](models/diagrams/lab02_classes.svg)
- [Діаграма діяльності ЛР4](models/diagrams/lab04_activity_diagram.svg)
- [Діаграма станів ЛР5](models/diagrams/lab05_state_diagram.svg)
- [Діаграма контейнерів ЛР9](models/diagrams/lab9_diagram_containers.svg)
- [Діаграма модулів ЛР9](models/diagrams/lab9_diagram_module.svg)
- [Нумерована діаграма станів ЛР10](models/diagrams/lab10_diagram_state_numbered.svg)
- [Діаграма BPMN ЛР10](models/lab10_diagram_BPMN.svg)

## GitLab CI/CD

У GitLab CI/CD Variables проєкту задати `MYSQL_PASSWORD` і `MYSQL_ROOT_PASSWORD` (masked, protected для основної гілки). Для завдання `deploy_review` потрібен GitLab Runner із Docker executor та `privileged = true` для Docker-in-Docker. Пайплайн збирає код, публікує звіт JUnit і покриття JaCoCo, після чого піднімає MySQL та застосунок і перевіряє `/health` та збереження події.

Файл `.gitlab-ci.yml` підготовлений. Pipeline запуститься після push коду до GitLab-проєкту та налаштування runner і CI-змінних.