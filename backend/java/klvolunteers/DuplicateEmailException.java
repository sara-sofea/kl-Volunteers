package klvolunteers;

/** Thrown when a signup/registration uses an email that already exists. */
public class DuplicateEmailException extends Exception {
    public DuplicateEmailException(String message) { super(message); }
}
