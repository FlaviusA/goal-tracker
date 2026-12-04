package ro.uvt.goaltracker.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.goaltracker.auth.AuthDtos.AuthResponse;
import ro.uvt.goaltracker.auth.AuthDtos.LoginRequest;
import ro.uvt.goaltracker.auth.AuthDtos.RegisterRequest;
import ro.uvt.goaltracker.common.ConflictException;
import ro.uvt.goaltracker.security.JwtService;
import ro.uvt.goaltracker.user.User;
import ro.uvt.goaltracker.user.UserRepository;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("Există deja un cont cu acest email");
        }
        User user = users.save(new User(email, passwordEncoder.encode(request.password())));
        return new AuthResponse(jwtService.issueToken(user), user.getId(), user.getEmail());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                // Mesaj generic: nu dezvăluim dacă emailul sau parola este greșită.
                .orElseThrow(() -> new BadCredentialsException("Email sau parolă incorectă"));
        return new AuthResponse(jwtService.issueToken(user), user.getId(), user.getEmail());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
