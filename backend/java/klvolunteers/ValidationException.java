package klvolunteers;

/** Thrown when required input fields are missing or malformed. */
public class ValidationException extends Exception {
    public ValidationException(String message) { super(message); }
}
