package hk.edu.polyu.comp.comp2021.crobs.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** A bookable room. */
public class Room {
    private final String id;
    private RoomType type;
    private int capacity;
    private List<String> features;

    /**
     * Creates a room. Only the model creates rooms, after it has validated them.
     *
     * @param id       the unique room ID
     * @param type     the room type
     * @param capacity the number of seats
     * @param features the room's features
     */
    Room(String id, RoomType type, int capacity, List<String> features) {
        this.id = id;
        this.type = type;
        this.capacity = capacity;
        this.features = Collections.unmodifiableList(new ArrayList<>(features));
    }

    /**
     * Returns the room ID.
     *
     * @return the unique ID
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the room type.
     *
     * @return the type
     */
    public RoomType getType() {
        return type;
    }

    /**
     * Returns the capacity.
     *
     * @return the number of seats
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the room's features.
     *
     * @return an unmodifiable list, in the order they were given
     */
    public List<String> getFeatures() {
        return features;
    }

    /**
     * Makes an independent copy of this room (used when the model saves its state for undo).
     *
     * @return a new room with the same ID, type, capacity and features
     */
    Room copy() {
        return new Room(id, type, capacity, features);
    }

    /**
     * Changes the room type.
     *
     * @param type the new type
     */
    void setType(RoomType type) {
        this.type = type;
    }

    /**
     * Changes the capacity.
     *
     * @param capacity the new number of seats
     */
    void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    /**
     * Replaces the features.
     *
     * @param features the new features
     */
    void setFeatures(List<String> features) {
        this.features = Collections.unmodifiableList(new ArrayList<>(features));
    }

    /**
     * Checks whether this room has every one of the required features (case-insensitive).
     *
     * @param required the features that must all be present
     * @return true if all are present, or if nothing is required
     */
    public boolean hasAllFeatures(Collection<String> required) {
        for (String wanted : required) {
            boolean found = false;
            for (String have : features) {
                if (have.equalsIgnoreCase(wanted)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * Parses a comma-separated feature list such as {@code projector,whiteboard}.
     * Spaces are not allowed, empty items are rejected, and duplicates (ignoring case) are dropped.
     *
     * @param text the text typed by the user, may be null or empty for "no features"
     * @return the parsed features, in order
     * @throws CrobsException if the text contains spaces or empty items
     */
    public static List<String> parseFeatures(String text) throws CrobsException {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return result;
        }
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                throw new CrobsException("Features must be a comma-separated list without spaces.");
            }
        }
        for (String item : text.split(",", -1)) {
            if (item.isEmpty()) {
                throw new CrobsException("Features list contains an empty item.");
            }
            boolean duplicate = false;
            for (String existing : result) {
                if (existing.equalsIgnoreCase(item)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                result.add(item);
            }
        }
        return result;
    }
}
