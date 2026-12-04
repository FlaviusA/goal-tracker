package ro.uvt.goaltracker.stats;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.stats.StatsCalculator.CompletedTask;
import ro.uvt.goaltracker.stats.StatsCalculator.WorkSession;
import ro.uvt.goaltracker.stats.StatsDtos.MonthlyStats;
import ro.uvt.goaltracker.stats.StatsDtos.YearlyStats;
import ro.uvt.goaltracker.task.Task;
import ro.uvt.goaltracker.task.TaskRepository;
import ro.uvt.goaltracker.time.TimeEntry;
import ro.uvt.goaltracker.time.TimeEntryRepository;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Încarcă din baza de date doar datele perioadei cerute și le agregă cu {@link StatsCalculator}. */
@Service
public class StatsService {

    private final TaskRepository tasks;
    private final TimeEntryRepository timeEntries;

    public StatsService(TaskRepository tasks, TimeEntryRepository timeEntries) {
        this.tasks = tasks;
        this.timeEntries = timeEntries;
    }

    @Transactional(readOnly = true)
    public MonthlyStats monthly(Long userId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDateTime from = ym.atDay(1).atStartOfDay();
        LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();
        return StatsCalculator.monthly(ym, completedTasks(userId, from, to), sessions(userId, from, to));
    }

    @Transactional(readOnly = true)
    public YearlyStats yearly(Long userId, int year) {
        LocalDateTime from = LocalDateTime.of(year, 1, 1, 0, 0);
        LocalDateTime to = from.plusYears(1);
        return StatsCalculator.yearly(year, completedTasks(userId, from, to), sessions(userId, from, to));
    }

    private List<CompletedTask> completedTasks(Long userId, LocalDateTime from, LocalDateTime to) {
        List<Task> done = tasks.findCompletedBetween(userId, from, to);
        if (done.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = done.stream().map(Task::getId).collect(Collectors.toSet());
        Map<Long, Long> actualByTask = timeEntries.findByTaskIds(ids).stream()
                .filter(e -> !e.isRunning())
                .collect(Collectors.groupingBy(e -> e.getTask().getId(),
                        Collectors.summingLong(TimeEntry::getDurationMinutes)));
        return done.stream()
                .map(t -> new CompletedTask(t.getCompletedAt(), t.getEstimatedMinutes(),
                        actualByTask.getOrDefault(t.getId(), 0L)))
                .toList();
    }

    private List<WorkSession> sessions(Long userId, LocalDateTime from, LocalDateTime to) {
        return timeEntries.findFinishedBetween(userId, from, to).stream()
                .map(e -> new WorkSession(e.getStartedAt(), e.getDurationMinutes()))
                .toList();
    }
}
