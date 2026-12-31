package hk.edu.polyu.comp.comp2021.crobs.model;

/**
 * Signals that a command could not be carried out, for example because the
 * user lacks the required privileges, an ID does not exist, or an argument is invalid.
 * The message is written for the end user.
 */
public class CrobsException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a user-facing message.
     *
     * @param message explanation of what went wrong
     */
    public CrobsException(String message) {
        super(message);
    }
}
