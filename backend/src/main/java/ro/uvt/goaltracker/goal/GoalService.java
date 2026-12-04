package ro.uvt.goaltracker.goal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.common.NotFoundException;
import ro.uvt.goaltracker.goal.GoalDtos.GoalRequest;
import ro.uvt.goaltracker.goal.GoalDtos.GoalResponse;
import ro.uvt.goaltracker.task.TaskRepository;
import ro.uvt.goaltracker.task.TaskRepository.GoalTaskCounts;
import ro.uvt.goaltracker.time.TimeEntryRepository;
import ro.uvt.goaltracker.time.TimeEntryRepository.GoalMinutes;
import ro.uvt.goaltracker.user.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private final GoalRepository goals;
    private final TaskRepository tasks;
    private final TimeEntryRepository timeEntries;
    private final UserRepository users;

    public GoalService(GoalRepository goals, TaskRepository tasks,
                       TimeEntryRepository timeEntries, UserRepository users) {
        this.goals = goals;
        this.tasks = tasks;
        this.timeEntries = timeEntries;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId, GoalStatus status) {
        List<Goal> found = status == null
                ? goals.findByUserIdOrderByCreatedAtDesc(userId)
                : goals.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);
        return toResponses(found);
    }

    @Transactional(readOnly = true)
    public GoalResponse get(Long userId, Long goalId) {
        return toResponses(List.of(getOwned(userId, goalId))).getFirst();
    }

    @Transactional
    public GoalResponse create(Long userId, GoalRequest request) {
        Goal goal = new Goal(users.getReferenceById(userId), request.title().trim());
        apply(goal, request);
        goals.save(goal);
        return toResponses(List.of(goal)).getFirst();
    }

    @Transactional
    public GoalResponse update(Long userId, Long goalId, GoalRequest request) {
        Goal goal = getOwned(userId, goalId);
        goal.setTitle(request.title().trim());
        apply(goal, request);
        return toResponses(List.of(goal)).getFirst();
    }

    /** Șterge obiectivul; task-urile și sesiunile lui se șterg în cascadă (ON DELETE CASCADE). */
    @Transactional
    public void delete(Long userId, Long goalId) {
        goals.delete(getOwned(userId, goalId));
    }

    /** Returnează obiectivul doar dacă aparține utilizatorului; altfel 404 (nu dezvăluim existența lui). */
    @Transactional(readOnly = true)
    public Goal getOwned(Long userId, Long goalId) {
        return goals.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new NotFoundException("Obiectivul nu a fost găsit"));
    }

    private static void apply(Goal goal, GoalRequest request) {
        goal.setDescription(blankToNull(request.description()));
        goal.setDueDate(request.dueDate());
        if (request.status() != null) {
            goal.setStatus(request.status());
        }
    }

    private List<GoalResponse> toResponses(List<Goal> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Goal::getId).toList();
        Map<Long, GoalTaskCounts> counts = tasks.countByGoalIds(ids).stream()
                .collect(Collectors.toMap(GoalTaskCounts::goalId, Function.identity()));
        Map<Long, Long> minutes = timeEntries.sumMinutesByGoalIds(ids).stream()
                .collect(Collectors.toMap(GoalMinutes::goalId, GoalMinutes::minutes));
        LocalDate today = LocalDate.now();

        return list.stream().map(g -> {
            GoalTaskCounts c = counts.get(g.getId());
            long total = c == null ? 0 : c.total();
            long done = c == null ? 0 : c.done();
            boolean overdue = g.getDueDate() != null && g.getStatus() == GoalStatus.ACTIVE
                    && g.getDueDate().isBefore(today);
            return new GoalResponse(g.getId(), g.getTitle(), g.getDescription(), g.getDueDate(), g.getStatus(),
                    g.getCreatedAt(), total, done, progressPercent(done, total),
                    minutes.getOrDefault(g.getId(), 0L), overdue);
        }).toList();
    }

    /** Progres = task-uri finalizate / total task-uri, rotunjit la procent întreg. */
    static int progressPercent(long done, long total) {
        return total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
