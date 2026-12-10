package klvolunteers;

/** Thrown when a volunteer's age is outside the opportunity's allowed range. */
public class AgeRestrictionException extends Exception {
    public AgeRestrictionException(String message) { super(message); }
}
