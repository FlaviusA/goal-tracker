package ro.uvt.goaltracker.time;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.common.ConflictException;
import ro.uvt.goaltracker.common.NotFoundException;
import ro.uvt.goaltracker.task.Task;
import ro.uvt.goaltracker.task.TaskService;
import ro.uvt.goaltracker.task.TaskStatus;
import ro.uvt.goaltracker.time.TimeDtos.ManualTimeRequest;
import ro.uvt.goaltracker.time.TimeDtos.TimeEntryResponse;
import ro.uvt.goaltracker.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TimeEntryService {

    private final TimeEntryRepository entries;
    private final TaskService taskService;
    private final UserRepository users;

    public TimeEntryService(TimeEntryRepository entries, TaskService taskService, UserRepository users) {
        this.entries = entries;
        this.taskService = taskService;
        this.users = users;
    }

    /** Pornește cronometrul. Un utilizator poate avea un singur cronometru activ. */
    @Transactional
    public TimeEntryResponse start(Long userId, Long taskId) {
        Task task = taskService.getOwned(userId, taskId);
        if (task.getStatus() == TaskStatus.DONE) {
            throw new ConflictException("Task-ul este deja finalizat");
        }
        entries.findRunningForUser(userId).ifPresent(running -> {
            throw new ConflictException(running.getTask().getId().equals(taskId)
                    ? "Cronometrul rulează deja pe acest task"
                    : "Ai deja un cronometru pornit pe task-ul „" + running.getTask().getTitle() + "”");
        });
        LocalDateTime now = LocalDateTime.now();
        if (task.getStatus() == TaskStatus.TODO) {
            task.changeStatus(TaskStatus.IN_PROGRESS, now);
        }
        TimeEntry entry = entries.save(TimeEntry.startTimer(task, users.getReferenceById(userId), now));
        return TimeEntryResponse.from(entry);
    }

    /** Oprește cronometrul și salvează sesiunea cu durata calculată. */
    @Transactional
    public TimeEntryResponse stop(Long userId, Long taskId) {
        taskService.getOwned(userId, taskId);
        TimeEntry entry = entries.findByTaskIdAndEndedAtIsNull(taskId)
                .orElseThrow(() -> new ConflictException("Cronometrul nu este pornit pe acest task"));
        entry.stop(LocalDateTime.now());
        return TimeEntryResponse.from(entry);
    }

    @Transactional
    public TimeEntryResponse addManual(Long userId, Long taskId, ManualTimeRequest request) {
        Task task = taskService.getOwned(userId, taskId);
        LocalDateTime startedAt = request.startedAt() != null
                ? request.startedAt()
                : LocalDateTime.now().minusMinutes(request.minutes());
        TimeEntry entry = entries.save(
                TimeEntry.manual(task, users.getReferenceById(userId), startedAt, request.minutes()));
        return TimeEntryResponse.from(entry);
    }

    @Transactional(readOnly = true)
    public List<TimeEntryResponse> list(Long userId, Long taskId) {
        taskService.getOwned(userId, taskId);
        return entries.findByTaskIdOrderByStartedAtDesc(taskId).stream().map(TimeEntryResponse::from).toList();
    }

    @Transactional
    public void delete(Long userId, Long entryId) {
        TimeEntry entry = entries.findOwned(entryId, userId)
                .orElseThrow(() -> new NotFoundException("Sesiunea de lucru nu a fost găsită"));
        entries.delete(entry);
    }
}
