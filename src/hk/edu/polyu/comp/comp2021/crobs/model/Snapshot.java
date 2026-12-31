package hk.edu.polyu.comp.comp2021.crobs.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A frozen copy of everything the system stores (users, rooms, bookings and the ID counters).
 * Undo and redo work by swapping the live state for a snapshot. Users and bookings never change
 * after they are created, so they are shared; rooms can be edited, so they are copied.
 */
final class Snapshot {
    private final Map<String, User> users;
    private final Map<String, Room> rooms;
    private final Map<String, Booking> bookings;
    private final int nextUserNumber;
    private final int nextRoomNumber;
    private final int nextBookingNumber;

    /**
     * Freezes the given state.
     *
     * @param users             all users
     * @param rooms             all rooms
     * @param bookings          all bookings
     * @param nextUserNumber    the number the next user ID will use
     * @param nextRoomNumber    the number the next room ID will use
     * @param nextBookingNumber the number the next booking ID will use
     */
    Snapshot(Map<String, User> users, Map<String, Room> rooms, Map<String, Booking> bookings,
             int nextUserNumber, int nextRoomNumber, int nextBookingNumber) {
        this.users = new LinkedHashMap<>(users);
        this.rooms = copyRooms(rooms);
        this.bookings = new LinkedHashMap<>(bookings);
        this.nextUserNumber = nextUserNumber;
        this.nextRoomNumber = nextRoomNumber;
        this.nextBookingNumber = nextBookingNumber;
    }

    private static Map<String, Room> copyRooms(Map<String, Room> source) {
        Map<String, Room> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Room> entry : source.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().copy());
        }
        return copy;
    }

    /**
     * Returns the saved users.
     *
     * @return a new map of the users
     */
    Map<String, User> getUsers() {
        return new LinkedHashMap<>(users);
    }

    /**
     * Returns the saved rooms.
     *
     * @return a new map holding fresh copies of the rooms, so the snapshot itself stays untouched
     */
    Map<String, Room> getRooms() {
        return copyRooms(rooms);
    }

    /**
     * Returns the saved bookings.
     *
     * @return a new map of the bookings
     */
    Map<String, Booking> getBookings() {
        return new LinkedHashMap<>(bookings);
    }

    /**
     * Returns the saved user ID counter.
     *
     * @return the number the next user ID will use
     */
    int getNextUserNumber() {
        return nextUserNumber;
    }

    /**
     * Returns the saved room ID counter.
     *
     * @return the number the next room ID will use
     */
    int getNextRoomNumber() {
        return nextRoomNumber;
    }

    /**
     * Returns the saved booking ID counter.
     *
     * @return the number the next booking ID will use
     */
    int getNextBookingNumber() {
        return nextBookingNumber;
    }
}
