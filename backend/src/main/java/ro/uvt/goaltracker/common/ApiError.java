package ro.uvt.goaltracker.common;

import java.time.LocalDateTime;
import java.util.Map;

/** Format unic pentru toate răspunsurile de eroare ale API-ului. */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, Map.of());
    }
}
