package hk.edu.polyu.comp.comp2021.crobs.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hk.edu.polyu.comp.comp2021.crobs.model.CrobsSystem;
import hk.edu.polyu.comp.comp2021.crobs.view.ConsoleView;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ControllerTest {
    private CommandInterpreter interpreter;

    @BeforeEach
    public void setUp() {
        interpreter = new CommandInterpreter(new CrobsSystem());
    }

    private String ok(String line) {
        CommandResult result = interpreter.execute(line);
        assertEquals(CommandResult.Status.SUCCESS, result.getStatus(), line + " -> " + result.getMessage());
        return result.getMessage();
    }

    private String fails(String line) {
        CommandResult result = interpreter.execute(line);
        assertEquals(CommandResult.Status.ERROR, result.getStatus(), line);
        return result.getMessage();
    }

    private void prepareWorld() {
        ok("login U0");
        ok("addUser Alice Smith");
        ok("addRoom lectureTheatre 100 projector,whiteboard");
        ok("addRoom computerLab 30 computers");
        ok("logout");
        ok("login U1");
    }

    @Test
    public void blankAndUnknownLines() {
        assertEquals(CommandResult.Status.IGNORED, interpreter.execute("   ").getStatus());
        assertEquals(CommandResult.Status.IGNORED, interpreter.execute(null).getStatus());
        assertTrue(fails("dance now").contains("Unknown command 'dance'"));
    }

    @Test
    public void wrongArgumentCountShowsUsage() {
        assertTrue(fails("login").contains("Usage: login userID"));
        assertTrue(fails("login U0 extra").contains("Usage"));
        assertTrue(fails("book R1 2026-12-01 09:00").contains("Usage"));
        assertTrue(fails("quit now").contains("Usage: quit"));
    }

    @Test
    public void sessionAndUserCommands() {
        assertTrue(ok("login U0").contains("U0 (superadmin, superadmin)"));
        assertTrue(ok("addUser Alice Smith").contains("U1 (Alice Smith, regular)"));
        assertTrue(ok("changeRole U1 admin").contains("admin"));
        assertTrue(ok("changeRole U1 regular").contains("regular"));
        assertTrue(fails("changeRole U1 boss").contains("Unknown role"));
        assertTrue(ok("removeUser U1").contains("Cancelled 0 booking(s)"));
        assertTrue(fails("removeUser U1").contains("No user"));
        assertTrue(ok("logout").contains("Logged out"));
        assertTrue(fails("logout").contains("login first"));
    }

    @Test
    public void roomCommands() {
        ok("login U0");
        assertTrue(ok("addRoom meetingRoom 8").contains("R1 | type: meetingRoom | capacity: 8 | features: none"));
        assertTrue(ok("addRoom seminarRoom 20 tv,mic").contains("features: tv,mic"));
        assertTrue(fails("addRoom garage 5").contains("Unknown room type"));
        assertTrue(fails("addRoom meetingRoom many").contains("Invalid capacity 'many'"));
        assertTrue(fails("addRoom meetingRoom 5 a,,b").contains("empty item"));
        assertTrue(ok("modifyRoom R1 type computerLab").contains("computerLab"));
        assertTrue(ok("modifyRoom R1 CAPACITY 12").contains("capacity: 12"));
        assertTrue(ok("modifyRoom R1 features pc,projector").contains("features: pc,projector"));
        assertTrue(fails("modifyRoom R1 colour red").contains("Unknown room field"));
        assertTrue(fails("modifyRoom R1 capacity lots").contains("Invalid capacity"));
        assertTrue(ok("listRoom R1").startsWith("R1 |"));
        assertTrue(ok("listAllRooms").contains("R2 |"));
        assertTrue(ok("deleteRoom R2").contains("Deleted room R2"));
        assertTrue(fails("deleteRoom R2").contains("No room"));
    }

    @Test
    public void listAllRoomsWhenEmpty() {
        ok("login U0");
        assertEquals("There are no rooms.", ok("listAllRooms"));
    }

    @Test
    public void bookingCommandsEndToEnd() {
        prepareWorld();
        assertTrue(ok("book R1 2030-01-15 09:00 10:30 weekly team meeting")
                .contains("B1 | room: R1 | 2030-01-15 09:00-10:30 | purpose: weekly team meeting"));
        assertTrue(fails("book R1 2030-01-15 10:00 11:00 clash").contains("already booked"));
        assertTrue(ok("modifyBooking B1 R2 2030-01-16 13:00 14:00 moved lab session")
                .contains("B1 | room: R2 | 2030-01-16 13:00-14:00 | purpose: moved lab session"));
        assertTrue(ok("listBookings").contains("B1"));
        assertTrue(ok("schedule R2 2030-01-14").contains("B1 | 2030-01-16 13:00-14:00 | user: U1"));
        assertTrue(ok("schedule R1 2030-01-14").contains("No bookings"));
        assertTrue(ok("search 2030-01-16 13:00 14:00 10 computers").contains("No rooms are available"));
        assertTrue(ok("search 2030-01-16 15:00 16:00 10 computers").contains("1 room(s) available"));
        assertTrue(ok("search 2030-01-16 15:00 16:00 10").contains("2 room(s) available"));
        assertTrue(ok("deleteBooking B1").contains("Cancelled booking B1"));
        assertEquals("You have no bookings.", ok("listBookings"));
    }

    @Test
    public void invalidDatesTimesAndNumbersAreReported() {
        prepareWorld();
        assertTrue(fails("book R1 2030-13-45 09:00 10:00 x").contains("Invalid date"));
        assertTrue(fails("book R1 tomorrow 09:00 10:00 x").contains("Invalid date"));
        assertTrue(fails("book R1 2030-01-15 9:00 10:00 x").contains("Invalid time"));
        assertTrue(fails("book R1 2030-01-15 09:00 25:00 x").contains("Invalid time"));
        assertTrue(fails("search 2030-01-15 09:00 10:00 lots").contains("Invalid minCapacity"));
        assertTrue(fails("schedule R1 someday").contains("Invalid date"));
        assertTrue(fails("book R1 2030-01-15 10:00 09:00 x").contains("after start"));
    }

    @Test
    public void permissionErrorsAreReportedNotThrown() {
        prepareWorld();
        assertTrue(fails("addUser Bob").contains("Only admin"));
        assertTrue(fails("addRoom meetingRoom 5").contains("Only admin"));
        assertTrue(fails("changeRole U1 admin").contains("Only the superadmin"));
    }

    @Test
    public void quitIsFlaggedAsQuit() {
        CommandResult result = interpreter.execute("quit");
        assertEquals(CommandResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.isQuit());
        assertEquals("Goodbye.", result.getMessage());
        assertTrue(!interpreter.execute("login U0").isQuit());
    }

    @Test
    public void sessionLoggerWritesHtmlAndTextWithEscaping() throws IOException {
        Path dir = Files.createTempDirectory("crobs-logger-test");
        Path html = dir.resolve("nested").resolve("log.html");
        Path txt = dir.resolve("nested").resolve("log.txt");
        SessionLogger logger = new SessionLogger(html, txt);
        assertEquals("", new String(Files.readAllBytes(txt), StandardCharsets.UTF_8));
        logger.log("login U0");
        logger.log("addUser <b>Tom & \"Jerry\"</b>");
        assertEquals("login U0\naddUser <b>Tom & \"Jerry\"</b>\n",
                new String(Files.readAllBytes(txt), StandardCharsets.UTF_8));
        String page = new String(Files.readAllBytes(html), StandardCharsets.UTF_8);
        assertTrue(page.contains("<tr><td>1</td><td>login U0</td></tr>"));
        assertTrue(page.contains("<tr><td>2</td><td>addUser &lt;b&gt;Tom &amp; &quot;Jerry&quot;&lt;/b&gt;</td></tr>"));
        assertTrue(page.contains("<table"));
    }

    @Test
    public void controllerLogsOnlySuccessfulCommandsAndStopsAtQuit() throws IOException {
        Path dir = Files.createTempDirectory("crobs-controller-test");
        Path html = dir.resolve("log.html");
        Path txt = dir.resolve("log.txt");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CrobsController controller = new CrobsController(interpreter,
                new ConsoleView(new PrintStream(bytes, true, "UTF-8")), new SessionLogger(html, txt));
        String input = "login U0\n\nbogus command\n  addUser Zed  \nquit\naddUser NeverRuns\n";
        controller.run(new BufferedReader(new StringReader(input)));
        assertEquals("login U0\naddUser Zed\nquit\n", new String(Files.readAllBytes(txt), StandardCharsets.UTF_8));
        String console = bytes.toString("UTF-8");
        assertTrue(console.contains("Error: Unknown command 'bogus'"));
        assertTrue(console.contains("Goodbye."));
        assertTrue(!console.contains("NeverRuns"));
    }

    @Test
    public void controllerEndsAtEndOfInputAndSurvivesLogFailure() throws IOException {
        Path dir = Files.createTempDirectory("crobs-controller-test2");
        Path html = dir.resolve("log.html");
        Path txt = dir.resolve("log.txt");
        SessionLogger logger = new SessionLogger(html, txt);
        Files.delete(txt);
        Files.createDirectory(txt); // a directory where a file should be, so writing fails
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CrobsController controller = new CrobsController(interpreter,
                new ConsoleView(new PrintStream(bytes, true, "UTF-8")), logger);
        controller.run(new BufferedReader(new StringReader("login U0\nlogout")));
        assertTrue(bytes.toString("UTF-8").contains("Could not write to the log files"));
    }

    @Test
    public void undoRedoAndListUsersCommands() {
        assertTrue(fails("undo").contains("login first"));
        ok("login U0");
        assertTrue(fails("undo").contains("Nothing to undo"));
        ok("addUser Alice");
        assertTrue(ok("listUsers").contains("U1 (Alice, regular)"));
        assertEquals("Undid: addUser U1.", ok("undo"));
        assertTrue(!ok("listUsers").contains("U1"));
        assertEquals("Redid: addUser U1.", ok("redo"));
        assertTrue(fails("redo").contains("Nothing to redo"));
        assertTrue(fails("undo now").contains("Usage: undo"));
    }

    @Test
    public void usageIsGeneratedFromParameterNames() {
        assertTrue(fails("addRoom").contains("Usage: addRoom roomType capacity [features]"));
        assertTrue(fails("book R1").contains("Usage: book roomID date(yyyy-MM-dd) startTime(HH:mm) "
                + "endTime(HH:mm) purpose..."));
        assertTrue(fails("addUser").contains("Usage: addUser name..."));
    }
}
