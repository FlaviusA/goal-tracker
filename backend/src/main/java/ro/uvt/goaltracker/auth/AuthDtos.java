package ro.uvt.goaltracker.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Emailul este obligatoriu")
            @Email(message = "Emailul nu are un format valid")
            @Size(max = 255, message = "Emailul poate avea maxim 255 de caractere")
            String email,

            @NotBlank(message = "Parola este obligatorie")
            @Size(min = 8, max = 72, message = "Parola trebuie să aibă între 8 și 72 de caractere")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Emailul este obligatoriu") String email,
            @NotBlank(message = "Parola este obligatorie") String password) {
    }

    public record AuthResponse(String token, Long userId, String email) {
    }
}
