package ua.ztu.mapz.habittracker.app;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Точка входу серверного застосунку Java 21 / Spring Boot з ЛР9. */
@SpringBootApplication
public class HabitTrackerApp {
    public static void main(String[] args) { SpringApplication.run(HabitTrackerApp.class, args); }

    @Bean
    CommandLineRunner initializeDatabase(JdbcEventLog eventLog) {
        return args -> { eventLog.waitForDatabase(); eventLog.initialize(); };
    }
}
