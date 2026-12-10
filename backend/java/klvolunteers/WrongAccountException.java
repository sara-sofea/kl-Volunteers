package klvolunteers;

/** Thrown when an action is attempted with the wrong account type (e.g. org action by a volunteer). */
public class WrongAccountException extends Exception {
    public WrongAccountException(String message) { super(message); }
}
