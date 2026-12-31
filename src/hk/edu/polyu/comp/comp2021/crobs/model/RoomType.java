package hk.edu.polyu.comp.comp2021.crobs.model;

/** The kinds of room that Crobs supports. */
public enum RoomType {
    /** A large teaching room. */
    LECTURE_THEATRE("lectureTheatre"),
    /** A room with computers. */
    COMPUTER_LAB("computerLab"),
    /** A room for seminars. */
    SEMINAR_ROOM("seminarRoom"),
    /** A small room for meetings. */
    MEETING_ROOM("meetingRoom");

    private final String label;

    /**
     * Creates a room type constant.
     *
     * @param label the text used for the type in commands and output
     */
    RoomType(String label) {
        this.label = label;
    }

    /**
     * Returns the text used for this type in commands and output.
     *
     * @return the type label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Converts command text to a room type, ignoring case.
     *
     * @param text the text typed by the user
     * @return the matching room type
     * @throws CrobsException if no room type matches
     */
    public static RoomType fromLabel(String text) throws CrobsException {
        for (RoomType type : values()) {
            if (type.getLabel().equalsIgnoreCase(text)) {
                return type;
            }
        }
        throw new CrobsException("Unknown room type '" + text
                + "'. Valid types: lectureTheatre, computerLab, seminarRoom, meetingRoom.");
    }

    /**
     * Returns the type label.
     *
     * @return the same text as {@link #getLabel()}
     */
    @Override
    public String toString() {
        return label;
    }
}
