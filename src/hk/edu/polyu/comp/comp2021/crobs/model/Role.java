package hk.edu.polyu.comp.comp2021.crobs.model;

/** The access level of a user. Each role knows how to create the matching kind of user. */
public enum Role {
    /** An ordinary user who manages only their own bookings. */
    REGULAR("regular") {
        /**
         * Creates a regular user.
         *
         * @param id   the unique user ID
         * @param name the display name
         * @return a new {@link RegularUser}
         */
        @Override
        User newUser(String id, String name) {
            return new RegularUser(id, name);
        }
    },
    /** A staff user who also manages rooms and regular users. */
    ADMIN("admin") {
        /**
         * Creates an admin user.
         *
         * @param id   the unique user ID
         * @param name the display name
         * @return a new {@link AdminUser}
         */
        @Override
        User newUser(String id, String name) {
            return new AdminUser(id, name);
        }
    },
    /** The unique admin who may also change roles. */
    SUPERADMIN("superadmin") {
        /**
         * Creates the superadmin user.
         *
         * @param id   the unique user ID
         * @param name the display name
         * @return a new {@link SuperAdminUser}
         */
        @Override
        User newUser(String id, String name) {
            return new SuperAdminUser(id, name);
        }
    };

    private final String label;

    /**
     * Creates a role constant.
     *
     * @param label the text used for the role in commands and output
     */
    Role(String label) {
        this.label = label;
    }

    /**
     * Creates a user of the kind that belongs to this role.
     *
     * @param id   the unique user ID
     * @param name the display name
     * @return a RegularUser, AdminUser or SuperAdminUser
     */
    abstract User newUser(String id, String name);

    /**
     * Returns the text used for this role in commands and output.
     *
     * @return the role label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Converts command text to a role, ignoring case.
     *
     * @param text the text typed by the user
     * @return the matching role
     * @throws CrobsException if no role matches
     */
    public static Role fromLabel(String text) throws CrobsException {
        for (Role role : values()) {
            if (role.getLabel().equalsIgnoreCase(text)) {
                return role;
            }
        }
        throw new CrobsException("Unknown role '" + text + "'. Valid roles: regular, admin.");
    }

    /**
     * Returns the role label.
     *
     * @return the same text as {@link #getLabel()}
     */
    @Override
    public String toString() {
        return label;
    }
}
