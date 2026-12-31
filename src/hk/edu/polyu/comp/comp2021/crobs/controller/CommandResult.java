package hk.edu.polyu.comp.comp2021.crobs.controller;

/** What happened when one line of input was interpreted. */
public final class CommandResult {
    /** The outcome category. */
    public enum Status {
        /** The command was carried out. */
        SUCCESS,
        /** The command was refused or ill-formed; the message explains why. */
        ERROR,
        /** The line was blank and nothing was done. */
        IGNORED
    }

    private final Status status;
    private final String message;
    private final boolean quit;
    private final String warning;

    private CommandResult(Status status, String message, boolean quit, String warning) {
        this.status = status;
        this.message = message;
        this.quit = quit;
        this.warning = warning;
    }

    /**
     * Creates the result of a command that worked.
     *
     * @param message what to show the user
     * @param quit    true if the command was {@code quit}
     * @return the result
     */
    static CommandResult success(String message, boolean quit) {
        return new CommandResult(Status.SUCCESS, message, quit, "");
    }

    /**
     * Creates the result of a command that could not be carried out.
     *
     * @param message the reason, written for the user
     * @return the result
     */
    static CommandResult error(String message) {
        return new CommandResult(Status.ERROR, message, false, "");
    }

    /**
     * Creates the result of a blank line.
     *
     * @return the result
     */
    static CommandResult ignored() {
        return new CommandResult(Status.IGNORED, "", false, "");
    }

    /**
     * Returns a copy of this result that also carries a warning (for example a log-file problem).
     *
     * @param text the warning text
     * @return the new result
     */
    CommandResult withWarning(String text) {
        return new CommandResult(status, message, quit, text);
    }

    /**
     * Returns the outcome category.
     *
     * @return the status
     */
    public Status getStatus() {
        return status;
    }

    /**
     * Returns the text to show the user.
     *
     * @return the message (empty for ignored lines)
     */
    public String getMessage() {
        return message;
    }

    /**
     * Tells whether the program should stop.
     *
     * @return true after a successful {@code quit}
     */
    public boolean isQuit() {
        return quit;
    }

    /**
     * Returns a warning about a side problem, such as a log file that could not be written.
     *
     * @return the warning, or an empty string if there is none
     */
    public String getWarning() {
        return warning;
    }
}
