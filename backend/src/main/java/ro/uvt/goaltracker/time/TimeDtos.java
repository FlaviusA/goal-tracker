package ro.uvt.goaltracker.time;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDateTime;

public final class TimeDtos {

    private TimeDtos() {
    }

    public record ManualTimeRequest(
            @NotNull(message = "Numărul de minute este obligatoriu")
            @Min(value = 1, message = "Durata trebuie să fie de cel puțin 1 minut")
            @Max(value = 1440, message = "O sesiune poate avea maxim 1440 de minute (24h)")
            Integer minutes,

            /* opțional; implicit acum minus durata */
            @PastOrPresent(message = "Începutul sesiunii nu poate fi în viitor")
            LocalDateTime startedAt) {
    }

    public record TimeEntryResponse(
            Long id,
            Long taskId,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            Integer durationMinutes,
            boolean manual,
            boolean running) {

        static TimeEntryResponse from(TimeEntry e) {
            return new TimeEntryResponse(e.getId(), e.getTask().getId(), e.getStartedAt(), e.getEndedAt(),
                    e.getDurationMinutes(), e.isManual(), e.isRunning());
        }
    }
}
