package hk.edu.polyu.comp.comp2021.crobs.model;

/**
 * The one special admin created when Crobs starts. It is an admin in every way
 * (so it inherits everything from {@link AdminUser}) and is additionally allowed to change roles.
 */
public class SuperAdminUser extends AdminUser {
    /**
     * Creates a user of this kind.
     *
     * @param id   the unique user ID
     * @param name the display name
     */
    SuperAdminUser(String id, String name) {
        super(id, name);
    }

    /**
     * Returns this user's role.
     *
     * @return the role
     */
    @Override
    public Role getRole() {
        return Role.SUPERADMIN;
    }

    /**
     * Tells whether this user can change roles.
     *
     * @return true, the superadmin can change roles
     */
    @Override
    public boolean canChangeRoles() {
        return true;
    }
}
