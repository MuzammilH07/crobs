package hk.edu.polyu.comp.comp2021.crobs.model;

/**
 * A person who can log in to Crobs. This is the common parent of the three kinds of user;
 * each child decides for itself what it is allowed to do, so the rest of the system can simply ask
 * "can you do this?" without checking which kind of user it is talking to (polymorphism).
 */
public abstract class User {
    private final String id;
    private final String name;

    /**
     * Sets up the details every kind of user has.
     *
     * @param id   the unique user ID
     * @param name the display name
     */
    protected User(String id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Returns the user ID.
     *
     * @return the unique ID
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the display name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the role label this kind of user carries.
     *
     * @return the role
     */
    public abstract Role getRole();

    /**
     * Tells whether this user may manage rooms and regular users.
     *
     * @return true for admins and the superadmin
     */
    public abstract boolean isAdmin();

    /**
     * Tells whether this user may change other users' roles. Only the superadmin may.
     *
     * @return true only for the superadmin
     */
    public boolean canChangeRoles() {
        return false;
    }

    /**
     * Tells whether an admin may remove this user from the system. Only regular users can be removed.
     *
     * @return true only for regular users
     */
    public boolean canBeRemoved() {
        return false;
    }
}
