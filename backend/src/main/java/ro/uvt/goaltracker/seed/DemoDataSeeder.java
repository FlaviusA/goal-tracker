package ro.uvt.goaltracker.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.goal.Goal;
import ro.uvt.goaltracker.goal.GoalRepository;
import ro.uvt.goaltracker.task.Task;
import ro.uvt.goaltracker.task.TaskPriority;
import ro.uvt.goaltracker.task.TaskRepository;
import ro.uvt.goaltracker.task.TaskStatus;
import ro.uvt.goaltracker.time.TimeEntry;
import ro.uvt.goaltracker.time.TimeEntryRepository;
import ro.uvt.goaltracker.user.User;
import ro.uvt.goaltracker.user.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Creează contul demonstrativ și date de probă la prima pornire (bază de date goală).
 * Datele sunt relative la data curentă, ca statisticile să arate activitate în lunile recente.
 * Se dezactivează cu app.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@goaltracker.ro";
    public static final String DEMO_PASSWORD = "demo1234";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final GoalRepository goals;
    private final TaskRepository tasks;
    private final TimeEntryRepository entries;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository users, GoalRepository goals, TaskRepository tasks,
                          TimeEntryRepository entries, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.goals = goals;
        this.tasks = tasks;
        this.entries = entries;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        User user = users.save(new User(DEMO_EMAIL, passwordEncoder.encode(DEMO_PASSWORD)));

        Goal thesis = goal(user, "Licență", "Lucrarea de licență: documentare, implementare și redactare.",
                today.plusMonths(7), today.minusMonths(4));
        done(user, thesis, "Alege tema și coordonatorul", TaskPriority.HIGH, 60, today.minusMonths(4).plusDays(5), 50);
        done(user, thesis, "Documentare: 10 articole", TaskPriority.MEDIUM, 600, today.minusMonths(3).plusDays(2), 340, 280);
        done(user, thesis, "Scrie capitolul 1", TaskPriority.HIGH, 240, today.minusMonths(2).plusDays(10), 180, 120);
        done(user, thesis, "Prototip aplicație", TaskPriority.HIGH, 900, today.minusMonths(1).plusDays(3), 300, 320, 260);
        Task chapter2 = task(thesis, "Scrie capitolul 2", TaskPriority.HIGH, 360, today);
        chapter2.changeStatus(TaskStatus.IN_PROGRESS, LocalDateTime.now());
        session(user, chapter2, today.minusDays(2).atTime(18, 0), 70);
        session(user, chapter2, today.minusDays(1).atTime(17, 30), 50);
        task(thesis, "Bibliografie", TaskPriority.LOW, 120, today.plusDays(20));

        Goal english = goal(user, "Engleză B2", "Pregătire pentru examenul Cambridge B2 First.",
                today.plusMonths(3), today.minusMonths(3));
        done(user, english, "Vocabular unitățile 1-3", TaskPriority.MEDIUM, 120, today.minusMonths(3).plusDays(12), 90, 45);
        done(user, english, "Test de practică Reading", TaskPriority.MEDIUM, 75, today.minusMonths(1).plusDays(15), 80);
        done(user, english, "Vocabular unitatea 4", TaskPriority.LOW, 60, today.minusDays(3), 55);
        task(english, "Eseu Writing Part 1", TaskPriority.HIGH, 90, today.minusDays(2));
        task(english, "Test de practică Listening", TaskPriority.MEDIUM, 60, today);

        Goal sport = goal(user, "Alergare 10 km", "Antrenament pentru crosul universitar.",
                today.plusMonths(2), today.minusMonths(2));
        done(user, sport, "Alergare 5 km sub 30 min", TaskPriority.MEDIUM, 45, today.minusMonths(2).plusDays(8), 32);
        done(user, sport, "Alergare 7 km", TaskPriority.MEDIUM, 60, today.minusMonths(1).plusDays(20), 48);
        task(sport, "Alergare 10 km", TaskPriority.HIGH, 75, today.plusDays(30));

        log.info("Date demonstrative create. Cont: {} / {}", DEMO_EMAIL, DEMO_PASSWORD);
    }

    private Goal goal(User user, String title, String description, LocalDate due, LocalDate created) {
        Goal g = new Goal(user, title);
        g.setDescription(description);
        g.setDueDate(due);
        g.setCreatedAt(created.atTime(9, 0));
        return goals.save(g);
    }

    private Task task(Goal goal, String title, TaskPriority priority, int estimated, LocalDate due) {
        Task t = new Task(goal, title);
        t.setPriority(priority);
        t.setEstimatedMinutes(estimated);
        t.setDueDate(due);
        t.setCreatedAt(goal.getCreatedAt().plusDays(1));
        return tasks.save(t);
    }

    /** Task finalizat în ziua dată, cu câte o sesiune de lucru pentru fiecare durată (în zilele anterioare). */
    private void done(User user, Goal goal, String title, TaskPriority priority, int estimated,
                      LocalDate completedOn, int... sessionMinutes) {
        LocalDate day = completedOn.isAfter(LocalDate.now()) ? LocalDate.now() : completedOn;
        Task t = task(goal, title, priority, estimated, day);
        for (int i = 0; i < sessionMinutes.length; i++) {
            LocalDate sessionDay = day.minusDays(sessionMinutes.length - 1L - i);
            session(user, t, sessionDay.atTime(16, 0), sessionMinutes[i]);
        }
        t.changeStatus(TaskStatus.DONE, day.atTime(20, 0));
    }

    private void session(User user, Task task, LocalDateTime start, int minutes) {
        entries.save(TimeEntry.manual(task, user, start, minutes));
    }
}
