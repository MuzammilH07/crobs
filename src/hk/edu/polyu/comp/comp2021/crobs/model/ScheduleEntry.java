package hk.edu.polyu.comp.comp2021.crobs.model;

/**
 * One line of a room's weekly schedule. The owner's ID is only revealed to
 * admins and to the owner themselves.
 */
public class ScheduleEntry {
    private final Booking booking;
    private final boolean ownerVisible;

    /**
     * Creates a schedule line.
     *
     * @param booking      the booking shown on this line
     * @param ownerVisible whether the viewer may see who made the booking
     */
    ScheduleEntry(Booking booking, boolean ownerVisible) {
        this.booking = booking;
        this.ownerVisible = ownerVisible;
    }

    /**
     * Returns the booking on this line.
     *
     * @return the booking
     */
    public Booking getBooking() {
        return booking;
    }

    /**
     * Tells whether the viewer may see the owner.
     *
     * @return true if the owner's ID may be shown
     */
    public boolean isOwnerVisible() {
        return ownerVisible;
    }

    /**
     * Returns the booking owner's ID if the viewer is allowed to see it.
     *
     * @return the owner ID, or null when hidden
     */
    public String getVisibleOwnerId() {
        return ownerVisible ? booking.getOwnerId() : null;
    }
}
