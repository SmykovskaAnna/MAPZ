package ua.ztu.mapz.habittracker.app;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Thymeleaf сторінка підтверджує наявність вебінтерфейсу з контейнерної моделі ЛР9. */
@Controller
public final class HabitPageController {
    @GetMapping("/")
    public String home() { return "index"; }
}
