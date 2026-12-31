package hk.edu.polyu.comp.comp2021.crobs.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class UndoRedoTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);

    private CrobsSystem system;

    @BeforeEach
    public void setUp() throws CrobsException {
        system = new CrobsSystem(Clock.fixed(Instant.parse("2026-11-10T00:00:00Z"), ZoneOffset.UTC));
        system.login(CrobsSystem.SUPERADMIN_ID);
    }

    private static void assertError(String part, CrobsAction action) {
        try {
            action.run();
            fail("Expected a CrobsException containing: " + part);
        } catch (CrobsException e) {
            assertTrue(e.getMessage().contains(part), "Message was: " + e.getMessage());
        }
    }

    /** Something that should throw a CrobsException. */
    private interface CrobsAction {
        void run() throws CrobsException;
    }

    @Test
    public void nothingToUndoOrRedoAtStart() {
        assertFalse(system.canUndo());
        assertFalse(system.canRedo());
        assertError("Nothing to undo", () -> system.undo());
        assertError("Nothing to redo", () -> system.redo());
    }

    @Test
    public void undoAndRedoNeedLogin() throws CrobsException {
        system.logout();
        assertError("login first", () -> system.undo());
        assertError("login first", () -> system.redo());
    }

    @Test
    public void undoAndRedoAddUser() throws CrobsException {
        system.addUser("Alice");
        assertTrue(system.canUndo());
        assertEquals("addUser U1", system.undo());
        assertEquals(1, system.listUsers().size());
        assertTrue(system.canRedo());
        assertFalse(system.canUndo());
        assertEquals("addUser U1", system.redo());
        assertEquals("U1", system.listUsers().get(1).getId());
        assertEquals("Alice", system.listUsers().get(1).getName());
        assertEquals("U2", system.addUser("Bob").getId());
    }

    @Test
    public void undoRemoveUserRestoresUserAndBookings() throws CrobsException {
        system.addUser("Alice");
        system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList());
        system.logout();
        system.login("U1");
        system.book("R1", DAY, NINE, TEN, "study");
        system.logout();
        system.login("U0");
        assertEquals(1, system.removeUser("U1"));
        assertEquals(1, system.listUsers().size());
        assertEquals("removeUser U1", system.undo());
        assertEquals(2, system.listUsers().size());
        system.logout();
        system.login("U1");
        assertEquals(1, system.listBookings().size());
        system.logout();
        system.login("U0");
        assertEquals("removeUser U1", system.redo());
        assertEquals(1, system.listUsers().size());
    }

    @Test
    public void undoAndRedoChangeRole() throws CrobsException {
        system.addUser("Alice");
        system.changeRole("U1", Role.ADMIN);
        assertEquals("changeRole U1 admin", system.undo());
        assertEquals(Role.REGULAR, system.listUsers().get(1).getRole());
        system.redo();
        assertEquals(Role.ADMIN, system.listUsers().get(1).getRole());
        assertSameCurrentUser();
    }

    private void assertSameCurrentUser() {
        assertEquals("U0", system.getCurrentUser().getId());
        assertEquals(Role.SUPERADMIN, system.getCurrentUser().getRole());
    }

    @Test
    public void undoAndRedoRoomChanges() throws CrobsException {
        system.addRoom(RoomType.MEETING_ROOM, 5, Arrays.asList("tv"));
        system.modifyRoomType("R1", RoomType.COMPUTER_LAB);
        system.modifyRoomCapacity("R1", 40);
        system.modifyRoomFeatures("R1", Arrays.asList("pc", "projector"));
        assertEquals("modifyRoom R1 features", system.undo());
        assertEquals(Arrays.asList("tv"), system.listRoom("R1").getFeatures());
        assertEquals("modifyRoom R1 capacity", system.undo());
        assertEquals(5, system.listRoom("R1").getCapacity());
        assertEquals("modifyRoom R1 type", system.undo());
        assertEquals(RoomType.MEETING_ROOM, system.listRoom("R1").getType());
        system.redo();
        system.redo();
        system.redo();
        Room room = system.listRoom("R1");
        assertEquals(RoomType.COMPUTER_LAB, room.getType());
        assertEquals(40, room.getCapacity());
        assertEquals(Arrays.asList("pc", "projector"), room.getFeatures());
        assertEquals("modifyRoom R1 features", system.undo(), "after redo the newest command is on top again");
    }

    @Test
    public void undoDeleteRoomBringsBackFutureBookings() throws CrobsException {
        system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList());
        system.book("R1", DAY, NINE, TEN, "x");
        assertEquals(1, system.deleteRoom("R1"));
        assertTrue(system.listAllRooms().isEmpty());
        assertEquals("deleteRoom R1", system.undo());
        assertEquals(1, system.listAllRooms().size());
        assertEquals(1, system.listBookings().size());
        system.redo();
        assertTrue(system.listBookings().isEmpty());
    }

    @Test
    public void undoAndRedoBookingCommands() throws CrobsException {
        system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList());
        system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList());
        system.book("R1", DAY, NINE, TEN, "first");
        system.modifyBooking("B1", "R2", DAY, TEN, TEN.plusHours(1), "moved");
        system.deleteBooking("B1");
        assertTrue(system.listBookings().isEmpty());
        assertEquals("deleteBooking B1", system.undo());
        assertEquals("moved", system.listBookings().get(0).getPurpose());
        assertEquals("modifyBooking B1", system.undo());
        assertEquals("first", system.listBookings().get(0).getPurpose());
        assertEquals("R1", system.listBookings().get(0).getRoomId());
        assertEquals("book B1", system.undo());
        assertTrue(system.listBookings().isEmpty());
        system.redo();
        system.redo();
        system.redo();
        assertTrue(system.listBookings().isEmpty());
        assertFalse(system.canRedo());
    }

    @Test
    public void newCommandClearsRedoHistory() throws CrobsException {
        system.addUser("Alice");
        system.undo();
        assertTrue(system.canRedo());
        system.addUser("Bob");
        assertFalse(system.canRedo());
        assertError("Nothing to redo", () -> system.redo());
    }

    @Test
    public void failedCommandsAreNotRecorded() throws CrobsException {
        assertError("Only regular", () -> system.removeUser("U0"));
        assertFalse(system.canUndo());
    }

    @Test
    public void actorRulesAreEnforced() throws CrobsException {
        system.addUser("Alice");
        system.addUser("Bob");
        system.changeRole("U1", Role.ADMIN);
        system.logout();
        system.login("U1");
        system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList());
        system.logout();
        system.login("U2");
        assertError("was run by U1", () -> system.undo());
        system.logout();
        system.login("U1");
        assertEquals("addRoom R1", system.undo());
        system.logout();
        system.login("U2");
        assertError("was run by U1", () -> system.redo());
        system.logout();
        system.login("U0");
        assertEquals("addRoom R1", system.redo());
        assertEquals("addRoom R1", system.undo());
    }

    @Test
    public void listUsersIsAdminOnly() throws CrobsException {
        system.addUser("Alice");
        List<User> users = system.listUsers();
        assertEquals(2, users.size());
        system.logout();
        system.login("U1");
        assertError("Only admin", () -> system.listUsers());
        system.logout();
        assertError("login first", () -> system.listUsers());
    }
}
