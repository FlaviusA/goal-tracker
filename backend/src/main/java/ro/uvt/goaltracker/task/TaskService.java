package ro.uvt.goaltracker.task;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.common.BadRequestException;
import ro.uvt.goaltracker.common.NotFoundException;
import ro.uvt.goaltracker.goal.Goal;
import ro.uvt.goaltracker.goal.GoalService;
import ro.uvt.goaltracker.task.TaskDtos.TaskRequest;
import ro.uvt.goaltracker.task.TaskDtos.TaskResponse;
import ro.uvt.goaltracker.time.TimeEntry;
import ro.uvt.goaltracker.time.TimeEntryRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static ro.uvt.goaltracker.task.TaskSpecifications.*;

@Service
public class TaskService {

    private final TaskRepository tasks;
    private final TimeEntryRepository timeEntries;
    private final GoalService goalService;

    public TaskService(TaskRepository tasks, TimeEntryRepository timeEntries, GoalService goalService) {
        this.tasks = tasks;
        this.timeEntries = timeEntries;
        this.goalService = goalService;
    }

    /** Filtre pentru căutarea task-urilor; toate sunt opționale. */
    public record TaskFilter(TaskStatus status, TaskPriority priority, Long goalId,
                             LocalDate from, LocalDate to, Boolean overdue, String q) {
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listForGoal(Long userId, Long goalId) {
        goalService.getOwned(userId, goalId);
        return toResponses(tasks.findByGoalId(goalId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> search(Long userId, TaskFilter f) {
        if (f.from() != null && f.to() != null && f.from().isAfter(f.to())) {
            throw new BadRequestException("Data de început a perioadei este după data de sfârșit");
        }
        Specification<Task> spec = Specification.allOf(
                ownedBy(userId), hasStatus(f.status()), hasPriority(f.priority()), inGoal(f.goalId()),
                dueFrom(f.from()), dueTo(f.to()), overdue(f.overdue(), LocalDate.now()), titleContains(f.q()));
        Sort sort = Sort.by(Sort.Order.asc("dueDate").nullsLast(), Sort.Order.asc("id"));
        return toResponses(tasks.findAll(spec, sort));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(Long userId, Long taskId) {
        return toResponse(getOwned(userId, taskId));
    }

    @Transactional
    public TaskResponse create(Long userId, Long goalId, TaskRequest request) {
        Goal goal = goalService.getOwned(userId, goalId);
        Task task = new Task(goal, request.title().trim());
        apply(task, request);
        tasks.save(task);
        return toResponse(task);
    }

    @Transactional
    public TaskResponse update(Long userId, Long taskId, TaskRequest request) {
        Task task = getOwned(userId, taskId);
        task.setTitle(request.title().trim());
        apply(task, request);
        return toResponse(task);
    }

    /** Marchează task-ul finalizat; dacă cronometrul rulează, îl oprește și salvează sesiunea. */
    @Transactional
    public TaskResponse complete(Long userId, Long taskId) {
        Task task = getOwned(userId, taskId);
        markDone(task, LocalDateTime.now());
        return toResponse(task);
    }

    @Transactional
    public void delete(Long userId, Long taskId) {
        tasks.delete(getOwned(userId, taskId));
    }

    @Transactional(readOnly = true)
    public Task getOwned(Long userId, Long taskId) {
        return tasks.findOwned(taskId, userId)
                .orElseThrow(() -> new NotFoundException("Task-ul nu a fost găsit"));
    }

    private void apply(Task task, TaskRequest request) {
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.setEstimatedMinutes(request.estimatedMinutes());
        task.setDueDate(request.dueDate());
        if (request.status() != null && request.status() != task.getStatus()) {
            if (request.status() == TaskStatus.DONE) {
                markDone(task, LocalDateTime.now());
            } else {
                task.changeStatus(request.status(), LocalDateTime.now());
            }
        }
    }

    private void markDone(Task task, LocalDateTime now) {
        if (task.getId() != null) {
            timeEntries.findByTaskIdAndEndedAtIsNull(task.getId()).ifPresent(e -> e.stop(now));
        }
        task.changeStatus(TaskStatus.DONE, now);
    }

    public TaskResponse toResponse(Task task) {
        return toResponses(List.of(task)).getFirst();
    }

    /** Construiește răspunsurile cu valorile calculate (timp real, cronometru activ, întârziere). */
    public List<TaskResponse> toResponses(List<Task> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = list.stream().map(Task::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, List<TimeEntry>> entriesByTask = ids.isEmpty() ? Map.of()
                : timeEntries.findByTaskIds(ids).stream().collect(Collectors.groupingBy(e -> e.getTask().getId()));
        LocalDate today = LocalDate.now();

        return list.stream().map(t -> {
            List<TimeEntry> entries = entriesByTask.getOrDefault(t.getId(), List.of());
            long actual = entries.stream().filter(e -> !e.isRunning())
                    .mapToLong(TimeEntry::getDurationMinutes).sum();
            LocalDateTime running = entries.stream().filter(TimeEntry::isRunning)
                    .map(TimeEntry::getStartedAt).findFirst().orElse(null);
            return new TaskResponse(t.getId(), t.getGoal().getId(), t.getGoal().getTitle(), t.getTitle(),
                    t.getPriority(), t.getEstimatedMinutes(), t.getDueDate(), t.getStatus(), t.getCompletedAt(),
                    t.getCreatedAt(), actual, running, t.isOverdue(today));
        }).toList();
    }
}
