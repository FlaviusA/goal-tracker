package ro.uvt.goaltracker.stats;

import java.util.List;

public final class StatsDtos {

    private StatsDtos() {
    }

    /**
     * @param totalMinutesWorked    minutele lucrate în perioadă (toate sesiunile încheiate începute în perioadă)
     * @param totalMinutesEstimated suma duratelor estimate ale task-urilor finalizate în perioadă
     * @param totalMinutesActual    timpul real total (toate sesiunile) al task-urilor finalizate în perioadă
     */
    public record MonthlyStats(int year, int month, long tasksCompleted, long totalMinutesWorked,
                               long totalMinutesEstimated, long totalMinutesActual, List<DayStats> days) {
    }

    public record DayStats(int day, long tasksCompleted, long minutesWorked) {
    }

    public record YearlyStats(int year, long tasksCompleted, long totalMinutesWorked,
                              long totalMinutesEstimated, long totalMinutesActual, List<MonthStats> months) {
    }

    public record MonthStats(int month, long tasksCompleted, long minutesWorked,
                             long minutesEstimated, long minutesActual) {
    }
}
