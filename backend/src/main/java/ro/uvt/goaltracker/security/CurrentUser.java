package ro.uvt.goaltracker.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Extrage id-ul utilizatorului autentificat din token-ul JWT. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
