package ro.uvt.goaltracker.goal;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.uvt.goaltracker.goal.GoalDtos.GoalRequest;
import ro.uvt.goaltracker.goal.GoalDtos.GoalResponse;
import ro.uvt.goaltracker.security.CurrentUser;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalResponse> list(@AuthenticationPrincipal Jwt jwt,
                                   @RequestParam(required = false) GoalStatus status) {
        return goalService.list(CurrentUser.id(jwt), status);
    }

    @GetMapping("/{id}")
    public GoalResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return goalService.get(CurrentUser.id(jwt), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GoalRequest request) {
        return goalService.create(CurrentUser.id(jwt), request);
    }

    @PutMapping("/{id}")
    public GoalResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody GoalRequest request) {
        return goalService.update(CurrentUser.id(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        goalService.delete(CurrentUser.id(jwt), id);
    }
}
