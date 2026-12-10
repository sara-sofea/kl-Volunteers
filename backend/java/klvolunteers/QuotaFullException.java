package klvolunteers;

/** Thrown when both the required and standby quotas of an opportunity are full. */
public class QuotaFullException extends Exception {
    public QuotaFullException(String message) { super(message); }
}
