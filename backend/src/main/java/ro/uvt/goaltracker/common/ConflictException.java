package ro.uvt.goaltracker.common;

/** Operația intră în conflict cu starea curentă a datelor (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
