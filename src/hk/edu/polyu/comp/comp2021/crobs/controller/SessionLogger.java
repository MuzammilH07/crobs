package hk.edu.polyu.comp.comp2021.crobs.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Records every executed command in two files: an HTML table (operation index, command)
 * and a plain text file with one command per line. Both files are rewritten after every command,
 * so they are complete and valid even if the program is closed abruptly.
 */
public class SessionLogger {
    private final Path htmlFile;
    private final Path txtFile;
    private final List<String> commands = new ArrayList<>();

    /**
     * Creates the logger and writes the two (still empty) log files.
     *
     * @param htmlFile where to write the HTML log
     * @param txtFile  where to write the plain text log
     * @throws IOException if a file cannot be written
     */
    public SessionLogger(Path htmlFile, Path txtFile) throws IOException {
        this.htmlFile = htmlFile;
        this.txtFile = txtFile;
        write();
    }

    /**
     * Appends one command to both logs.
     *
     * @param command the command exactly as executed
     * @throws IOException if a file cannot be written
     */
    public void log(String command) throws IOException {
        commands.add(command);
        write();
    }

    private void write() throws IOException {
        createParentDirectory(htmlFile);
        createParentDirectory(txtFile);
        Files.write(htmlFile, buildHtml().getBytes(StandardCharsets.UTF_8));
        Files.write(txtFile, buildText().getBytes(StandardCharsets.UTF_8));
    }

    private static void createParentDirectory(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"UTF-8\">\n")
                .append("<title>Crobs Session Log</title>\n</head>\n<body>\n")
                .append("<table border=\"1\">\n")
                .append("<tr><th>Operation Index</th><th>Operation Command</th></tr>\n");
        for (int i = 0; i < commands.size(); i++) {
            html.append("<tr><td>").append(i + 1).append("</td><td>")
                    .append(escapeHtml(commands.get(i))).append("</td></tr>\n");
        }
        html.append("</table>\n</body>\n</html>\n");
        return html.toString();
    }

    private String buildText() {
        StringBuilder text = new StringBuilder();
        for (String command : commands) {
            text.append(command).append('\n');
        }
        return text.toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
