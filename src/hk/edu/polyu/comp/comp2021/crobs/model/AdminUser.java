package hk.edu.polyu.comp.comp2021.crobs.model;

/** A staff user: can additionally manage rooms and regular users. */
public class AdminUser extends User {
    /**
     * Creates a user of this kind.
     *
     * @param id   the unique user ID
     * @param name the display name
     */
    AdminUser(String id, String name) {
        super(id, name);
    }

    /**
     * Returns this user's role.
     *
     * @return the role
     */
    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    /**
     * Tells whether this user is an admin.
     *
     * @return true for admin kinds, false otherwise
     */
    @Override
    public boolean isAdmin() {
        return true;
    }
}
