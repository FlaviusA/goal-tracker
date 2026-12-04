package ro.uvt.goaltracker.stats;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.goaltracker.security.CurrentUser;
import ro.uvt.goaltracker.stats.StatsDtos.MonthStats;
import ro.uvt.goaltracker.stats.StatsDtos.MonthlyStats;
import ro.uvt.goaltracker.stats.StatsDtos.YearlyStats;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/monthly")
    public MonthlyStats monthly(@AuthenticationPrincipal Jwt jwt,
                                @RequestParam @Min(value = 2000, message = "Anul trebuie să fie între 2000 și 2100")
                                @Max(value = 2100, message = "Anul trebuie să fie între 2000 și 2100") int year,
                                @RequestParam @Min(value = 1, message = "Luna trebuie să fie între 1 și 12")
                                @Max(value = 12, message = "Luna trebuie să fie între 1 și 12") int month) {
        return statsService.monthly(CurrentUser.id(jwt), year, month);
    }

    @GetMapping("/yearly")
    public YearlyStats yearly(@AuthenticationPrincipal Jwt jwt,
                              @RequestParam @Min(value = 2000, message = "Anul trebuie să fie între 2000 și 2100")
                              @Max(value = 2100, message = "Anul trebuie să fie între 2000 și 2100") int year) {
        return statsService.yearly(CurrentUser.id(jwt), year);
    }

    /** Export CSV al statisticilor anuale, defalcate pe luni (FR-14). */
    @GetMapping(value = "/yearly.csv", produces = "text/csv")
    public ResponseEntity<String> yearlyCsv(@AuthenticationPrincipal Jwt jwt,
                                            @RequestParam @Min(value = 2000, message = "Anul trebuie să fie între 2000 și 2100")
                                            @Max(value = 2100, message = "Anul trebuie să fie între 2000 și 2100") int year) {
        YearlyStats stats = statsService.yearly(CurrentUser.id(jwt), year);
        StringBuilder csv = new StringBuilder("luna,taskuri_finalizate,minute_lucrate,minute_estimate,minute_reale\n");
        for (MonthStats m : stats.months()) {
            csv.append(m.month()).append(',').append(m.tasksCompleted()).append(',').append(m.minutesWorked())
                    .append(',').append(m.minutesEstimated()).append(',').append(m.minutesActual()).append('\n');
        }
        csv.append("total,").append(stats.tasksCompleted()).append(',').append(stats.totalMinutesWorked())
                .append(',').append(stats.totalMinutesEstimated()).append(',').append(stats.totalMinutesActual())
                .append('\n');
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"statistici-" + year + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString());
    }
}
