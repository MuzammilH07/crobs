package hk.edu.polyu.comp.comp2021.crobs.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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

public class CrobsSystemTest {
    /** Something that should throw a CrobsException. */
    private interface Action {
        void run() throws Exception;
    }

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 10);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);

    private CrobsSystem system;

    @BeforeEach
    public void setUp() {
        system = new CrobsSystem(Clock.fixed(Instant.parse("2026-11-10T00:00:00Z"), ZoneOffset.UTC));
    }

    private static LocalTime t(String text) {
        return LocalTime.parse(text);
    }

    private static void assertError(String expectedPart, Action action) {
        try {
            action.run();
            fail("Expected a CrobsException containing: " + expectedPart);
        } catch (CrobsException e) {
            assertTrue(e.getMessage().contains(expectedPart), "Message was: " + e.getMessage());
        } catch (Exception e) {
            fail("Unexpected exception type: " + e);
        }
    }

    private void loginAdmin() throws CrobsException {
        system.login(CrobsSystem.SUPERADMIN_ID);
    }

    /** Logs in as superadmin, creates a regular user, and returns its ID after logging out. */
    private String createRegularUser(String name) throws CrobsException {
        loginAdmin();
        String id = system.addUser(name).getId();
        system.logout();
        return id;
    }

    private Room createRoom(RoomType type, int capacity, String... features) throws CrobsException {
        return system.addRoom(type, capacity, Arrays.asList(features));
    }

    // ------------------------------------------------------------------ default constructor and login

    @Test
    public void defaultConstructorCreatesSuperadmin() throws CrobsException {
        CrobsSystem real = new CrobsSystem();
        assertNull(real.getCurrentUser());
        User user = real.login(CrobsSystem.SUPERADMIN_ID);
        assertEquals(Role.SUPERADMIN, user.getRole());
        assertTrue(user.isAdmin());
        assertEquals("superadmin", user.getName());
    }

    @Test
    public void nobodyIsLoggedInAtStart() {
        assertNull(system.getCurrentUser());
    }

    @Test
    public void loginAndLogoutWork() throws CrobsException {
        User user = system.login("U0");
        assertSame(user, system.getCurrentUser());
        assertSame(user, system.logout());
        assertNull(system.getCurrentUser());
    }

    @Test
    public void loginFailsForUnknownUser() {
        assertError("No user with ID 'U99'", () -> system.login("U99"));
        assertNull(system.getCurrentUser());
    }

    @Test
    public void loginFailsWhenAlreadyLoggedIn() throws CrobsException {
        system.login("U0");
        assertError("Already logged in as U0", () -> system.login("U0"));
    }

    @Test
    public void logoutFailsWhenNobodyLoggedIn() {
        assertError("login first", () -> system.logout());
    }

    @Test
    public void everyOperationNeedsLogin() {
        String need = "login first";
        assertError(need, () -> system.addUser("x"));
        assertError(need, () -> system.removeUser("U1"));
        assertError(need, () -> system.changeRole("U1", Role.ADMIN));
        assertError(need, () -> system.addRoom(RoomType.MEETING_ROOM, 5, Collections.<String>emptyList()));
        assertError(need, () -> system.modifyRoomType("R1", RoomType.MEETING_ROOM));
        assertError(need, () -> system.modifyRoomCapacity("R1", 5));
        assertError(need, () -> system.modifyRoomFeatures("R1", Collections.<String>emptyList()));
        assertError(need, () -> system.deleteRoom("R1"));
        assertError(need, () -> system.listRoom("R1"));
        assertError(need, () -> system.listAllRooms());
        assertError(need, () -> system.book("R1", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertError(need, () -> system.modifyBooking("B1", "R1", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertError(need, () -> system.deleteBooking("B1"));
        assertError(need, () -> system.search(TOMORROW, t("09:00"), t("10:00"), 1,
                Collections.<String>emptyList()));
        assertError(need, () -> system.schedule("R1", TOMORROW));
        assertError(need, () -> system.listBookings());
    }

    // ------------------------------------------------------------------ users

    @Test
    public void addUserGeneratesUniqueIds() throws CrobsException {
        loginAdmin();
        User first = system.addUser("Alice");
        User second = system.addUser("  Bob  ");
        assertEquals("U1", first.getId());
        assertEquals("U2", second.getId());
        assertEquals("Bob", second.getName());
        assertEquals(Role.REGULAR, first.getRole());
        assertFalse(first.isAdmin());
    }

    @Test
    public void addUserRejectsBlankName() throws CrobsException {
        loginAdmin();
        assertError("must not be empty", () -> system.addUser("   "));
        assertError("must not be empty", () -> system.addUser(null));
    }

    @Test
    public void regularUserCannotAddUser() throws CrobsException {
        String id = createRegularUser("Alice");
        system.login(id);
        assertError("Only admin", () -> system.addUser("Bob"));
    }

    @Test
    public void removeUserCancelsTheirBookings() throws CrobsException {
        String alice = createRegularUser("Alice");
        loginAdmin();
        createRoom(RoomType.MEETING_ROOM, 10);
        system.logout();
        system.login(alice);
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "study");
        system.book("R1", TOMORROW, t("11:00"), t("12:00"), "study more");
        system.logout();
        loginAdmin();
        assertEquals(2, system.removeUser(alice));
        assertError("No user", () -> system.removeUser(alice));
        assertTrue(system.search(TOMORROW, t("09:00"), t("12:00"), 1, Collections.<String>emptyList())
                .size() == 1);
        assertError("No user", () -> {
            system.logout();
            system.login(alice);
        });
    }

    @Test
    public void removeUserOnlyWorksOnRegularUsers() throws CrobsException {
        loginAdmin();
        assertError("Only regular users", () -> system.removeUser("U0"));
        String bob = system.addUser("Bob").getId();
        system.changeRole(bob, Role.ADMIN);
        assertError("Only regular users", () -> system.removeUser(bob));
    }

    @Test
    public void regularUserCannotRemoveUser() throws CrobsException {
        String alice = createRegularUser("Alice");
        createRegularUser("Bob");
        system.login(alice);
        assertError("Only admin", () -> system.removeUser("U2"));
    }

    @Test
    public void changeRoleLetsSuperadminPromoteAndDemote() throws CrobsException {
        String alice = createRegularUser("Alice");
        loginAdmin();
        assertEquals(Role.ADMIN, system.changeRole(alice, Role.ADMIN).getRole());
        assertEquals(Role.REGULAR, system.changeRole(alice, Role.REGULAR).getRole());
    }

    @Test
    public void changeRoleRejectsInvalidRequests() throws CrobsException {
        String alice = createRegularUser("Alice");
        loginAdmin();
        assertError("No user", () -> system.changeRole("U99", Role.ADMIN));
        assertError("cannot be changed", () -> system.changeRole("U0", Role.ADMIN));
        assertError("only be one superadmin", () -> system.changeRole(alice, Role.SUPERADMIN));
        assertError("already regular", () -> system.changeRole(alice, Role.REGULAR));
    }

    @Test
    public void onlySuperadminCanChangeRoles() throws CrobsException {
        String alice = createRegularUser("Alice");
        String bob = createRegularUser("Bob");
        loginAdmin();
        system.changeRole(alice, Role.ADMIN);
        system.logout();
        system.login(alice);
        assertError("Only the superadmin", () -> system.changeRole(bob, Role.ADMIN));
        system.logout();
        system.login(bob);
        assertError("Only the superadmin", () -> system.changeRole(alice, Role.REGULAR));
    }

    // ------------------------------------------------------------------ rooms

    @Test
    public void addRoomGeneratesIdsAndStoresDetails() throws CrobsException {
        loginAdmin();
        Room first = createRoom(RoomType.LECTURE_THEATRE, 120, "projector", "whiteboard");
        Room second = createRoom(RoomType.COMPUTER_LAB, 40);
        assertEquals("R1", first.getId());
        assertEquals("R2", second.getId());
        assertEquals(RoomType.LECTURE_THEATRE, first.getType());
        assertEquals(120, first.getCapacity());
        assertEquals(Arrays.asList("projector", "whiteboard"), first.getFeatures());
        assertTrue(second.getFeatures().isEmpty());
    }

    @Test
    public void addRoomRejectsBadCapacityAndRegularUsers() throws CrobsException {
        loginAdmin();
        assertError("positive", () -> createRoom(RoomType.MEETING_ROOM, 0));
        assertError("positive", () -> createRoom(RoomType.MEETING_ROOM, -3));
        String alice = system.addUser("Alice").getId();
        system.logout();
        system.login(alice);
        assertError("Only admin", () -> createRoom(RoomType.MEETING_ROOM, 5));
    }

    @Test
    public void modifyRoomChangesEachField() throws CrobsException {
        loginAdmin();
        createRoom(RoomType.MEETING_ROOM, 10, "tv");
        assertEquals(RoomType.SEMINAR_ROOM, system.modifyRoomType("R1", RoomType.SEMINAR_ROOM).getType());
        assertEquals(25, system.modifyRoomCapacity("R1", 25).getCapacity());
        Room room = system.modifyRoomFeatures("R1", Arrays.asList("projector", "mic"));
        assertEquals(Arrays.asList("projector", "mic"), room.getFeatures());
        assertSame(room, system.listRoom("R1"));
    }

    @Test
    public void modifyRoomRejectsInvalidRequests() throws CrobsException {
        loginAdmin();
        createRoom(RoomType.MEETING_ROOM, 10);
        assertError("No room", () -> system.modifyRoomType("R9", RoomType.SEMINAR_ROOM));
        assertError("No room", () -> system.modifyRoomCapacity("R9", 5));
        assertError("No room", () -> system.modifyRoomFeatures("R9", Collections.<String>emptyList()));
        assertError("positive", () -> system.modifyRoomCapacity("R1", 0));
        String alice = system.addUser("Alice").getId();
        system.logout();
        system.login(alice);
        assertError("Only admin", () -> system.modifyRoomType("R1", RoomType.SEMINAR_ROOM));
    }

    @Test
    public void deleteRoomCancelsOnlyFutureBookings() throws CrobsException {
        String alice = createRegularUser("Alice");
        loginAdmin();
        createRoom(RoomType.MEETING_ROOM, 10);
        createRoom(RoomType.MEETING_ROOM, 10);
        system.logout();
        system.login(alice);
        system.book("R1", YESTERDAY, t("09:00"), t("10:00"), "past");
        system.book("R1", TODAY, t("09:00"), t("10:00"), "today");
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "future");
        system.book("R2", TOMORROW, t("09:00"), t("10:00"), "other room");
        system.logout();
        loginAdmin();
        assertEquals(2, system.deleteRoom("R1"));
        system.logout();
        system.login(alice);
        List<Booking> left = system.listBookings();
        assertEquals(2, left.size());
        assertEquals("past", left.get(0).getPurpose());
        assertEquals("other room", left.get(1).getPurpose());
    }

    @Test
    public void deleteRoomRejectsUnknownRoomAndRegularUsers() throws CrobsException {
        loginAdmin();
        assertError("No room", () -> system.deleteRoom("R1"));
        createRoom(RoomType.MEETING_ROOM, 10);
        String alice = system.addUser("Alice").getId();
        system.logout();
        system.login(alice);
        assertError("Only admin", () -> system.deleteRoom("R1"));
    }

    @Test
    public void listRoomAndListAllRooms() throws CrobsException {
        loginAdmin();
        assertTrue(system.listAllRooms().isEmpty());
        createRoom(RoomType.MEETING_ROOM, 10);
        createRoom(RoomType.COMPUTER_LAB, 30);
        List<Room> all = system.listAllRooms();
        assertEquals("R1", all.get(0).getId());
        assertEquals("R2", all.get(1).getId());
        assertEquals(30, system.listRoom("R2").getCapacity());
        assertError("No room", () -> system.listRoom("R7"));
    }

    // ------------------------------------------------------------------ bookings

    private String setUpRoomAndUser() throws CrobsException {
        String alice = createRegularUser("Alice");
        loginAdmin();
        createRoom(RoomType.MEETING_ROOM, 10, "projector");
        createRoom(RoomType.COMPUTER_LAB, 40, "computers", "projector");
        system.logout();
        system.login(alice);
        return alice;
    }

    @Test
    public void bookCreatesBookingForCurrentUser() throws CrobsException {
        String alice = setUpRoomAndUser();
        Booking booking = system.book("R1", TOMORROW, t("09:00"), t("10:30"), "  study group ");
        assertEquals("B1", booking.getId());
        assertEquals(alice, booking.getOwnerId());
        assertEquals("R1", booking.getRoomId());
        assertEquals(TOMORROW, booking.getDate());
        assertEquals(t("09:00"), booking.getStartTime());
        assertEquals(t("10:30"), booking.getEndTime());
        assertEquals("study group", booking.getPurpose());
        assertEquals("B2", system.book("R1", TOMORROW, t("11:00"), t("12:00"), "next").getId());
    }

    @Test
    public void bookRejectsOverlappingTimes() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("11:00"), "first");
        assertError("already booked", () -> system.book("R1", TOMORROW, t("10:00"), t("12:00"), "x"));
        assertError("already booked", () -> system.book("R1", TOMORROW, t("08:00"), t("09:30"), "x"));
        assertError("already booked", () -> system.book("R1", TOMORROW, t("09:30"), t("10:00"), "x"));
        assertError("already booked", () -> system.book("R1", TOMORROW, t("08:00"), t("12:00"), "x"));
    }

    @Test
    public void bookAllowsBackToBackOtherRoomsAndOtherDays() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("11:00"), "first");
        system.book("R1", TOMORROW, t("11:00"), t("12:00"), "right after");
        system.book("R1", TOMORROW, t("08:00"), t("09:00"), "right before");
        system.book("R2", TOMORROW, t("09:00"), t("11:00"), "other room");
        system.book("R1", TOMORROW.plusDays(1), t("09:00"), t("11:00"), "other day");
        assertEquals(5, system.listBookings().size());
    }

    @Test
    public void bookRejectsInvalidInput() throws CrobsException {
        setUpRoomAndUser();
        assertError("No room", () -> system.book("R9", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertError("after start", () -> system.book("R1", TOMORROW, t("10:00"), t("09:00"), "x"));
        assertError("after start", () -> system.book("R1", TOMORROW, t("10:00"), t("10:00"), "x"));
        assertError("Purpose", () -> system.book("R1", TOMORROW, t("09:00"), t("10:00"), "  "));
        assertError("Purpose", () -> system.book("R1", TOMORROW, t("09:00"), t("10:00"), null));
    }

    @Test
    public void modifyBookingUpdatesAllFieldsButKeepsIdAndOwner() throws CrobsException {
        String alice = setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "old");
        Booking updated = system.modifyBooking("B1", "R2", TOMORROW.plusDays(2), t("14:00"), t("16:00"), "new");
        assertEquals("B1", updated.getId());
        assertEquals(alice, updated.getOwnerId());
        assertEquals("R2", updated.getRoomId());
        assertEquals(TOMORROW.plusDays(2), updated.getDate());
        assertEquals(t("14:00"), updated.getStartTime());
        assertEquals(t("16:00"), updated.getEndTime());
        assertEquals("new", updated.getPurpose());
        assertEquals(1, system.listBookings().size());
    }

    @Test
    public void modifyBookingMayOverlapItself() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("11:00"), "old");
        Booking updated = system.modifyBooking("B1", "R1", TOMORROW, t("10:00"), t("12:00"), "shifted");
        assertEquals(t("10:00"), updated.getStartTime());
    }

    @Test
    public void modifyBookingRejectsConflictWithAnotherBooking() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "one");
        system.book("R1", TOMORROW, t("11:00"), t("12:00"), "two");
        assertError("already booked",
                () -> system.modifyBooking("B2", "R1", TOMORROW, t("09:30"), t("11:30"), "two"));
        assertEquals(t("11:00"), system.listBookings().get(1).getStartTime());
    }

    @Test
    public void modifyBookingRejectsInvalidRequests() throws CrobsException {
        String alice = setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "mine");
        assertError("No booking", () -> system.modifyBooking("B9", "R1", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertError("No room", () -> system.modifyBooking("B1", "R9", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertError("after start",
                () -> system.modifyBooking("B1", "R1", TOMORROW, t("10:00"), t("09:00"), "x"));
        assertError("Purpose", () -> system.modifyBooking("B1", "R1", TOMORROW, t("09:00"), t("10:00"), ""));
        system.logout();
        String bob = createRegularUser("Bob");
        system.login(bob);
        assertError("belongs to another user",
                () -> system.modifyBooking("B1", "R1", TOMORROW, t("09:00"), t("10:00"), "x"));
        assertFalse(alice.equals(bob));
    }

    @Test
    public void deleteBookingRemovesOnlyOwnBookings() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "mine");
        system.book("R1", TOMORROW, t("11:00"), t("12:00"), "mine too");
        assertEquals("B1", system.deleteBooking("B1").getId());
        assertError("No booking", () -> system.deleteBooking("B1"));
        assertEquals(1, system.listBookings().size());
        system.logout();
        String bob = createRegularUser("Bob");
        system.login(bob);
        assertError("belongs to another user", () -> system.deleteBooking("B2"));
    }

    @Test
    public void adminCannotDeleteOrModifySomeoneElsesBooking() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "mine");
        system.logout();
        loginAdmin();
        assertError("belongs to another user", () -> system.deleteBooking("B1"));
    }

    // ------------------------------------------------------------------ search

    @Test
    public void searchFiltersByCapacityFeaturesAndAvailability() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "busy");
        List<String> none = Collections.<String>emptyList();

        List<Room> all = system.search(TOMORROW, t("09:30"), t("10:30"), 1, none);
        assertEquals(1, all.size());
        assertEquals("R2", all.get(0).getId());

        assertEquals(2, system.search(TOMORROW, t("10:00"), t("11:00"), 1, none).size());
        assertEquals(2, system.search(TOMORROW.plusDays(1), t("09:00"), t("10:00"), 0, none).size());
        assertEquals(1, system.search(TOMORROW, t("10:00"), t("11:00"), 11, none).size());
        assertEquals(1, system.search(TOMORROW, t("10:00"), t("11:00"), 40, none).size());
        assertTrue(system.search(TOMORROW, t("10:00"), t("11:00"), 41, none).isEmpty());

        List<Room> withComputers = system.search(TOMORROW, t("10:00"), t("11:00"), 1,
                Arrays.asList("COMPUTERS", "projector"));
        assertEquals(1, withComputers.size());
        assertEquals("R2", withComputers.get(0).getId());
        assertTrue(system.search(TOMORROW, t("10:00"), t("11:00"), 1, Arrays.asList("telescope")).isEmpty());
    }

    @Test
    public void searchRejectsInvalidArguments() throws CrobsException {
        setUpRoomAndUser();
        List<String> none = Collections.<String>emptyList();
        assertError("after start", () -> system.search(TOMORROW, t("11:00"), t("10:00"), 1, none));
        assertError("negative", () -> system.search(TOMORROW, t("10:00"), t("11:00"), -1, none));
    }

    // ------------------------------------------------------------------ schedule

    @Test
    public void scheduleListsWeekSortedAndHidesOtherUsersFromRegularUsers() throws CrobsException {
        String alice = setUpRoomAndUser();
        LocalDate monday = LocalDate.of(2026, 11, 16);
        system.book("R1", monday.plusDays(2), t("14:00"), t("15:00"), "late");
        system.book("R1", monday, t("13:00"), t("14:00"), "first day");
        system.book("R1", monday.plusDays(6), t("08:00"), t("09:00"), "last day");
        system.book("R1", monday.plusDays(7), t("08:00"), t("09:00"), "next week");
        system.book("R1", monday.minusDays(1), t("08:00"), t("09:00"), "previous week");
        system.book("R2", monday, t("08:00"), t("09:00"), "other room");
        system.logout();
        String bob = createRegularUser("Bob");
        system.login(bob);
        system.book("R1", monday, t("09:00"), t("10:00"), "bob's");

        List<ScheduleEntry> entries = system.schedule("R1", monday);
        assertEquals(4, entries.size());
        assertEquals("bob's", entries.get(0).getBooking().getPurpose());
        assertTrue(entries.get(0).isOwnerVisible());
        assertEquals(bob, entries.get(0).getVisibleOwnerId());
        assertEquals("first day", entries.get(1).getBooking().getPurpose());
        assertFalse(entries.get(1).isOwnerVisible());
        assertNull(entries.get(1).getVisibleOwnerId());
        assertEquals("late", entries.get(2).getBooking().getPurpose());
        assertEquals("last day", entries.get(3).getBooking().getPurpose());

        system.logout();
        system.login(alice);
        assertEquals(alice, system.schedule("R1", monday).get(1).getVisibleOwnerId());
        assertNull(system.schedule("R1", monday).get(0).getVisibleOwnerId());

        system.logout();
        loginAdmin();
        for (ScheduleEntry entry : system.schedule("R1", monday)) {
            assertTrue(entry.isOwnerVisible());
        }
        assertEquals(alice, system.schedule("R1", monday).get(1).getVisibleOwnerId());
    }

    @Test
    public void scheduleRejectsUnknownRoomAndHandlesEmptyWeek() throws CrobsException {
        setUpRoomAndUser();
        assertError("No room", () -> system.schedule("R9", TOMORROW));
        assertTrue(system.schedule("R1", TOMORROW).isEmpty());
    }

    // ------------------------------------------------------------------ listBookings

    @Test
    public void listBookingsIsSortedAndPersonal() throws CrobsException {
        setUpRoomAndUser();
        system.book("R1", TOMORROW.plusDays(1), t("09:00"), t("10:00"), "c");
        system.book("R1", TOMORROW, t("13:00"), t("14:00"), "b");
        system.book("R1", TOMORROW, t("09:00"), t("10:00"), "a");
        system.logout();
        String bob = createRegularUser("Bob");
        system.login(bob);
        system.book("R2", TOMORROW, t("09:00"), t("10:00"), "bobs");
        assertEquals(1, system.listBookings().size());
        system.logout();
        system.login("U1");
        List<Booking> mine = system.listBookings();
        assertEquals("a", mine.get(0).getPurpose());
        assertEquals("b", mine.get(1).getPurpose());
        assertEquals("c", mine.get(2).getPurpose());
    }
}
