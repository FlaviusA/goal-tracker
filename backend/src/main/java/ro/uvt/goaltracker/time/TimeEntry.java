package ro.uvt.goaltracker.time;

import jakarta.persistence.*;
import ro.uvt.goaltracker.task.Task;
import ro.uvt.goaltracker.user.User;

import java.time.Duration;
import java.time.LocalDateTime;

/** O sesiune de lucru pe un task. Cât timp ended_at este NULL, cronometrul rulează. */
@Entity
@Table(name = "time_entry")
public class TimeEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(nullable = false)
    private boolean manual;

    protected TimeEntry() {
    }

    public static TimeEntry startTimer(Task task, User user, LocalDateTime now) {
        TimeEntry e = new TimeEntry();
        e.task = task;
        e.user = user;
        e.startedAt = now;
        e.manual = false;
        return e;
    }

    public static TimeEntry manual(Task task, User user, LocalDateTime startedAt, int minutes) {
        TimeEntry e = new TimeEntry();
        e.task = task;
        e.user = user;
        e.startedAt = startedAt;
        e.endedAt = startedAt.plusMinutes(minutes);
        e.durationMinutes = minutes;
        e.manual = true;
        return e;
    }

    /** Oprește cronometrul; durata se rotunjește la minute, minim 1 minut. */
    public void stop(LocalDateTime now) {
        this.endedAt = now;
        long seconds = Duration.between(startedAt, now).getSeconds();
        this.durationMinutes = (int) Math.max(1, Math.round(seconds / 60.0));
    }

    public boolean isRunning() {
        return endedAt == null;
    }

    public Long getId() { return id; }
    public Task getTask() { return task; }
    public User getUser() { return user; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public boolean isManual() { return manual; }
}
