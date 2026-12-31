package hk.edu.polyu.comp.comp2021.crobs;

import hk.edu.polyu.comp.comp2021.crobs.controller.CommandInterpreter;
import hk.edu.polyu.comp.comp2021.crobs.controller.CrobsController;
import hk.edu.polyu.comp.comp2021.crobs.controller.CrobsSession;
import hk.edu.polyu.comp.comp2021.crobs.controller.GuiController;
import hk.edu.polyu.comp.comp2021.crobs.controller.SessionLogger;
import hk.edu.polyu.comp.comp2021.crobs.model.CrobsSystem;
import hk.edu.polyu.comp.comp2021.crobs.view.ConsoleView;
import hk.edu.polyu.comp.comp2021.crobs.view.CrobsFrame;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import javax.swing.SwingUtilities;

/**
 * Entry point. Usage:
 * {@code java hk.edu.polyu.comp.comp2021.crobs.Application -html <log.html> -txt <log.txt> [-gui]}
 * Without {@code -gui} Crobs runs in the console; with it, a window opens as well.
 */
public final class Application {
    private static final String HTML_OPTION = "-html";
    private static final String TXT_OPTION = "-txt";
    private static final String GUI_OPTION = "-gui";
    private static final String USAGE = "Usage: java hk.edu.polyu.comp.comp2021.crobs.Application "
            + HTML_OPTION + " <log.html> " + TXT_OPTION + " <log.txt> [" + GUI_OPTION + "]";

    private Application() {
    }

    /**
     * Starts Crobs.
     *
     * @param args the command line: {@code -html <file> -txt <file>} and optionally {@code -gui}
     */
    public static void main(String[] args) {
        Map<String, String> options = parse(args);
        if (options == null) {
            System.err.println(USAGE);
            return;
        }
        try {
            SessionLogger logger = new SessionLogger(Paths.get(options.get(HTML_OPTION)),
                    Paths.get(options.get(TXT_OPTION)));
            CrobsSystem system = new CrobsSystem();
            CommandInterpreter interpreter = new CommandInterpreter(system);
            if (options.containsKey(GUI_OPTION)) {
                startGui(new GuiController(new CrobsSession(interpreter, logger), system));
            } else {
                CrobsController controller = new CrobsController(interpreter,
                        new ConsoleView(System.out), logger);
                controller.run(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)));
            }
        } catch (IOException | InvalidPathException e) {
            System.err.println("Cannot start Crobs: " + e.getMessage());
        }
    }

    private static void startGui(GuiController controller) {
        SwingUtilities.invokeLater(() -> new CrobsFrame(controller).setVisible(true));
    }

    /**
     * Reads the command line options.
     *
     * @param args the raw arguments
     * @return the option values (the {@code -gui} flag has an empty value), or null if the arguments are invalid
     */
    private static Map<String, String> parse(String[] args) {
        Map<String, String> options = new HashMap<>();
        int i = 0;
        while (i < args.length) {
            String name = args[i];
            if (GUI_OPTION.equals(name)) {
                options.put(name, "");
                i++;
            } else if ((HTML_OPTION.equals(name) || TXT_OPTION.equals(name))
                    && i + 1 < args.length && !options.containsKey(name)) {
                options.put(name, args[i + 1]);
                i += 2;
            } else {
                return null;
            }
        }
        return options.containsKey(HTML_OPTION) && options.containsKey(TXT_OPTION) ? options : null;
    }
}
