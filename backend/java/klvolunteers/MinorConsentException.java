package klvolunteers;

/** Thrown when an under-18 volunteer signs up or applies without guardian consent. */
public class MinorConsentException extends Exception {
    public MinorConsentException(String message) { super(message); }
}
