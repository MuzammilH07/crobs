package hk.edu.polyu.comp.comp2021.crobs.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hk.edu.polyu.comp.comp2021.crobs.model.CrobsSystem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class SessionAndGuiControllerTest {
    private Path txt;
    private Path html;
    private GuiController gui;
    private CrobsSession session;

    @BeforeEach
    public void setUp() throws IOException {
        Path dir = Files.createTempDirectory("crobs-gui-test");
        html = dir.resolve("log.html");
        txt = dir.resolve("log.txt");
        CrobsSystem system = new CrobsSystem();
        session = new CrobsSession(new CommandInterpreter(system), new SessionLogger(html, txt));
        gui = new GuiController(session, system);
    }

    private String log() throws IOException {
        return new String(Files.readAllBytes(txt), StandardCharsets.UTF_8);
    }

    @Test
    public void sessionLogsOnlySuccessfulCommands() throws IOException {
        assertEquals(CommandResult.Status.SUCCESS, session.submit("login U0").getStatus());
        assertEquals(CommandResult.Status.ERROR, session.submit("nonsense").getStatus());
        assertEquals(CommandResult.Status.IGNORED, session.submit("  ").getStatus());
        assertEquals("login U0\n", log());
        assertTrue(session.submit("logout").getWarning().isEmpty());
    }

    @Test
    public void sessionReportsLogProblemsAsWarning() throws IOException {
        Files.delete(txt);
        Files.createDirectory(txt);
        CommandResult result = session.submit("login U0");
        assertEquals(CommandResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.getWarning().contains("Could not write to the log files"));
    }

    @Test
    public void guiControllerRunsCommandsAndExposesState() throws IOException {
        assertNull(gui.getCurrentUser());
        assertTrue(gui.getRooms().isEmpty());
        assertTrue(gui.getMyBookings().isEmpty());
        assertTrue(gui.getUsers().isEmpty());
        assertFalse(gui.canUndo());
        assertFalse(gui.canRedo());

        gui.submit("login U0");
        gui.submit("addUser Alice");
        gui.submit("addRoom meetingRoom 6 tv");
        gui.submit("book R1 2030-05-01 09:00 10:00 demo");
        assertEquals("U0", gui.getCurrentUser().getId());
        assertEquals(1, gui.getRooms().size());
        assertEquals(1, gui.getMyBookings().size());
        assertEquals(2, gui.getUsers().size());
        assertTrue(gui.canUndo());
        assertFalse(gui.canRedo());

        CommandResult undo = gui.submit("undo");
        assertEquals("Undid: book B1.", undo.getMessage());
        assertTrue(gui.getMyBookings().isEmpty());
        assertTrue(gui.canRedo());
        assertEquals("Redid: book B1.", gui.submit("redo").getMessage());
        assertEquals(1, gui.getMyBookings().size());
        assertTrue(log().contains("undo\nredo\n"));
    }

    @Test
    public void regularUserSeesNoUserList() {
        gui.submit("login U0");
        gui.submit("addUser Alice");
        gui.submit("logout");
        gui.submit("login U1");
        assertTrue(gui.getUsers().isEmpty());
    }
}
