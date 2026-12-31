package hk.edu.polyu.comp.comp2021.crobs.view;

import java.io.PrintStream;

/** Everything that is printed to the console goes through here. */
public class ConsoleView {
    private final PrintStream out;

    /**
     * Creates a view that prints to the given stream.
     *
     * @param out where to print
     */
    public ConsoleView(PrintStream out) {
        this.out = out;
    }

    /** Prints the greeting shown when Crobs starts. */
    public void showWelcome() {
        out.println("Crobs - Campus Room Booking System");
        out.println("The superadmin has user ID U0. Type 'login U0' to begin, or 'quit' to exit.");
    }

    /** Prints the prompt that invites the next command. */
    public void showPrompt() {
        out.print("crobs> ");
        out.flush();
    }

    /**
     * Prints the result of a command that worked.
     *
     * @param message the text to show
     */
    public void showMessage(String message) {
        out.println(message);
    }

    /**
     * Prints an error message.
     *
     * @param message the reason the command failed
     */
    public void showError(String message) {
        out.println("Error: " + message);
    }
}
