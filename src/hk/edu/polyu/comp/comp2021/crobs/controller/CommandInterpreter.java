package hk.edu.polyu.comp.comp2021.crobs.controller;

import hk.edu.polyu.comp.comp2021.crobs.model.Booking;
import hk.edu.polyu.comp.comp2021.crobs.model.CrobsException;
import hk.edu.polyu.comp.comp2021.crobs.model.CrobsSystem;
import hk.edu.polyu.comp.comp2021.crobs.model.Role;
import hk.edu.polyu.comp.comp2021.crobs.model.Room;
import hk.edu.polyu.comp.comp2021.crobs.model.RoomType;
import hk.edu.polyu.comp.comp2021.crobs.model.ScheduleEntry;
import hk.edu.polyu.comp.comp2021.crobs.view.TextFormatter;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads one line of text, works out which command it is, converts the arguments to proper types,
 * calls the model, and returns the text to show. Each command is a small handler registered by name,
 * so adding a command means adding one registration.
 */
public class CommandInterpreter {
    private static final int ANY_NUMBER = -1;
    private static final String OPTIONAL_MARK = "?";
    private static final String REST_MARK = "...";
    private static final String DATE_PARAM = "date(yyyy-MM-dd)";
    private static final String START_PARAM = "startTime(HH:mm)";
    private static final String END_PARAM = "endTime(HH:mm)";

    /** Carries out one command. */
    @FunctionalInterface
    private interface Handler {
        /**
         * Runs the command.
         *
         * @param args the arguments, without the command name, ready to be read in order
         * @return the text to show the user
         * @throws CrobsException if the command cannot be carried out
         */
        String run(Arguments args) throws CrobsException;
    }

    /**
     * A registered command: its usage text, accepted argument count and handler. The parameters are
     * given by name; a name ending in "?" is optional and a last name ending in "..." takes all the
     * remaining words (such as a booking purpose with spaces).
     */
    private static final class Spec {
        private final String usage;
        private final int minArgs;
        private final int maxArgs;
        private final Handler handler;

        private Spec(String name, String[] params, Handler handler) {
            StringBuilder text = new StringBuilder(name);
            int required = 0;
            boolean takesRest = false;
            for (String param : params) {
                boolean optional = param.endsWith(OPTIONAL_MARK);
                String bare = optional ? param.substring(0, param.length() - 1) : param;
                takesRest = bare.endsWith(REST_MARK);
                if (!optional) {
                    required++;
                }
                text.append(' ').append(optional ? "[" + bare + "]" : bare);
            }
            this.usage = text.toString();
            this.minArgs = required;
            this.maxArgs = takesRest ? ANY_NUMBER : params.length;
            this.handler = handler;
        }

        private boolean accepts(int count) {
            return count >= minArgs && (maxArgs == ANY_NUMBER || count <= maxArgs);
        }

        private String getUsage() {
            return usage;
        }

        private Handler getHandler() {
            return handler;
        }
    }

    private final CrobsSystem system;
    private final Map<String, Spec> commands = new LinkedHashMap<>();

    /**
     * Creates an interpreter that drives the given system.
     *
     * @param system the model to operate on
     */
    public CommandInterpreter(CrobsSystem system) {
        this.system = system;
        registerSessionCommands();
        registerUserCommands();
        registerRoomCommands();
        registerBookingCommands();
        registerHistoryCommands();
        register("quit", args -> "Goodbye.");
    }

    /**
     * Interprets and runs one line of input.
     *
     * @param line the raw text the user typed
     * @return what happened and what to show
     */
    public CommandResult execute(String line) {
        String trimmed = line == null ? "" : line.trim();
        if (trimmed.isEmpty()) {
            return CommandResult.ignored();
        }
        String[] tokens = trimmed.split("\\s+");
        Spec spec = commands.get(tokens[0]);
        if (spec == null) {
            return CommandResult.error("Unknown command '" + tokens[0] + "'. Available commands: "
                    + String.join(", ", commands.keySet()) + ".");
        }
        String[] args = Arrays.copyOfRange(tokens, 1, tokens.length);
        if (!spec.accepts(args.length)) {
            return CommandResult.error("Wrong number of arguments. Usage: " + spec.getUsage());
        }
        try {
            String message = spec.getHandler().run(new Arguments(args));
            return CommandResult.success(message, "quit".equals(tokens[0]));
        } catch (CrobsException e) {
            return CommandResult.error(e.getMessage());
        }
    }

    // ------------------------------------------------------------------ registration

    private void register(String name, Handler handler, String... params) {
        commands.put(name, new Spec(name, params, handler));
    }

    private void registerSessionCommands() {
        register("login", args -> "Logged in as " + TextFormatter.user(system.login(args.word())) + ".",
                "userID");
        register("logout", args -> "Logged out " + TextFormatter.user(system.logout()) + ".");
    }

    private void registerUserCommands() {
        register("addUser",
                args -> "Added user " + TextFormatter.user(system.addUser(args.rest())) + ".",
                "name...");
        register("removeUser", args -> {
            String id = args.word();
            int cancelled = system.removeUser(id);
            return "Removed user " + id + ". Cancelled " + cancelled + " booking(s).";
        }, "targetUserID");
        register("changeRole", args -> {
            String id = args.word();
            Role role = Role.fromLabel(args.word());
            return "Updated user " + TextFormatter.user(system.changeRole(id, role)) + ".";
        }, "targetUserID", "newRole(regular|admin)");
        register("listUsers", args -> TextFormatter.users(system.listUsers()));
    }

    private void registerRoomCommands() {
        register("addRoom", args -> {
            RoomType type = RoomType.fromLabel(args.word());
            int capacity = args.number("capacity");
            List<String> features = Room.parseFeatures(args.optionalWord());
            return "Added room " + TextFormatter.room(system.addRoom(type, capacity, features));
        }, "roomType", "capacity", "features?");
        register("modifyRoom", args -> "Updated room " + TextFormatter.room(modifyRoom(args)),
                "roomID", "field(type|capacity|features)", "newValue");
        register("deleteRoom", args -> {
            String id = args.word();
            int cancelled = system.deleteRoom(id);
            return "Deleted room " + id + ". Cancelled " + cancelled + " future booking(s).";
        }, "roomID");
        register("listRoom", args -> TextFormatter.room(system.listRoom(args.word())), "roomID");
        register("listAllRooms", args -> {
            List<Room> all = system.listAllRooms();
            return all.isEmpty() ? "There are no rooms." : TextFormatter.rooms(all);
        });
    }

    private void registerBookingCommands() {
        register("book", args -> {
            Booking booking = system.book(args.word(), args.date(), args.time(), args.time(), args.rest());
            return "Created booking " + TextFormatter.booking(booking);
        }, "roomID", DATE_PARAM, START_PARAM, END_PARAM, "purpose...");
        register("modifyBooking", args -> {
            Booking booking = system.modifyBooking(args.word(), args.word(), args.date(),
                    args.time(), args.time(), args.rest());
            return "Updated booking " + TextFormatter.booking(booking);
        }, "bookingID", "roomID", DATE_PARAM, START_PARAM, END_PARAM, "purpose...");
        register("deleteBooking", args -> {
            Booking booking = system.deleteBooking(args.word());
            return "Cancelled booking " + booking.getId() + ".";
        }, "bookingID");
        register("search", args -> {
            List<Room> found = system.search(args.date(), args.time(), args.time(),
                    args.number("minCapacity"), Room.parseFeatures(args.optionalWord()));
            return found.isEmpty() ? "No rooms are available for that request."
                    : found.size() + " room(s) available:\n" + TextFormatter.rooms(found);
        }, DATE_PARAM, START_PARAM, END_PARAM, "minCapacity", "features?");
        register("schedule", args -> {
            String roomId = args.word();
            List<ScheduleEntry> entries = system.schedule(roomId, args.date());
            if (entries.isEmpty()) {
                return "No bookings for room " + roomId + " in that week.";
            }
            StringBuilder text = new StringBuilder("Schedule for room " + roomId + ":");
            for (ScheduleEntry entry : entries) {
                text.append('\n').append(TextFormatter.scheduleEntry(entry));
            }
            return text.toString();
        }, "roomID", "weekStartDate(yyyy-MM-dd)");
        register("listBookings", args -> {
            List<Booking> mine = system.listBookings();
            return mine.isEmpty() ? "You have no bookings." : TextFormatter.bookings(mine);
        });
    }

    private void registerHistoryCommands() {
        register("undo", args -> "Undid: " + system.undo() + ".");
        register("redo", args -> "Redid: " + system.redo() + ".");
    }

    // ------------------------------------------------------------------ helpers

    private Room modifyRoom(Arguments args) throws CrobsException {
        String roomId = args.word();
        String field = args.word();
        String newValue = args.word();
        switch (field.toLowerCase()) {
            case "type":
                return system.modifyRoomType(roomId, RoomType.fromLabel(newValue));
            case "capacity":
                return system.modifyRoomCapacity(roomId, parseNumber(newValue));
            case "features":
                return system.modifyRoomFeatures(roomId, Room.parseFeatures(newValue));
            default:
                throw new CrobsException("Unknown room field '" + field
                        + "'. Valid fields: type, capacity, features.");
        }
    }

    private static int parseNumber(String text) throws CrobsException {
        return new Arguments(new String[] {text}).number("capacity");
    }
}
