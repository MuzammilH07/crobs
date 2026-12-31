package hk.edu.polyu.comp.comp2021.crobs.controller;

import hk.edu.polyu.comp.comp2021.crobs.view.ConsoleView;

import java.io.BufferedReader;
import java.io.IOException;

/** Runs the read-execute-print loop of the command line interface. */
public class CrobsController {
    private final CrobsSession session;
    private final ConsoleView view;

    /**
     * Wires the pieces of the command line interface together.
     *
     * @param interpreter turns text into model calls
     * @param view        prints to the console
     * @param logger      records executed commands
     */
    public CrobsController(CommandInterpreter interpreter, ConsoleView view, SessionLogger logger) {
        this.session = new CrobsSession(interpreter, logger);
        this.view = view;
    }

    /**
     * Reads commands until {@code quit} or the end of the input.
     *
     * @param in the source of commands
     * @throws IOException if reading fails
     */
    public void run(BufferedReader in) throws IOException {
        view.showWelcome();
        boolean running = true;
        while (running) {
            view.showPrompt();
            String line = in.readLine();
            running = line != null && handle(line);
        }
    }

    private boolean handle(String line) {
        CommandResult result = session.submit(line);
        switch (result.getStatus()) {
            case SUCCESS:
                view.showMessage(result.getMessage());
                break;
            case ERROR:
                view.showError(result.getMessage());
                break;
            default:
                break;
        }
        if (!result.getWarning().isEmpty()) {
            view.showError(result.getWarning());
        }
        return !result.isQuit();
    }
}
