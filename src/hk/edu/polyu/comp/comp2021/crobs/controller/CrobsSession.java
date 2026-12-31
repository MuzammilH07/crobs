package hk.edu.polyu.comp.comp2021.crobs.controller;

import java.io.IOException;

/**
 * One running Crobs session: runs each line through the interpreter and records every
 * command that was carried out in the log files. Both the command line and the graphical
 * interface go through this class, so they behave and log identically.
 */
public class CrobsSession {
    private final CommandInterpreter interpreter;
    private final SessionLogger logger;

    /**
     * Creates a session.
     *
     * @param interpreter turns text into model calls
     * @param logger      records executed commands
     */
    public CrobsSession(CommandInterpreter interpreter, SessionLogger logger) {
        this.interpreter = interpreter;
        this.logger = logger;
    }

    /**
     * Runs one line. A command that succeeds is logged; a refused or blank one is not.
     *
     * @param line the raw text of the command
     * @return the result, carrying a warning if the log files could not be written
     */
    public CommandResult submit(String line) {
        CommandResult result = interpreter.execute(line);
        if (result.getStatus() != CommandResult.Status.SUCCESS) {
            return result;
        }
        try {
            logger.log(line.trim());
            return result;
        } catch (IOException e) {
            return result.withWarning("Could not write to the log files: " + e.getMessage());
        }
    }
}
