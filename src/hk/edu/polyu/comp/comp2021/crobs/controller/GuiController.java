package hk.edu.polyu.comp.comp2021.crobs.controller;

import hk.edu.polyu.comp.comp2021.crobs.model.Booking;
import hk.edu.polyu.comp.comp2021.crobs.model.CrobsException;
import hk.edu.polyu.comp.comp2021.crobs.model.CrobsSystem;
import hk.edu.polyu.comp.comp2021.crobs.model.Room;
import hk.edu.polyu.comp.comp2021.crobs.model.User;

import java.util.Collections;
import java.util.List;

/**
 * The controller behind the graphical interface. Every action the user takes in the window is turned
 * into the same command text as in the console and sent through the {@link CrobsSession}, so the window
 * validates, executes and logs exactly like the command line. The read-only getters feed the tables
 * that depict the current state; they never change anything and are not logged.
 */
public class GuiController {
    private final CrobsSession session;
    private final CrobsSystem system;

    /**
     * Creates the controller.
     *
     * @param session the session that runs and logs commands
     * @param system  the model, read to draw the tables
     */
    public GuiController(CrobsSession session, CrobsSystem system) {
        this.session = session;
        this.system = system;
    }

    /**
     * Runs one command exactly as if it had been typed in the console.
     *
     * @param command the command text
     * @return the result to show
     */
    public CommandResult submit(String command) {
        return session.submit(command);
    }

    /**
     * Returns the logged-in user.
     *
     * @return the user, or null when nobody is logged in
     */
    public User getCurrentUser() {
        return system.getCurrentUser();
    }

    /**
     * Returns all rooms for display.
     *
     * @return the rooms in ID order, or an empty list when nobody is logged in
     */
    public List<Room> getRooms() {
        try {
            return system.listAllRooms();
        } catch (CrobsException e) {
            return Collections.emptyList();
        }
    }

    /**
     * Returns the logged-in user's bookings for display.
     *
     * @return the bookings in date order, or an empty list when nobody is logged in
     */
    public List<Booking> getMyBookings() {
        try {
            return system.listBookings();
        } catch (CrobsException e) {
            return Collections.emptyList();
        }
    }

    /**
     * Returns all users for display.
     *
     * @return the users, or an empty list unless an admin is logged in
     */
    public List<User> getUsers() {
        try {
            return system.listUsers();
        } catch (CrobsException e) {
            return Collections.emptyList();
        }
    }

    /**
     * Tells whether the undo button should be enabled.
     *
     * @return true if there is a command to undo
     */
    public boolean canUndo() {
        return system.canUndo();
    }

    /**
     * Tells whether the redo button should be enabled.
     *
     * @return true if there is a command to redo
     */
    public boolean canRedo() {
        return system.canRedo();
    }
}
