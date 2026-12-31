package hk.edu.polyu.comp.comp2021.crobs.model;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The heart of Crobs: holds all users, rooms and bookings, and enforces every business rule
 * (permissions, conflicts, ID generation). It knows nothing about text commands or the console.
 *
 * <p>Every operation that needs a logged-in user or an admin checks that itself and throws a
 * {@link CrobsException} with a user-readable message when it cannot be done.
 */
public class CrobsSystem {
    /** ID of the superadmin that is created automatically at start-up. */
    public static final String SUPERADMIN_ID = "U0";

    private static final String SUPERADMIN_NAME = "superadmin";
    private static final int DAYS_IN_WEEK = 7;

    private final Clock clock;
    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();
    private int nextUserNumber = 1;
    private int nextRoomNumber = 1;
    private int nextBookingNumber = 1;
    private final History history = new History();
    private Optional<User> currentUser = Optional.empty();

    /** Creates a system that uses the real clock. */
    public CrobsSystem() {
        this(Clock.systemDefaultZone());
    }

    /**
     * Creates a system with a given clock (useful for tests) and the superadmin user.
     *
     * @param clock the source of "today" for deciding which bookings are in the future
     */
    public CrobsSystem(Clock clock) {
        this.clock = clock;
        users.put(SUPERADMIN_ID, Role.SUPERADMIN.newUser(SUPERADMIN_ID, SUPERADMIN_NAME));
    }

    // ------------------------------------------------------------------ session

    /**
     * Logs in as an existing user.
     *
     * @param userId the ID of the user
     * @return the user now logged in
     * @throws CrobsException if someone is already logged in or the ID is unknown
     */
    public User login(String userId) throws CrobsException {
        if (currentUser.isPresent()) {
            throw new CrobsException("Already logged in as " + currentUser.get().getId()
                    + ". Please logout first.");
        }
        User user = findUser(userId);
        currentUser = Optional.of(user);
        return user;
    }

    /**
     * Logs out the current user.
     *
     * @return the user who was logged out
     * @throws CrobsException if nobody is logged in
     */
    public User logout() throws CrobsException {
        User previous = requireLogin();
        currentUser = Optional.empty();
        return previous;
    }

    /**
     * Returns the logged-in user.
     *
     * @return the current user, or null when nobody is logged in
     */
    public User getCurrentUser() {
        return currentUser.orElse(null);
    }

    // ------------------------------------------------------------------ users

    /**
     * Adds a regular user (admin only).
     *
     * @param name the display name
     * @return the new user, with a generated ID
     * @throws CrobsException if not an admin or the name is blank
     */
    public User addUser(String name) throws CrobsException {
        User actor = requireAdmin();
        if (name == null || name.trim().isEmpty()) {
            throw new CrobsException("User name must not be empty.");
        }
        Snapshot before = snapshot();
        String id = "U" + nextUserNumber++;
        User user = Role.REGULAR.newUser(id, name.trim());
        users.put(id, user);
        commit(actor, "addUser " + id, before);
        return user;
    }

    /**
     * Removes a regular user and cancels all of that user's bookings (admin only).
     *
     * @param targetUserId the ID of the user to remove
     * @return how many bookings were canceled
     * @throws CrobsException if not an admin, the ID is unknown, or the target is not a regular user
     */
    public int removeUser(String targetUserId) throws CrobsException {
        User actor = requireAdmin();
        User target = findUser(targetUserId);
        if (!target.canBeRemoved()) {
            throw new CrobsException("Only regular users can be removed. "
                    + target.getId() + " is " + target.getRole() + ".");
        }
        Snapshot before = snapshot();
        users.remove(target.getId());
        int cancelled = 0;
        Iterator<Booking> it = bookings.values().iterator();
        while (it.hasNext()) {
            if (it.next().getOwnerId().equals(target.getId())) {
                it.remove();
                cancelled++;
            }
        }
        commit(actor, "removeUser " + target.getId(), before);
        return cancelled;
    }

    /**
     * Lists every user in the order they were created (admin only).
     *
     * @return all users, starting with the superadmin
     * @throws CrobsException if not an admin
     */
    public List<User> listUsers() throws CrobsException {
        requireAdmin();
        return new ArrayList<>(users.values());
    }

    /**
     * Changes another user's role between regular and admin (superadmin only).
     *
     * @param targetUserId the user whose role changes
     * @param newRole      REGULAR or ADMIN
     * @return the updated user
     * @throws CrobsException if the caller is not the superadmin, the ID is unknown,
     *                        the target is the superadmin, or the new role is invalid or unchanged
     */
    public User changeRole(String targetUserId, Role newRole) throws CrobsException {
        User caller = requireLogin();
        if (!caller.canChangeRoles()) {
            throw new CrobsException("Only the superadmin can change roles.");
        }
        User target = findUser(targetUserId);
        if (target.getRole() == Role.SUPERADMIN) {
            throw new CrobsException("The superadmin's role cannot be changed.");
        }
        if (newRole == Role.SUPERADMIN) {
            throw new CrobsException("There can only be one superadmin. Choose regular or admin.");
        }
        if (target.getRole() == newRole) {
            throw new CrobsException(target.getId() + " is already " + newRole + ".");
        }
        // A user's kind is fixed at creation, so promoting or demoting means swapping in
        // a new object of the right kind with the same ID and name (bookings refer to the ID only).
        Snapshot before = snapshot();
        User replacement = newRole.newUser(target.getId(), target.getName());
        users.put(replacement.getId(), replacement);
        commit(caller, "changeRole " + target.getId() + " " + newRole, before);
        return replacement;
    }

    // ------------------------------------------------------------------ rooms

    /**
     * Adds a room (admin only).
     *
     * @param type     the room type
     * @param capacity the number of seats, must be positive
     * @param features the room's features
     * @return the new room, with a generated ID
     * @throws CrobsException if not an admin or the capacity is not positive
     */
    public Room addRoom(RoomType type, int capacity, List<String> features) throws CrobsException {
        User actor = requireAdmin();
        requirePositiveCapacity(capacity);
        Snapshot before = snapshot();
        String id = "R" + nextRoomNumber++;
        Room room = new Room(id, type, capacity, features);
        rooms.put(id, room);
        commit(actor, "addRoom " + id, before);
        return room;
    }

    /**
     * Changes the type of room (admin only).
     *
     * @param roomId the room to change
     * @param type   the new type
     * @return the updated room
     * @throws CrobsException if not an admin or the room does not exist
     */
    public Room modifyRoomType(String roomId, RoomType type) throws CrobsException {
        User actor = requireAdmin();
        Room room = findRoom(roomId);
        Snapshot before = snapshot();
        room.setType(type);
        commit(actor, "modifyRoom " + room.getId() + " type", before);
        return room;
    }

    /**
     * Changes the capacity of a room (admin only).
     *
     * @param roomId   the room to change
     * @param capacity the new capacity, must be positive
     * @return the updated room
     * @throws CrobsException if not an admin, the room does not exist, or the capacity is not positive
     */
    public Room modifyRoomCapacity(String roomId, int capacity) throws CrobsException {
        User actor = requireAdmin();
        Room room = findRoom(roomId);
        requirePositiveCapacity(capacity);
        Snapshot before = snapshot();
        room.setCapacity(capacity);
        commit(actor, "modifyRoom " + room.getId() + " capacity", before);
        return room;
    }

    /**
     * Replaces the features of a room (admin only).
     *
     * @param roomId   the room to change
     * @param features the new features
     * @return the updated room
     * @throws CrobsException if not an admin or the room does not exist
     */
    public Room modifyRoomFeatures(String roomId, List<String> features) throws CrobsException {
        User actor = requireAdmin();
        Room room = findRoom(roomId);
        Snapshot before = snapshot();
        room.setFeatures(features);
        commit(actor, "modifyRoom " + room.getId() + " features", before);
        return room;
    }

    /**
     * Deletes a room and cancels its bookings dated today or later (admin only).
     *
     * @param roomId the room to delete
     * @return how many bookings were canceled
     * @throws CrobsException if not an admin or the room does not exist
     */
    public int deleteRoom(String roomId) throws CrobsException {
        User actor = requireAdmin();
        Room room = findRoom(roomId);
        Snapshot before = snapshot();
        rooms.remove(room.getId());
        LocalDate today = LocalDate.now(clock);
        int cancelled = 0;
        Iterator<Booking> it = bookings.values().iterator();
        while (it.hasNext()) {
            Booking booking = it.next();
            if (booking.getRoomId().equals(room.getId()) && !booking.getDate().isBefore(today)) {
                it.remove();
                cancelled++;
            }
        }
        commit(actor, "deleteRoom " + room.getId(), before);
        return cancelled;
    }

    /**
     * Looks up one room.
     *
     * @param roomId the room's ID
     * @return the room
     * @throws CrobsException if nobody is logged in or the room does not exist
     */
    public Room listRoom(String roomId) throws CrobsException {
        requireLogin();
        return findRoom(roomId);
    }

    /**
     * Lists every room in ascending ID order.
     *
     * @return all rooms
     * @throws CrobsException if nobody is logged in
     */
    public List<Room> listAllRooms() throws CrobsException {
        requireLogin();
        return new ArrayList<>(rooms.values());
    }

    // ------------------------------------------------------------------ bookings

    /**
     * Creates a booking for the logged-in user.
     *
     * @param roomId  the room to book
     * @param date    the date
     * @param start   start time (inclusive)
     * @param end     end time (exclusive), must be after start
     * @param purpose why the room is needed
     * @return the new booking, with a generated ID
     * @throws CrobsException if not logged in, the room is unknown, the times or purpose are invalid,
     *                        or the slot conflicts with another booking
     */
    public Booking book(String roomId, LocalDate date, LocalTime start, LocalTime end,
                        String purpose) throws CrobsException {
        User user = requireLogin();
        Room room = findRoom(roomId);
        validateSlot(start, end);
        requirePurpose(purpose);
        requireNoConflict(room.getId(), date, start, end, null);
        Snapshot before = snapshot();
        String id = "B" + nextBookingNumber++;
        Booking booking = new Booking(id, user.getId(), room.getId(), date, start, end, purpose.trim());
        bookings.put(id, booking);
        commit(user, "book " + id, before);
        return booking;
    }

    /**
     * Changes room, date, times and purpose of one of the logged-in user's own bookings.
     * The ID and owner stay the same.
     *
     * @param bookingId the booking to change
     * @param roomId    the new room
     * @param date      the new date
     * @param start     the new start time
     * @param end       the new end time
     * @param purpose   the new purpose
     * @return the updated booking
     * @throws CrobsException if not logged in, the booking is unknown or not the user's,
     *                        the room is unknown, the new values are invalid, or the new slot conflicts
     */
    public Booking modifyBooking(String bookingId, String roomId, LocalDate date,
                                 LocalTime start, LocalTime end, String purpose) throws CrobsException {
        User user = requireLogin();
        Booking existing = findOwnBooking(user, bookingId);
        Room room = findRoom(roomId);
        validateSlot(start, end);
        requirePurpose(purpose);
        requireNoConflict(room.getId(), date, start, end, existing.getId());
        Snapshot before = snapshot();
        Booking updated = new Booking(existing.getId(), existing.getOwnerId(), room.getId(),
                date, start, end, purpose.trim());
        bookings.put(updated.getId(), updated);
        commit(user, "modifyBooking " + updated.getId(), before);
        return updated;
    }

    /**
     * Cancels one of the logged-in user's own bookings.
     *
     * @param bookingId the booking to cancel
     * @return the booking that was removed
     * @throws CrobsException if not logged in or the booking is unknown or not the user's
     */
    public Booking deleteBooking(String bookingId) throws CrobsException {
        User user = requireLogin();
        Booking existing = findOwnBooking(user, bookingId);
        Snapshot before = snapshot();
        bookings.remove(existing.getId());
        commit(user, "deleteBooking " + existing.getId(), before);
        return existing;
    }

    /**
     * Finds rooms that are big enough, have all the features, and are free for a time slot.
     *
     * @param date        the date
     * @param start       start time
     * @param end         end time, must be after start
     * @param minCapacity the smallest acceptable capacity, must not be negative
     * @param features    features the room must have (can be empty)
     * @return matching rooms in ascending ID order
     * @throws CrobsException if not logged in or an argument is invalid
     */
    public List<Room> search(LocalDate date, LocalTime start, LocalTime end,
                             int minCapacity, List<String> features) throws CrobsException {
        requireLogin();
        validateSlot(start, end);
        if (minCapacity < 0) {
            throw new CrobsException("Minimum capacity must not be negative.");
        }
        List<Room> result = new ArrayList<>();
        for (Room room : rooms.values()) {
            if (room.getCapacity() >= minCapacity
                    && room.hasAllFeatures(features)
                    && isFree(room.getId(), date, start, end)) {
                result.add(room);
            }
        }
        return result;
    }

    /**
     * Lists a room's bookings in the 7 days starting at {@code weekStart}.
     * Regular users only see the owner of their own bookings; admins see all owners.
     *
     * @param roomId    the room
     * @param weekStart the first day of the week
     * @return schedule entries sorted by date and start time
     * @throws CrobsException if not logged in or the room does not exist
     */
    public List<ScheduleEntry> schedule(String roomId, LocalDate weekStart) throws CrobsException {
        User viewer = requireLogin();
        Room room = findRoom(roomId);
        LocalDate weekEnd = weekStart.plusDays(DAYS_IN_WEEK - 1);
        List<Booking> inWeek = new ArrayList<>();
        for (Booking booking : bookings.values()) {
            boolean sameRoom = booking.getRoomId().equals(room.getId());
            boolean inRange = !booking.getDate().isBefore(weekStart) && !booking.getDate().isAfter(weekEnd);
            if (sameRoom && inRange) {
                inWeek.add(booking);
            }
        }
        Collections.sort(inWeek, Booking.CHRONOLOGICAL);
        List<ScheduleEntry> entries = new ArrayList<>();
        for (Booking booking : inWeek) {
            boolean visible = viewer.isAdmin() || booking.getOwnerId().equals(viewer.getId());
            entries.add(new ScheduleEntry(booking, visible));
        }
        return entries;
    }

    /**
     * Lists the logged-in user's bookings.
     *
     * @return the bookings sorted by date and start time
     * @throws CrobsException if not logged in
     */
    public List<Booking> listBookings() throws CrobsException {
        User user = requireLogin();
        List<Booking> mine = new ArrayList<>();
        for (Booking booking : bookings.values()) {
            if (booking.getOwnerId().equals(user.getId())) {
                mine.add(booking);
            }
        }
        Collections.sort(mine, Booking.CHRONOLOGICAL);
        return mine;
    }

    // ------------------------------------------------------------------ undo and redo

    /**
     * Reverses the most recent undoable command. Only the user who ran that command, or the
     * superadmin, may undo it. Login, logout and the read-only commands are never recorded.
     *
     * @return a short description of the command that was undone, such as {@code book B3}
     * @throws CrobsException if not logged in, there is nothing to undo, or another user ran the command
     */
    public String undo() throws CrobsException {
        User user = requireLogin();
        Change change = history.peekUndo();
        if (change == null) {
            throw new CrobsException("Nothing to undo.");
        }
        requireMayReplay(user, change, "undo");
        history.markUndone();
        restore(change.getBefore());
        return change.getDescription();
    }

    /**
     * Repeats the most recently undone command. Only the user who ran that command, or the
     * superadmin, may redo it.
     *
     * @return a short description of the command that was redone, such as {@code book B3}
     * @throws CrobsException if not logged in, there is nothing to redo, or another user ran the command
     */
    public String redo() throws CrobsException {
        User user = requireLogin();
        Change change = history.peekRedo();
        if (change == null) {
            throw new CrobsException("Nothing to redo.");
        }
        requireMayReplay(user, change, "redo");
        history.markRedone();
        restore(change.getAfter());
        return change.getDescription();
    }

    /**
     * Tells whether undo has something to reverse.
     *
     * @return true if at least one command can be undone
     */
    public boolean canUndo() {
        return history.peekUndo() != null;
    }

    /**
     * Tells whether redo has something to repeat.
     *
     * @return true if at least one command can be redone
     */
    public boolean canRedo() {
        return history.peekRedo() != null;
    }

    private Snapshot snapshot() {
        return new Snapshot(users, rooms, bookings, nextUserNumber, nextRoomNumber, nextBookingNumber);
    }

    private void commit(User actor, String description, Snapshot before) {
        history.record(new Change(actor.getId(), description, before, snapshot()));
    }

    private void restore(Snapshot state) {
        users.clear();
        users.putAll(state.getUsers());
        rooms.clear();
        rooms.putAll(state.getRooms());
        bookings.clear();
        bookings.putAll(state.getBookings());
        nextUserNumber = state.getNextUserNumber();
        nextRoomNumber = state.getNextRoomNumber();
        nextBookingNumber = state.getNextBookingNumber();
        // The logged-in user may have been replaced by an object of another kind (a role change).
        currentUser = currentUser.map(user -> users.get(user.getId()));
    }

    private static void requireMayReplay(User user, Change change, String verb) throws CrobsException {
        boolean allowed = user.getRole() == Role.SUPERADMIN || user.getId().equals(change.getActorId());
        if (!allowed) {
            throw new CrobsException("The command '" + change.getDescription() + "' was run by "
                    + change.getActorId() + ". Log in as " + change.getActorId()
                    + " or as the superadmin to " + verb + " it.");
        }
    }

    // ------------------------------------------------------------------ helpers

    private User requireLogin() throws CrobsException {
        if (!currentUser.isPresent()) {
            throw new CrobsException("You must login first.");
        }
        return currentUser.get();
    }

    private User requireAdmin() throws CrobsException {
        User user = requireLogin();
        if (!user.isAdmin()) {
            throw new CrobsException("Only admin users can do this.");
        }
        return user;
    }

    private User findUser(String userId) throws CrobsException {
        User user = users.get(userId);
        if (user == null) {
            throw new CrobsException("No user with ID '" + userId + "'.");
        }
        return user;
    }

    private Room findRoom(String roomId) throws CrobsException {
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new CrobsException("No room with ID '" + roomId + "'.");
        }
        return room;
    }

    private Booking findOwnBooking(User user, String bookingId) throws CrobsException {
        Booking booking = bookings.get(bookingId);
        if (booking == null) {
            throw new CrobsException("No booking with ID '" + bookingId + "'.");
        }
        if (!booking.getOwnerId().equals(user.getId())) {
            throw new CrobsException("Booking " + bookingId + " belongs to another user.");
        }
        return booking;
    }

    private static void requirePositiveCapacity(int capacity) throws CrobsException {
        if (capacity <= 0) {
            throw new CrobsException("Capacity must be a positive number.");
        }
    }

    private static void validateSlot(LocalTime start, LocalTime end) throws CrobsException {
        if (!start.isBefore(end)) {
            throw new CrobsException("End time must be after start time.");
        }
    }

    private static void requirePurpose(String purpose) throws CrobsException {
        if (purpose == null || purpose.trim().isEmpty()) {
            throw new CrobsException("Purpose must not be empty.");
        }
    }

    private boolean isFree(String roomId, LocalDate date, LocalTime start, LocalTime end) {
        return findConflict(roomId, date, start, end, null) == null;
    }

    private Booking findConflict(String roomId, LocalDate date, LocalTime start, LocalTime end,
                                 String ignoredBookingId) {
        for (Booking booking : bookings.values()) {
            boolean ignored = booking.getId().equals(ignoredBookingId);
            if (!ignored && booking.conflictsWith(roomId, date, start, end)) {
                return booking;
            }
        }
        return null;
    }

    private void requireNoConflict(String roomId, LocalDate date, LocalTime start, LocalTime end,
                                   String ignoredBookingId) throws CrobsException {
        Booking clash = findConflict(roomId, date, start, end, ignoredBookingId);
        if (clash != null) {
            throw new CrobsException("Room " + roomId + " is already booked on " + date + " from "
                    + clash.getStartTime() + " to " + clash.getEndTime() + ".");
        }
    }
}
