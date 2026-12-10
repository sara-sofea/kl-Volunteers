package klvolunteers;

/** Thrown when a volunteer applies to an opportunity they already applied to. */
public class DuplicateApplicationException extends Exception {
    public DuplicateApplicationException(String message) { super(message); }
}
