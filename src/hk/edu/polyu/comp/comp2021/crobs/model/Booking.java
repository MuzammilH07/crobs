package hk.edu.polyu.comp.comp2021.crobs.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;

/** A reservation of one room by one user for one time interval on one date. */
public class Booking {
    /** Orders bookings by date, then start time, then ID (B2 before B10). */
    public static final Comparator<Booking> CHRONOLOGICAL = Comparator
            .comparing(Booking::getDate)
            .thenComparing(Booking::getStartTime)
            .thenComparingInt(booking -> booking.getId().length())
            .thenComparing(Booking::getId);

    private final String id;
    private final String ownerId;
    private final String roomId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String purpose;

    /**
     * Creates a booking. Only the model creates bookings, after it has validated them.
     *
     * @param id        the unique booking ID
     * @param ownerId   the ID of the user who owns the booking
     * @param roomId    the ID of the booked room
     * @param date      the date of the booking
     * @param startTime the start time (inclusive)
     * @param endTime   the end time (exclusive)
     * @param purpose   why the room is needed
     */
    Booking(String id, String ownerId, String roomId, LocalDate date,
            LocalTime startTime, LocalTime endTime, String purpose) {
        this.id = id;
        this.ownerId = ownerId;
        this.roomId = roomId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = purpose;
    }

    /**
     * Returns the booking ID.
     *
     * @return the unique ID
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the ID of the user who made the booking.
     *
     * @return the owner's user ID
     */
    public String getOwnerId() {
        return ownerId;
    }

    /**
     * Returns the ID of the booked room.
     *
     * @return the room ID
     */
    public String getRoomId() {
        return roomId;
    }

    /**
     * Returns the date of the booking.
     *
     * @return the date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Returns the start time.
     *
     * @return the start time (inclusive)
     */
    public LocalTime getStartTime() {
        return startTime;
    }

    /**
     * Returns the end time.
     *
     * @return the end time (exclusive)
     */
    public LocalTime getEndTime() {
        return endTime;
    }

    /**
     * Returns the purpose of the booking.
     *
     * @return the purpose text
     */
    public String getPurpose() {
        return purpose;
    }

    /**
     * Two bookings conflict when they are for the same room on the same date and their
     * time intervals overlap. Back-to-back bookings (one ends when the other starts) do not conflict.
     *
     * @param otherRoomId the other booking's room
     * @param otherDate   the other booking's date
     * @param otherStart  the other booking's start time
     * @param otherEnd    the other booking's end time
     * @return true if they conflict
     */
    public boolean conflictsWith(String otherRoomId, LocalDate otherDate,
                                 LocalTime otherStart, LocalTime otherEnd) {
        return roomId.equals(otherRoomId)
                && date.equals(otherDate)
                && startTime.isBefore(otherEnd)
                && otherStart.isBefore(endTime);
    }
}
