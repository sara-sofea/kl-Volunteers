package klvolunteers;

/** Thrown when email/password do not match any account. */
public class InvalidCredentialsException extends Exception {
    public InvalidCredentialsException(String message) { super(message); }
}
