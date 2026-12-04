package ro.uvt.goaltracker.task;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.goaltracker.goal.GoalDtos.GoalResponse;
import ro.uvt.goaltracker.goal.GoalService;
import ro.uvt.goaltracker.goal.GoalStatus;
import ro.uvt.goaltracker.security.CurrentUser;
import ro.uvt.goaltracker.task.TaskDtos.TaskResponse;
import ro.uvt.goaltracker.task.TaskService.TaskFilter;

import java.time.LocalDate;
import java.util.List;

/** Datele pentru pagina principală, într-o singură cerere. */
@RestController
public class DashboardController {

    private final GoalService goalService;
    private final TaskService taskService;

    public DashboardController(GoalService goalService, TaskService taskService) {
        this.goalService = goalService;
        this.taskService = taskService;
    }

    public record Dashboard(List<GoalResponse> activeGoals, List<TaskResponse> todayTasks,
                            List<TaskResponse> overdueTasks, List<TaskResponse> inProgressTasks) {
    }

    @GetMapping("/api/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal Jwt jwt) {
        Long userId = CurrentUser.id(jwt);
        LocalDate today = LocalDate.now();
        return new Dashboard(
                goalService.list(userId, GoalStatus.ACTIVE),
                taskService.search(userId, new TaskFilter(null, null, null, today, today, null, null)),
                taskService.search(userId, new TaskFilter(null, null, null, null, null, true, null)),
                taskService.search(userId, new TaskFilter(TaskStatus.IN_PROGRESS, null, null, null, null, null, null)));
    }
}
