package ro.uvt.goaltracker.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class TaskDtos {

    private TaskDtos() {
    }

    public record TaskRequest(
            @NotBlank(message = "Titlul este obligatoriu")
            @Size(max = 200, message = "Titlul poate avea maxim 200 de caractere")
            String title,

            /* opțional; implicit MEDIUM */
            TaskPriority priority,

            @Min(value = 1, message = "Durata estimată trebuie să fie de cel puțin 1 minut")
            @Max(value = 100_000, message = "Durata estimată este prea mare")
            Integer estimatedMinutes,

            LocalDate dueDate,

            /* opțional; implicit TODO */
            TaskStatus status) {
    }

    /** Task cu valori calculate: timpul real (suma sesiunilor), cronometrul activ, întârzierea. */
    public record TaskResponse(
            Long id,
            Long goalId,
            String goalTitle,
            String title,
            TaskPriority priority,
            Integer estimatedMinutes,
            LocalDate dueDate,
            TaskStatus status,
            LocalDateTime completedAt,
            LocalDateTime createdAt,
            long actualMinutes,
            LocalDateTime timerStartedAt,
            boolean overdue) {
    }
}
