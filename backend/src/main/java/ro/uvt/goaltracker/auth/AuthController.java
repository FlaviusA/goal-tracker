package ro.uvt.goaltracker.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.uvt.goaltracker.auth.AuthDtos.AuthResponse;
import ro.uvt.goaltracker.auth.AuthDtos.LoginRequest;
import ro.uvt.goaltracker.auth.AuthDtos.RegisterRequest;
import ro.uvt.goaltracker.security.CurrentUser;

import java.util.Map;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/api/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Verifică token-ul curent; folosit de frontend la pornire. */
    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("userId", CurrentUser.id(jwt), "email", jwt.getClaimAsString("email"));
    }
}
