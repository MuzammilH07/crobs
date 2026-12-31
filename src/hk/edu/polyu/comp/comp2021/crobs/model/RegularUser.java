package hk.edu.polyu.comp.comp2021.crobs.model;

/** An ordinary user (a student): can manage only their own bookings. */
public class RegularUser extends User {
    /**
     * Creates a user of this kind.
     *
     * @param id   the unique user ID
     * @param name the display name
     */
    RegularUser(String id, String name) {
        super(id, name);
    }

    /**
     * Returns this user's role.
     *
     * @return the role
     */
    @Override
    public Role getRole() {
        return Role.REGULAR;
    }

    /**
     * Tells whether this user is an admin.
     *
     * @return true for admin kinds, false otherwise
     */
    @Override
    public boolean isAdmin() {
        return false;
    }

    /**
     * Tells whether this user can be removed.
     *
     * @return true, regular users can be removed
     */
    @Override
    public boolean canBeRemoved() {
        return true;
    }
}
