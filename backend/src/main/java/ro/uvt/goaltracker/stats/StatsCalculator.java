package ro.uvt.goaltracker.stats;

import ro.uvt.goaltracker.stats.StatsDtos.DayStats;
import ro.uvt.goaltracker.stats.StatsDtos.MonthStats;
import ro.uvt.goaltracker.stats.StatsDtos.MonthlyStats;
import ro.uvt.goaltracker.stats.StatsDtos.YearlyStats;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Logica de calcul a statisticilor, fără dependențe de Spring sau de baza de date,
 * astfel încât să poată fi testată unitar (NFR-07).
 */
public final class StatsCalculator {

    private StatsCalculator() {
    }

    /** Un task finalizat: când a fost finalizat, cât s-a estimat și cât s-a lucrat efectiv pe el. */
    public record CompletedTask(LocalDateTime completedAt, Integer estimatedMinutes, long actualMinutes) {
    }

    /** O sesiune de lucru încheiată. */
    public record WorkSession(LocalDateTime startedAt, long minutes) {
    }

    public static MonthlyStats monthly(YearMonth ym, List<CompletedTask> tasks, List<WorkSession> sessions) {
        List<CompletedTask> monthTasks = tasks.stream()
                .filter(t -> t.completedAt() != null && YearMonth.from(t.completedAt()).equals(ym)).toList();
        List<WorkSession> monthSessions = sessions.stream()
                .filter(s -> YearMonth.from(s.startedAt()).equals(ym)).toList();

        List<DayStats> days = new ArrayList<>();
        for (int d = 1; d <= ym.lengthOfMonth(); d++) {
            final int day = d;
            long completed = monthTasks.stream().filter(t -> t.completedAt().getDayOfMonth() == day).count();
            long minutes = monthSessions.stream().filter(s -> s.startedAt().getDayOfMonth() == day)
                    .mapToLong(WorkSession::minutes).sum();
            days.add(new DayStats(day, completed, minutes));
        }
        return new MonthlyStats(ym.getYear(), ym.getMonthValue(), monthTasks.size(),
                sumMinutes(monthSessions), sumEstimated(monthTasks), sumActual(monthTasks), days);
    }

    public static YearlyStats yearly(int year, List<CompletedTask> tasks, List<WorkSession> sessions) {
        List<MonthStats> months = new ArrayList<>();
        long completed = 0, worked = 0, estimated = 0, actual = 0;
        for (int m = 1; m <= 12; m++) {
            MonthlyStats ms = monthly(YearMonth.of(year, m), tasks, sessions);
            months.add(new MonthStats(m, ms.tasksCompleted(), ms.totalMinutesWorked(),
                    ms.totalMinutesEstimated(), ms.totalMinutesActual()));
            completed += ms.tasksCompleted();
            worked += ms.totalMinutesWorked();
            estimated += ms.totalMinutesEstimated();
            actual += ms.totalMinutesActual();
        }
        return new YearlyStats(year, completed, worked, estimated, actual, months);
    }

    private static long sumMinutes(List<WorkSession> sessions) {
        return sessions.stream().mapToLong(WorkSession::minutes).sum();
    }

    private static long sumEstimated(List<CompletedTask> tasks) {
        return tasks.stream().mapToLong(t -> t.estimatedMinutes() == null ? 0 : t.estimatedMinutes()).sum();
    }

    private static long sumActual(List<CompletedTask> tasks) {
        return tasks.stream().mapToLong(CompletedTask::actualMinutes).sum();
    }
}
