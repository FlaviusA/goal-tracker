package ro.uvt.goaltracker.goal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class GoalDtos {

    private GoalDtos() {
    }

    public record GoalRequest(
            @NotBlank(message = "Titlul este obligatoriu")
            @Size(max = 200, message = "Titlul poate avea maxim 200 de caractere")
            String title,

            @Size(max = 2000, message = "Descrierea poate avea maxim 2000 de caractere")
            String description,

            LocalDate dueDate,

            /* opțional; implicit ACTIVE la creare */
            GoalStatus status) {
    }

    /**
     * Obiectiv cu valori calculate la citire (progresul nu se stochează în baza de date).
     */
    public record GoalResponse(
            Long id,
            String title,
            String description,
            LocalDate dueDate,
            GoalStatus status,
            LocalDateTime createdAt,
            long taskCount,
            long doneCount,
            int progress,
            long minutesWorked,
            boolean overdue) {
    }
}
