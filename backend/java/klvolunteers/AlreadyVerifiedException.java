package klvolunteers;

/** Thrown when attendance hours are verified a second time. */
public class AlreadyVerifiedException extends Exception {
    public AlreadyVerifiedException(String message) { super(message); }
}
