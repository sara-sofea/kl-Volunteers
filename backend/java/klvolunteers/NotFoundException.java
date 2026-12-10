package klvolunteers;

/** Thrown when a requested record (opportunity, application, certificate, ...) does not exist. */
public class NotFoundException extends Exception {
    public NotFoundException(String message) { super(message); }
}
