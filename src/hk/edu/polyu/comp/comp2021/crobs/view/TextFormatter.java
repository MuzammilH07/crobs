package hk.edu.polyu.comp.comp2021.crobs.view;

import hk.edu.polyu.comp.comp2021.crobs.model.Booking;
import hk.edu.polyu.comp.comp2021.crobs.model.Room;
import hk.edu.polyu.comp.comp2021.crobs.model.ScheduleEntry;
import hk.edu.polyu.comp.comp2021.crobs.model.User;

import java.util.List;

/** Turns model objects into the text lines shown to the user. */
public final class TextFormatter {
    private TextFormatter() {
    }

    /**
     * Describes several users, one per line.
     *
     * @param users the users
     * @return the lines joined by newlines
     */
    public static String users(List<User> users) {
        StringBuilder text = new StringBuilder();
        for (User user : users) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(user(user));
        }
        return text.toString();
    }


    /**
     * Describes a user.
     *
     * @param user the user
     * @return for example {@code U1 (Alice, regular)}
     */
    public static String user(User user) {
        return user.getId() + " (" + user.getName() + ", " + user.getRole() + ")";
    }

    /**
     * Describes a room with its ID, type, capacity and features.
     *
     * @param room the room
     * @return one line of text
     */
    public static String room(Room room) {
        String features = room.getFeatures().isEmpty() ? "none" : String.join(",", room.getFeatures());
        return room.getId() + " | type: " + room.getType() + " | capacity: " + room.getCapacity()
                + " | features: " + features;
    }

    /**
     * Describes several rooms, one per line.
     *
     * @param rooms the rooms
     * @return the lines joined by newlines
     */
    public static String rooms(List<Room> rooms) {
        StringBuilder text = new StringBuilder();
        for (Room room : rooms) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(room(room));
        }
        return text.toString();
    }

    /**
     * Describes a booking as seen by its owner.
     *
     * @param booking the booking
     * @return one line of text
     */
    public static String booking(Booking booking) {
        return booking.getId() + " | room: " + booking.getRoomId() + " | " + slot(booking)
                + " | purpose: " + booking.getPurpose();
    }

    /**
     * Describes several bookings, one per line.
     *
     * @param bookings the bookings
     * @return the lines joined by newlines
     */
    public static String bookings(List<Booking> bookings) {
        StringBuilder text = new StringBuilder();
        for (Booking booking : bookings) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(booking(booking));
        }
        return text.toString();
    }

    /**
     * Describes one schedule line; the owner appears only if the viewer may see it.
     *
     * @param entry the schedule entry
     * @return one line of text
     */
    public static String scheduleEntry(ScheduleEntry entry) {
        Booking booking = entry.getBooking();
        String owner = entry.isOwnerVisible() ? "user: " + entry.getVisibleOwnerId() : "booked";
        return booking.getId() + " | " + slot(booking) + " | " + owner + " | purpose: " + booking.getPurpose();
    }

    private static String slot(Booking booking) {
        return booking.getDate() + " " + booking.getStartTime() + "-" + booking.getEndTime();
    }
}
