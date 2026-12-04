package ro.uvt.goaltracker.time;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.uvt.goaltracker.security.CurrentUser;
import ro.uvt.goaltracker.time.TimeDtos.ManualTimeRequest;
import ro.uvt.goaltracker.time.TimeDtos.TimeEntryResponse;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TimeEntryController {

    private final TimeEntryService timeEntryService;

    public TimeEntryController(TimeEntryService timeEntryService) {
        this.timeEntryService = timeEntryService;
    }

    @PostMapping("/tasks/{taskId}/timer/start")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeEntryResponse start(@AuthenticationPrincipal Jwt jwt, @PathVariable Long taskId) {
        return timeEntryService.start(CurrentUser.id(jwt), taskId);
    }

    @PostMapping("/tasks/{taskId}/timer/stop")
    public TimeEntryResponse stop(@AuthenticationPrincipal Jwt jwt, @PathVariable Long taskId) {
        return timeEntryService.stop(CurrentUser.id(jwt), taskId);
    }

    @GetMapping("/tasks/{taskId}/time-entries")
    public List<TimeEntryResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long taskId) {
        return timeEntryService.list(CurrentUser.id(jwt), taskId);
    }

    @PostMapping("/tasks/{taskId}/time-entries")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeEntryResponse addManual(@AuthenticationPrincipal Jwt jwt, @PathVariable Long taskId,
                                       @Valid @RequestBody ManualTimeRequest request) {
        return timeEntryService.addManual(CurrentUser.id(jwt), taskId, request);
    }

    @DeleteMapping("/time-entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        timeEntryService.delete(CurrentUser.id(jwt), id);
    }
}
