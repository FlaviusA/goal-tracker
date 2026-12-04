package ro.uvt.goaltracker.common;

/** Resursa nu există sau nu aparține utilizatorului curent (HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
