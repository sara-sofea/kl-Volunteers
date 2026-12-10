package klvolunteers;

/** Thrown when a scanned QR token is malformed, foreign or already used. */
public class InvalidQRTokenException extends Exception {
    public InvalidQRTokenException(String message) { super(message); }
}
