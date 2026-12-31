package hk.edu.polyu.comp.comp2021.crobs.model;

/** One undoable command: who ran it, what it was, and the system state before and after it. */
final class Change {
    private final String actorId;
    private final String description;
    private final Snapshot before;
    private final Snapshot after;

    /**
     * Records a change.
     *
     * @param actorId     the ID of the user who ran the command
     * @param description a short description such as {@code book B3}
     * @param before      the state before the command
     * @param after       the state after the command
     */
    Change(String actorId, String description, Snapshot before, Snapshot after) {
        this.actorId = actorId;
        this.description = description;
        this.before = before;
        this.after = after;
    }

    /**
     * Returns who ran the command.
     *
     * @return the user ID
     */
    String getActorId() {
        return actorId;
    }

    /**
     * Returns the description of the command.
     *
     * @return a short description
     */
    String getDescription() {
        return description;
    }

    /**
     * Returns the state before the command.
     *
     * @return the snapshot that undo restores
     */
    Snapshot getBefore() {
        return before;
    }

    /**
     * Returns the state after the command.
     *
     * @return the snapshot that redo restores
     */
    Snapshot getAfter() {
        return after;
    }
}
