package hk.edu.polyu.comp.comp2021.crobs.view;

import hk.edu.polyu.comp.comp2021.crobs.controller.CommandResult;
import hk.edu.polyu.comp.comp2021.crobs.controller.GuiController;
import hk.edu.polyu.comp.comp2021.crobs.model.Booking;
import hk.edu.polyu.comp.comp2021.crobs.model.Room;
import hk.edu.polyu.comp.comp2021.crobs.model.RoomType;
import hk.edu.polyu.comp.comp2021.crobs.model.User;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * The graphical interface of Crobs. It only draws things and collects input: every action becomes the
 * same command text as in the console and is sent to the {@link GuiController}. The tables on the tabs
 * show the rooms, your bookings and (for admins) the users, and are redrawn after every command.
 */
public class CrobsFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String[] ROOM_COLUMNS = {"ID", "Type", "Capacity", "Features"};
    private static final String[] BOOKING_COLUMNS = {"ID", "Room", "Date", "Start", "End", "Purpose"};
    private static final String[] USER_COLUMNS = {"ID", "Name", "Role"};
    private static final String[] ROOM_TYPES = roomTypeLabels();
    private static final String[] ROLES = {"regular", "admin"};
    private static final String[] ROOM_FIELDS = {"type", "capacity", "features"};
    private static final String DEFAULT_START = "09:00";
    private static final String DEFAULT_END = "10:00";
    private static final int WINDOW_WIDTH = 1100;
    private static final int WINDOW_HEIGHT = 720;
    private static final int TEXT_FIELD_COLUMNS = 14;
    private static final int RESULT_ROWS = 8;
    private static final int CONSOLE_ROWS = 9;
    private static final int GAP = 6;
    private static final int DIALOG_WIDTH = 380;
    private static final float TITLE_FONT_SIZE = 15f;

    private final transient GuiController controller;
    private final JLabel statusLabel = new JLabel();
    private final DefaultTableModel roomModel = readOnlyModel(ROOM_COLUMNS);
    private final DefaultTableModel bookingModel = readOnlyModel(BOOKING_COLUMNS);
    private final DefaultTableModel userModel = readOnlyModel(USER_COLUMNS);
    private final JTable roomTable = new JTable(roomModel);
    private final JTable bookingTable = new JTable(bookingModel);
    private final JTable userTable = new JTable(userModel);
    private final JTextArea console = new JTextArea(CONSOLE_ROWS, 1);
    private final JTextField commandField = new JTextField();
    private final JTextArea searchResult = new JTextArea(RESULT_ROWS, 1);
    private final JTextArea scheduleResult = new JTextArea(RESULT_ROWS, 1);
    private final JTextField searchDate = new JTextField(LocalDate.now().toString(), TEXT_FIELD_COLUMNS);
    private final JTextField searchStart = new JTextField(DEFAULT_START, TEXT_FIELD_COLUMNS);
    private final JTextField searchEnd = new JTextField(DEFAULT_END, TEXT_FIELD_COLUMNS);
    private final JTextField searchCapacity = new JTextField("1", TEXT_FIELD_COLUMNS);
    private final JTextField searchFeatures = new JTextField(TEXT_FIELD_COLUMNS);
    private final JTextField scheduleRoom = new JTextField(TEXT_FIELD_COLUMNS);
    private final JTextField scheduleWeek = new JTextField(LocalDate.now().toString(), TEXT_FIELD_COLUMNS);

    private final ArrayList<JButton> loggedOutButtons = new ArrayList<>();
    private final ArrayList<JButton> userButtons = new ArrayList<>();
    private final ArrayList<JButton> adminButtons = new ArrayList<>();
    private final ArrayList<JButton> superadminButtons = new ArrayList<>();
    private final JButton undoButton = new JButton("Undo");
    private final JButton redoButton = new JButton("Redo");

    /**
     * Builds the window.
     *
     * @param controller the controller that runs commands and supplies the data to draw
     */
    public CrobsFrame(GuiController controller) {
        super("Crobs - Campus Room Booking System");
        this.controller = controller;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            /**
             * Logs {@code quit} and closes the window when the user closes it.
             *
             * @param event the window event
             */
            @Override
            public void windowClosing(WindowEvent event) {
                quit();
            }
        });
        setLayout(new BorderLayout(GAP, GAP));
        add(buildTopBar(), BorderLayout.NORTH);
        add(buildActionPanel(), BorderLayout.WEST);
        add(buildCenter(), BorderLayout.CENTER);
        setSize(new Dimension(WINDOW_WIDTH, WINDOW_HEIGHT));
        setLocationRelativeTo(null);
        append("Welcome to Crobs. The superadmin has user ID U0 - click Login to begin.");
        refresh();
    }

    // ------------------------------------------------------------------ building the window

    private static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            /**
             * Makes every cell read-only.
             *
             * @param row    the row
             * @param column the column
             * @return always false
             */
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(GAP, GAP));
        bar.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, 0, GAP));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
        bar.add(statusLabel, BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.add(button("Login", this::login, loggedOutButtons));
        buttons.add(button("Logout", () -> run("logout"), userButtons));
        buttons.add(undoButton);
        buttons.add(redoButton);
        undoButton.addActionListener(event -> run("undo"));
        redoButton.addActionListener(event -> run("redo"));
        buttons.add(button("Quit", this::quit, null));
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildActionPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, GAP, GAP));
        panel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, 0));
        panel.add(group("Users", new JButton[] {
            button("Add user", this::addUser, adminButtons),
            button("Remove user", this::removeUser, adminButtons),
            button("Change role", this::changeRole, superadminButtons)}));
        panel.add(group("Rooms", new JButton[] {
            button("Add room", this::addRoom, adminButtons),
            button("Modify room", this::modifyRoom, adminButtons),
            button("Delete room", this::deleteRoom, adminButtons)}));
        panel.add(group("Bookings", new JButton[] {
            button("Book a room", this::book, userButtons),
            button("Modify booking", this::modifyBooking, userButtons),
            button("Delete booking", this::deleteBooking, userButtons)}));
        return panel;
    }

    private static JPanel group(String title, JButton[] buttons) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 2, 2));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        for (JButton button : buttons) {
            panel.add(button);
        }
        return panel;
    }

    private JButton button(String text, Runnable action, List<JButton> group) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        if (group != null) {
            group.add(button);
        }
        return button;
    }

    private JComponent buildCenter() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Rooms", new JScrollPane(roomTable));
        tabs.addTab("My bookings", new JScrollPane(bookingTable));
        tabs.addTab("Users (admin)", new JScrollPane(userTable));
        tabs.addTab("Room schedule", buildSchedulePanel());
        tabs.addTab("Search rooms", buildSearchPanel());
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, buildConsole());
        split.setResizeWeight(1);
        split.setBorder(BorderFactory.createEmptyBorder(0, 0, GAP, GAP));
        return split;
    }

    private JPanel buildSearchPanel() {
        JPanel form = new JPanel(new GridLayout(0, 2, GAP, GAP));
        addField(form, "Date (yyyy-MM-dd)", searchDate);
        addField(form, "Start time (HH:mm)", searchStart);
        addField(form, "End time (HH:mm)", searchEnd);
        addField(form, "Minimum capacity", searchCapacity);
        addField(form, "Features (comma-separated, optional)", searchFeatures);
        return formWithResult(form, "Search", this::search, searchResult);
    }

    private JPanel buildSchedulePanel() {
        JPanel form = new JPanel(new GridLayout(0, 2, GAP, GAP));
        addField(form, "Room ID", scheduleRoom);
        addField(form, "Week start date (yyyy-MM-dd)", scheduleWeek);
        return formWithResult(form, "Show schedule", this::schedule, scheduleResult);
    }

    private JPanel formWithResult(JPanel form, String buttonText, Runnable action, JTextArea result) {
        JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
        panel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        JPanel top = new JPanel(new BorderLayout(GAP, GAP));
        top.add(form, BorderLayout.CENTER);
        top.add(button(buttonText, action, userButtons), BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);
        result.setEditable(false);
        result.setFont(new Font(Font.MONOSPACED, Font.PLAIN, result.getFont().getSize()));
        panel.add(new JScrollPane(result), BorderLayout.CENTER);
        return panel;
    }

    private static void addField(JPanel form, String label, JTextField field) {
        form.add(new JLabel(label));
        form.add(field);
    }

    private JPanel buildConsole() {
        JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
        panel.setBorder(BorderFactory.createTitledBorder("Command console (every command can also be typed here)"));
        console.setEditable(false);
        console.setLineWrap(true);
        console.setWrapStyleWord(true);
        console.setFont(new Font(Font.MONOSPACED, Font.PLAIN, console.getFont().getSize()));
        panel.add(new JScrollPane(console), BorderLayout.CENTER);
        JPanel input = new JPanel(new BorderLayout(GAP, GAP));
        input.add(new JLabel("crobs>"), BorderLayout.WEST);
        input.add(commandField, BorderLayout.CENTER);
        commandField.addActionListener(event -> {
            String text = commandField.getText();
            commandField.setText("");
            run(text);
        });
        panel.add(input, BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ running commands

    /** Sends a command to the controller, shows what happened and redraws the window. */
    private void run(String command) {
        if (command == null || command.trim().isEmpty()) {
            return;
        }
        CommandResult result = controller.submit(command);
        append("crobs> " + command.trim());
        switch (result.getStatus()) {
            case SUCCESS:
                append(result.getMessage());
                break;
            case ERROR:
                append("Error: " + result.getMessage());
                JOptionPane.showMessageDialog(this, result.getMessage(), "Crobs", JOptionPane.WARNING_MESSAGE);
                break;
            default:
                break;
        }
        if (!result.getWarning().isEmpty()) {
            append("Error: " + result.getWarning());
        }
        refresh();
        if (result.isQuit()) {
            dispose();
        }
    }

    /** Runs a command and also copies its output into a tab's result area. */
    private void runInto(String command, JTextArea area) {
        CommandResult result = controller.submit(command);
        append("crobs> " + command);
        String text = result.getStatus() == CommandResult.Status.ERROR
                ? "Error: " + result.getMessage() : result.getMessage();
        area.setText(text);
        append(text);
        if (!result.getWarning().isEmpty()) {
            append("Error: " + result.getWarning());
        }
        refresh();
    }

    private void append(String text) {
        console.append(text + "\n");
        console.setCaretPosition(console.getDocument().getLength());
    }

    private void quit() {
        run("quit");
    }

    // ------------------------------------------------------------------ redrawing

    private void refresh() {
        User user = controller.getCurrentUser();
        boolean loggedIn = user != null;
        boolean admin = loggedIn && user.isAdmin();
        boolean superadmin = loggedIn && user.canChangeRoles();
        statusLabel.setText(loggedIn
                ? "Logged in as " + user.getId() + " (" + user.getName() + ", " + user.getRole() + ")"
                : "Not logged in");
        enable(loggedOutButtons, !loggedIn);
        enable(userButtons, loggedIn);
        enable(adminButtons, admin);
        enable(superadminButtons, superadmin);
        undoButton.setEnabled(loggedIn && controller.canUndo());
        redoButton.setEnabled(loggedIn && controller.canRedo());
        fillRooms();
        fillBookings();
        fillUsers();
    }

    private static void enable(List<JButton> buttons, boolean enabled) {
        for (JButton button : buttons) {
            button.setEnabled(enabled);
        }
    }

    private void fillRooms() {
        roomModel.setRowCount(0);
        for (Room room : controller.getRooms()) {
            String features = room.getFeatures().isEmpty() ? "-" : String.join(",", room.getFeatures());
            roomModel.addRow(new Object[] {room.getId(), room.getType(), room.getCapacity(), features});
        }
    }

    private void fillBookings() {
        bookingModel.setRowCount(0);
        for (Booking booking : controller.getMyBookings()) {
            bookingModel.addRow(new Object[] {booking.getId(), booking.getRoomId(), booking.getDate(),
                booking.getStartTime(), booking.getEndTime(), booking.getPurpose()});
        }
    }

    private void fillUsers() {
        userModel.setRowCount(0);
        for (User user : controller.getUsers()) {
            userModel.addRow(new Object[] {user.getId(), user.getName(), user.getRole()});
        }
    }

    // ------------------------------------------------------------------ actions

    private void login() {
        String[] values = ask("Login", new String[] {"User ID"}, new String[] {selected(userTable, 0, "U0")});
        if (values != null) {
            run("login " + values[0]);
        }
    }

    private void addUser() {
        String[] values = ask("Add user", new String[] {"Name"}, new String[] {""});
        if (values != null) {
            run("addUser " + values[0]);
        }
    }

    private void removeUser() {
        String[] values = ask("Remove user", new String[] {"User ID"}, new String[] {selected(userTable, 0, "")});
        if (values != null) {
            run("removeUser " + values[0]);
        }
    }

    private void changeRole() {
        String[] values = askWithChoices("Change role", new String[] {"User ID", "New role"},
                new String[] {selected(userTable, 0, ""), ROLES[0]}, new String[][] {null, ROLES});
        if (values != null) {
            run("changeRole " + values[0] + " " + values[1]);
        }
    }

    private void addRoom() {
        String[] values = askWithChoices("Add room",
                new String[] {"Room type", "Capacity", "Features (comma-separated, optional)"},
                new String[] {ROOM_TYPES[0], "", ""}, new String[][] {ROOM_TYPES, null, null});
        if (values != null) {
            run(("addRoom " + values[0] + " " + values[1] + " " + values[2]).trim());
        }
    }

    private void modifyRoom() {
        String[] values = askWithChoices("Modify room",
                new String[] {"Room ID", "Field", "New value"},
                new String[] {selected(roomTable, 0, ""), ROOM_FIELDS[0], ""},
                new String[][] {null, ROOM_FIELDS, null});
        if (values != null) {
            run("modifyRoom " + values[0] + " " + values[1] + " " + values[2]);
        }
    }

    private void deleteRoom() {
        String[] values = ask("Delete room", new String[] {"Room ID"}, new String[] {selected(roomTable, 0, "")});
        if (values != null) {
            run("deleteRoom " + values[0]);
        }
    }

    private void book() {
        String[] values = ask("Book a room",
                new String[] {"Room ID", "Date (yyyy-MM-dd)", "Start (HH:mm)", "End (HH:mm)", "Purpose"},
                new String[] {selected(roomTable, 0, ""), LocalDate.now().toString(),
                    DEFAULT_START, DEFAULT_END, ""});
        if (values != null) {
            run("book " + String.join(" ", values));
        }
    }

    private void modifyBooking() {
        String[] fallbacks = {"", "", LocalDate.now().toString(), DEFAULT_START, DEFAULT_END, ""};
        String[] defaults = new String[fallbacks.length];
        for (int column = 0; column < defaults.length; column++) {
            defaults[column] = selected(bookingTable, column, fallbacks[column]);
        }
        String[] values = ask("Modify booking", new String[] {"Booking ID", "Room ID", "Date (yyyy-MM-dd)",
            "Start (HH:mm)", "End (HH:mm)", "Purpose"}, defaults);
        if (values != null) {
            run("modifyBooking " + String.join(" ", values));
        }
    }

    private void deleteBooking() {
        String[] values = ask("Delete booking", new String[] {"Booking ID"},
                new String[] {selected(bookingTable, 0, "")});
        if (values != null) {
            run("deleteBooking " + values[0]);
        }
    }

    private void search() {
        runInto(("search " + searchDate.getText().trim() + " " + searchStart.getText().trim() + " "
                + searchEnd.getText().trim() + " " + searchCapacity.getText().trim() + " "
                + searchFeatures.getText().trim()).trim(), searchResult);
    }

    private void schedule() {
        runInto("schedule " + scheduleRoom.getText().trim() + " " + scheduleWeek.getText().trim(),
                scheduleResult);
    }

    // ------------------------------------------------------------------ dialogs

    private static String selected(JTable table, int column, String fallback) {
        int row = table.getSelectedRow();
        return row < 0 ? fallback : String.valueOf(table.getValueAt(row, column));
    }

    private String[] ask(String title, String[] labels, String[] defaults) {
        return askWithChoices(title, labels, defaults, new String[labels.length][]);
    }

    /**
     * Shows a small form and returns what the user entered.
     *
     * @param title    the dialog title
     * @param labels   one label per field
     * @param defaults the starting value of each field
     * @param choices  for each field, the allowed values (shown as a drop-down) or null for free text
     * @return the entered values with surrounding spaces removed, or null if canceled
     */
    private String[] askWithChoices(String title, String[] labels, String[] defaults, String[][] choices) {
        JPanel form = new JPanel(new GridLayout(0, 2, GAP, GAP));
        form.setPreferredSize(new Dimension(DIALOG_WIDTH, labels.length * (TEXT_FIELD_COLUMNS + GAP * 2)));
        List<Supplier<String>> readers = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]));
            if (choices[i] == null) {
                JTextField field = new JTextField(defaults[i]);
                readers.add(field::getText);
                form.add(field);
            } else {
                JComboBox<String> box = new JComboBox<>(choices[i]);
                box.setSelectedItem(defaults[i]);
                readers.add(() -> String.valueOf(box.getSelectedItem()));
                form.add(box);
            }
        }
        int answer = JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return null;
        }
        String[] values = new String[labels.length];
        for (int i = 0; i < values.length; i++) {
            values[i] = readers.get(i).get().trim();
        }
        return values;
    }

    private static String[] roomTypeLabels() {
        RoomType[] types = RoomType.values();
        String[] labels = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            labels[i] = types[i].getLabel();
        }
        return labels;
    }
}
