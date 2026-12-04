package ro.uvt.goaltracker.task;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.uvt.goaltracker.security.CurrentUser;
import ro.uvt.goaltracker.task.TaskDtos.TaskRequest;
import ro.uvt.goaltracker.task.TaskDtos.TaskResponse;
import ro.uvt.goaltracker.task.TaskService.TaskFilter;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/goals/{goalId}/tasks")
    public List<TaskResponse> listForGoal(@AuthenticationPrincipal Jwt jwt, @PathVariable Long goalId) {
        return taskService.listForGoal(CurrentUser.id(jwt), goalId);
    }

    @PostMapping("/goals/{goalId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long goalId,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.create(CurrentUser.id(jwt), goalId, request);
    }

    /** Căutare și filtrare: /api/tasks?status=TODO&goalId=1&from=2026-11-01&to=2026-11-30&overdue=true&q=capitol */
    @GetMapping("/tasks")
    public List<TaskResponse> search(@AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(required = false) TaskStatus status,
                                     @RequestParam(required = false) TaskPriority priority,
                                     @RequestParam(required = false) Long goalId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                     @RequestParam(required = false) Boolean overdue,
                                     @RequestParam(required = false) @Size(max = 200, message = "Textul căutat este prea lung") String q) {
        return taskService.search(CurrentUser.id(jwt), new TaskFilter(status, priority, goalId, from, to, overdue, q));
    }

    @GetMapping("/tasks/{id}")
    public TaskResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return taskService.get(CurrentUser.id(jwt), id);
    }

    @PutMapping("/tasks/{id}")
    public TaskResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.update(CurrentUser.id(jwt), id, request);
    }

    @PatchMapping("/tasks/{id}/complete")
    public TaskResponse complete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return taskService.complete(CurrentUser.id(jwt), id);
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        taskService.delete(CurrentUser.id(jwt), id);
    }
}
