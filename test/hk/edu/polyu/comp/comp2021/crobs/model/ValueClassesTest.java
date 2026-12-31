package hk.edu.polyu.comp.comp2021.crobs.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

public class ValueClassesTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    private static Booking booking(String id, String room, LocalDate date, String start, String end) {
        return new Booking(id, "U1", room, date, LocalTime.parse(start), LocalTime.parse(end), "p");
    }

    // ------------------------------------------------------------------ Role and RoomType

    @Test
    public void roleLabelsParseIgnoringCase() throws CrobsException {
        assertEquals(Role.ADMIN, Role.fromLabel("ADMIN"));
        assertEquals(Role.REGULAR, Role.fromLabel("regular"));
        assertEquals(Role.SUPERADMIN, Role.fromLabel("superadmin"));
        assertEquals("admin", Role.ADMIN.getLabel());
        assertEquals("regular", Role.REGULAR.toString());
    }

    @Test
    public void eachRoleCreatesTheMatchingKindOfUser() {
        assertTrue(Role.REGULAR.newUser("U1", "a") instanceof RegularUser);
        assertTrue(Role.ADMIN.newUser("U2", "b") instanceof AdminUser);
        assertTrue(Role.SUPERADMIN.newUser("U3", "c") instanceof SuperAdminUser);
    }

    @Test
    public void unknownRoleIsRejected() {
        try {
            Role.fromLabel("boss");
            fail();
        } catch (CrobsException e) {
            assertTrue(e.getMessage().contains("Unknown role 'boss'"));
        }
    }

    @Test
    public void roomTypesParseIgnoringCase() throws CrobsException {
        assertEquals(RoomType.LECTURE_THEATRE, RoomType.fromLabel("lectureTheatre"));
        assertEquals(RoomType.COMPUTER_LAB, RoomType.fromLabel("COMPUTERLAB"));
        assertEquals(RoomType.SEMINAR_ROOM, RoomType.fromLabel("seminarRoom"));
        assertEquals(RoomType.MEETING_ROOM, RoomType.fromLabel("meetingroom"));
        assertEquals("meetingRoom", RoomType.MEETING_ROOM.getLabel());
        assertEquals("computerLab", RoomType.COMPUTER_LAB.toString());
    }

    @Test
    public void unknownRoomTypeIsRejected() {
        try {
            RoomType.fromLabel("garage");
            fail();
        } catch (CrobsException e) {
            assertTrue(e.getMessage().contains("Unknown room type 'garage'"));
        }
    }

    // ------------------------------------------------------------------ User

    @Test
    public void everyKindOfUserAnswersPermissionQuestionsForItself() {
        User regular = new RegularUser("U5", "Eve");
        assertEquals("U5", regular.getId());
        assertEquals("Eve", regular.getName());
        assertEquals(Role.REGULAR, regular.getRole());
        assertFalse(regular.isAdmin());
        assertFalse(regular.canChangeRoles());
        assertTrue(regular.canBeRemoved());

        User admin = new AdminUser("U6", "Sam");
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(admin.isAdmin());
        assertFalse(admin.canChangeRoles());
        assertFalse(admin.canBeRemoved());

        User boss = new SuperAdminUser("U0", "root");
        assertEquals(Role.SUPERADMIN, boss.getRole());
        assertTrue(boss.isAdmin());
        assertTrue(boss.canChangeRoles());
        assertFalse(boss.canBeRemoved());
        assertTrue(boss instanceof AdminUser);
    }

    // ------------------------------------------------------------------ Room

    @Test
    public void roomCopiesFeaturesAndKeepsThemReadOnly() {
        List<String> input = new ArrayList<>(Arrays.asList("tv"));
        Room room = new Room("R1", RoomType.MEETING_ROOM, 8, input);
        input.add("sneaky");
        assertEquals(Arrays.asList("tv"), room.getFeatures());
        try {
            room.getFeatures().add("x");
            fail();
        } catch (UnsupportedOperationException expected) {
            // read-only list, as intended
        }
        room.setType(RoomType.SEMINAR_ROOM);
        room.setCapacity(9);
        room.setFeatures(Arrays.asList("mic", "tv"));
        assertEquals("R1", room.getId());
        assertEquals(RoomType.SEMINAR_ROOM, room.getType());
        assertEquals(9, room.getCapacity());
        assertEquals(Arrays.asList("mic", "tv"), room.getFeatures());
    }

    @Test
    public void hasAllFeaturesIgnoresCase() {
        Room room = new Room("R1", RoomType.MEETING_ROOM, 8, Arrays.asList("Projector", "tv"));
        assertTrue(room.hasAllFeatures(Collections.<String>emptyList()));
        assertTrue(room.hasAllFeatures(Arrays.asList("projector")));
        assertTrue(room.hasAllFeatures(Arrays.asList("TV", "PROJECTOR")));
        assertFalse(room.hasAllFeatures(Arrays.asList("tv", "mic")));
        assertFalse(room.hasAllFeatures(Arrays.asList("mic")));
    }

    @Test
    public void parseFeaturesAcceptsValidLists() throws CrobsException {
        assertTrue(Room.parseFeatures(null).isEmpty());
        assertTrue(Room.parseFeatures("").isEmpty());
        assertEquals(Arrays.asList("a"), Room.parseFeatures("a"));
        assertEquals(Arrays.asList("projector", "whiteboard"), Room.parseFeatures("projector,whiteboard"));
        assertEquals(Arrays.asList("tv", "mic"), Room.parseFeatures("tv,mic,TV"));
    }

    @Test
    public void parseFeaturesRejectsSpacesAndEmptyItems() {
        for (String bad : new String[] {"a, b", "a b", "a\tb", ",a", "a,", "a,,b", ","}) {
            try {
                Room.parseFeatures(bad);
                fail("Should reject: " + bad);
            } catch (CrobsException e) {
                assertTrue(e.getMessage().startsWith("Features"));
            }
        }
    }

    // ------------------------------------------------------------------ Booking

    @Test
    public void bookingConflictRules() {
        Booking base = booking("B1", "R1", DAY, "09:00", "11:00");
        LocalDate other = DAY.plusDays(1);
        assertTrue(base.conflictsWith("R1", DAY, LocalTime.parse("10:00"), LocalTime.parse("12:00")));
        assertTrue(base.conflictsWith("R1", DAY, LocalTime.parse("08:00"), LocalTime.parse("09:30")));
        assertTrue(base.conflictsWith("R1", DAY, LocalTime.parse("09:00"), LocalTime.parse("11:00")));
        assertTrue(base.conflictsWith("R1", DAY, LocalTime.parse("09:30"), LocalTime.parse("10:00")));
        assertFalse(base.conflictsWith("R1", DAY, LocalTime.parse("11:00"), LocalTime.parse("12:00")));
        assertFalse(base.conflictsWith("R1", DAY, LocalTime.parse("08:00"), LocalTime.parse("09:00")));
        assertFalse(base.conflictsWith("R2", DAY, LocalTime.parse("09:00"), LocalTime.parse("11:00")));
        assertFalse(base.conflictsWith("R1", other, LocalTime.parse("09:00"), LocalTime.parse("11:00")));
    }

    @Test
    public void bookingExposesItsDetails() {
        Booking b = new Booking("B3", "U2", "R4", DAY, LocalTime.parse("09:00"), LocalTime.parse("10:00"), "talk");
        assertEquals("B3", b.getId());
        assertEquals("U2", b.getOwnerId());
        assertEquals("R4", b.getRoomId());
        assertEquals(DAY, b.getDate());
        assertEquals(LocalTime.parse("09:00"), b.getStartTime());
        assertEquals(LocalTime.parse("10:00"), b.getEndTime());
        assertEquals("talk", b.getPurpose());
    }

    @Test
    public void chronologicalOrderUsesDateThenStartThenId() {
        Booking laterDay = booking("B1", "R1", DAY.plusDays(1), "08:00", "09:00");
        Booking lateStart = booking("B2", "R1", DAY, "10:00", "11:00");
        Booking early = booking("B3", "R1", DAY, "08:00", "09:00");
        Booking tieShortId = booking("B9", "R2", DAY, "08:00", "09:00");
        Booking tieLongId = booking("B10", "R3", DAY, "08:00", "09:00");
        List<Booking> list = new ArrayList<>(Arrays.asList(laterDay, tieLongId, lateStart, tieShortId, early));
        Collections.sort(list, Booking.CHRONOLOGICAL);
        assertEquals(Arrays.asList(early, tieShortId, tieLongId, lateStart, laterDay), list);

        Booking sameLengthA = booking("B4", "R1", DAY, "20:00", "21:00");
        Booking sameLengthB = booking("B5", "R2", DAY, "20:00", "21:00");
        assertTrue(Booking.CHRONOLOGICAL.compare(sameLengthA, sameLengthB) < 0);
        assertTrue(Booking.CHRONOLOGICAL.compare(sameLengthB, sameLengthA) > 0);
        assertEquals(0, Booking.CHRONOLOGICAL.compare(sameLengthA, sameLengthA));
    }

    // ------------------------------------------------------------------ ScheduleEntry

    @Test
    public void scheduleEntryHidesOwnerWhenNotVisible() {
        Booking b = booking("B1", "R1", DAY, "09:00", "10:00");
        ScheduleEntry visible = new ScheduleEntry(b, true);
        ScheduleEntry hidden = new ScheduleEntry(b, false);
        assertEquals(b, visible.getBooking());
        assertEquals("U1", visible.getVisibleOwnerId());
        assertTrue(visible.isOwnerVisible());
        assertEquals(null, hidden.getVisibleOwnerId());
        assertFalse(hidden.isOwnerVisible());
    }
}
