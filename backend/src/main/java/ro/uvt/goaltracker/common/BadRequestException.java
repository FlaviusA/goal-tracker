package ro.uvt.goaltracker.common;

/** Date de intrare invalide care nu pot fi verificate prin adnotări (HTTP 400). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
