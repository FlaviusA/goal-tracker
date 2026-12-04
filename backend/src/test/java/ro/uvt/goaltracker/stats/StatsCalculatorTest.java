package ro.uvt.goaltracker.stats;

import org.junit.jupiter.api.Test;
import ro.uvt.goaltracker.stats.StatsCalculator.CompletedTask;
import ro.uvt.goaltracker.stats.StatsCalculator.WorkSession;
import ro.uvt.goaltracker.stats.StatsDtos.MonthlyStats;
import ro.uvt.goaltracker.stats.StatsDtos.YearlyStats;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StatsCalculatorTest {

    private static final List<CompletedTask> TASKS = List.of(
            new CompletedTask(LocalDateTime.of(2026, 11, 3, 10, 0), 120, 150),
            new CompletedTask(LocalDateTime.of(2026, 11, 3, 18, 0), 60, 45),
            new CompletedTask(LocalDateTime.of(2026, 11, 30, 23, 59), null, 30),   // fără estimare
            new CompletedTask(LocalDateTime.of(2026, 12, 1, 0, 0), 90, 100),       // prima secundă din decembrie
            new CompletedTask(LocalDateTime.of(2025, 11, 15, 12, 0), 500, 500));   // alt an

    private static final List<WorkSession> SESSIONS = List.of(
            new WorkSession(LocalDateTime.of(2026, 11, 2, 16, 0), 100),
            new WorkSession(LocalDateTime.of(2026, 11, 3, 9, 0), 50),
            new WorkSession(LocalDateTime.of(2026, 11, 3, 17, 0), 45),
            new WorkSession(LocalDateTime.of(2026, 12, 1, 8, 0), 100),
            new WorkSession(LocalDateTime.of(2025, 11, 15, 8, 0), 500));

    @Test
    void monthlyAggregatesOnlyTheRequestedMonth() {
        MonthlyStats s = StatsCalculator.monthly(YearMonth.of(2026, 11), TASKS, SESSIONS);

        assertThat(s.year()).isEqualTo(2026);
        assertThat(s.month()).isEqualTo(11);
        assertThat(s.tasksCompleted()).isEqualTo(3);
        assertThat(s.totalMinutesWorked()).isEqualTo(100 + 50 + 45);
        assertThat(s.totalMinutesEstimated()).isEqualTo(120 + 60);   // estimarea lipsă contează 0
        assertThat(s.totalMinutesActual()).isEqualTo(150 + 45 + 30);
    }

    @Test
    void monthlyHasOneEntryPerDayWithCorrectValues() {
        MonthlyStats s = StatsCalculator.monthly(YearMonth.of(2026, 11), TASKS, SESSIONS);

        assertThat(s.days()).hasSize(30);
        assertThat(s.days().get(1).minutesWorked()).isEqualTo(100);   // 2 noiembrie
        assertThat(s.days().get(2).tasksCompleted()).isEqualTo(2);    // 3 noiembrie
        assertThat(s.days().get(2).minutesWorked()).isEqualTo(95);
        assertThat(s.days().get(29).tasksCompleted()).isEqualTo(1);   // 30 noiembrie
    }

    @Test
    void monthWithoutActivityReturnsZeros() {
        MonthlyStats s = StatsCalculator.monthly(YearMonth.of(2026, 2), TASKS, SESSIONS);

        assertThat(s.tasksCompleted()).isZero();
        assertThat(s.totalMinutesWorked()).isZero();
        assertThat(s.totalMinutesEstimated()).isZero();
        assertThat(s.days()).hasSize(28).allMatch(d -> d.tasksCompleted() == 0 && d.minutesWorked() == 0);
    }

    @Test
    void yearlySplitsByMonthAndIgnoresOtherYears() {
        YearlyStats y = StatsCalculator.yearly(2026, TASKS, SESSIONS);

        assertThat(y.months()).hasSize(12);
        assertThat(y.months().get(10).tasksCompleted()).isEqualTo(3);  // noiembrie
        assertThat(y.months().get(11).tasksCompleted()).isEqualTo(1);  // decembrie
        assertThat(y.months().get(11).minutesWorked()).isEqualTo(100);
        assertThat(y.tasksCompleted()).isEqualTo(4);
        assertThat(y.totalMinutesWorked()).isEqualTo(295);
        assertThat(y.totalMinutesEstimated()).isEqualTo(270);
        assertThat(y.totalMinutesActual()).isEqualTo(325);
    }

    @Test
    void yearlyTotalsEqualSumOfMonths() {
        YearlyStats y = StatsCalculator.yearly(2026, TASKS, SESSIONS);

        assertThat(y.months().stream().mapToLong(StatsDtos.MonthStats::tasksCompleted).sum())
                .isEqualTo(y.tasksCompleted());
        assertThat(y.months().stream().mapToLong(StatsDtos.MonthStats::minutesWorked).sum())
                .isEqualTo(y.totalMinutesWorked());
    }

    @Test
    void emptyInputGivesEmptyStats() {
        YearlyStats y = StatsCalculator.yearly(2026, List.of(), List.of());
        assertThat(y.tasksCompleted()).isZero();
        assertThat(y.totalMinutesWorked()).isZero();
    }
}
