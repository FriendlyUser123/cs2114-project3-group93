// Project 3 fall 2026
// Virginia Tech Honor Code Pledge:
//
// As a Hokie, I will conduct myself with honor and integrity at all times.
// I will not lie, cheat, or steal, nor will I accept the actions of those who
// do.
// -- Aditya Banerjee (adityab7)

// LLM Statement:
//
// During the preparation of this assignment, I, Aditya Banerjee, used Claude
// (Anthropic) to write these tests for our Deliverable 5 build. After using
// this tool, I reviewed and edited the content as needed to ensure its
// accuracy and take full responsibility for the content in relation to
// grading. I understand that I am responsible for being able to complete this
// work without the use of assistance.

package nextup.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.GraphicsEnvironment;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import nextup.controller.LineController;
import nextup.model.FakeTimeSource;
import nextup.model.OfficeHoursLine;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the window's panels by typing into their fields and clicking their
 * buttons, the same way a person would, with the real controller and
 * model. No window is opened, so these run without a screen.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.12.02
 */
public class WindowTest {

    private OfficeHoursLine line;
    private LineController controller;
    private StudentPanel students;
    private TaPanel ta;

    /**
     * Builds the panels on an empty line, with the TA panel observing it.
     */
    @Before
    public void setUp() {
        line = new OfficeHoursLine(new FakeTimeSource(), new Random(42));
        controller = new LineController(line);
        students = new StudentPanel(controller);
        ta = new TaPanel(controller, OfficeHoursLine.DESKS);
        line.addObserver(ta);
    }


    /**
     * Types a name and question and clicks Join.
     *
     * @param name
     *            the name
     * @param question
     *            the question
     */
    private void join(String name, String question) {
        students.nameField().setText(name);
        students.questionField().setText(question);
        students.joinButton().doClick();
    }


    /**
     * Sets the PIN 1234 and logs in through the TA panel.
     */
    private void loginTa() {
        ta.newPinField().setText("1234");
        ta.setPin();
        ta.loginPinField().setText("1234");
        ta.login();
    }


    /**
     * Joining shows the ticket and clears the fields for the next student.
     */
    @Test
    public void testJoin() {
        join("Ana", "Recursion?");
        assertTrue(students.statusText().startsWith(
            "You're #1. Your ticket is "));
        assertEquals("", students.nameField().getText());
        assertEquals(1, line.getSnapshot().getWaiting().size());
    }


    /**
     * Bad input: a blank name shows the model's message and keeps what was
     * typed.
     */
    @Test
    public void testJoinBlankName() {
        join("   ", "Recursion?");
        assertEquals("Name can't be blank.", students.statusText());
        assertEquals("Recursion?", students.questionField().getText());
        assertEquals(0, line.getSnapshot().getWaiting().size());
    }


    /**
     * Leaving needs the real ticket; letters are refused.
     */
    @Test
    public void testLeave() {
        join("Ana", "Q");
        Matcher match = Pattern.compile("(\\d{4})\\.$").matcher(
            students.statusText());
        assertTrue(match.find());
        students.ticketField().setText("abc");
        students.leaveButton().doClick();
        assertEquals("Enter your ticket number, like 4821.",
            students.statusText());
        students.ticketField().setText(match.group(1));
        students.leaveButton().doClick();
        assertEquals("You left the line.", students.statusText());
        assertEquals("", students.ticketField().getText());
        assertEquals(0, line.getSnapshot().getWaiting().size());
    }


    /**
     * The TA panel starts by asking for a PIN, refuses a bad one, then
     * moves to login and to the desks.
     */
    @Test
    public void testPinAndLogin() {
        assertEquals("pin", ta.shownCard());
        ta.newPinField().setText("12");
        ta.setPin();
        assertEquals("Enter a PIN with 4 to 8 digits.", ta.statusText());
        assertEquals("pin", ta.shownCard());

        ta.newPinField().setText("1234");
        ta.setPin();
        assertEquals("login", ta.shownCard());
        ta.loginPinField().setText("9999");
        ta.login();
        assertEquals("Wrong PIN", ta.statusText());
        assertEquals("login", ta.shownCard());

        ta.loginPinField().setText("1234");
        ta.login();
        assertEquals("desks", ta.shownCard());
        assertEquals("", new String(ta.loginPinField().getPassword()));
    }


    /**
     * When a PIN was already set, the TA panel starts at login.
     */
    @Test
    public void testStartsAtLoginWhenPinSet() {
        controller.setTaPin("4321");
        assertEquals("login", new TaPanel(controller, 2).shownCard());
    }


    /**
     * Two desks call, show, and finish their own students, and the
     * buttons turn on and off with the line.
     */
    @Test
    public void testTwoDesks() {
        loginTa();
        assertFalse(ta.callButton(1).isEnabled());
        join("Ana", "Recursion?");
        join("Ben", "Generics?");
        assertTrue(ta.callButton(1).isEnabled());

        ta.callButton(2).doClick();
        assertEquals("Desk 2 is now helping Ana.", ta.statusText());
        assertEquals("Ana - Recursion?", ta.deskShown(2));
        assertFalse(ta.callButton(2).isEnabled());
        assertTrue(ta.finishButton(2).isEnabled());
        assertFalse(ta.finishButton(1).isEnabled());

        ta.callButton(1).doClick();
        assertEquals("Ben - Generics?", ta.deskShown(1));
        ta.finishButton(2).doClick();
        assertEquals("Free", ta.deskShown(2));
        assertEquals("Desk 2 is free.", ta.statusText());

        ta.putBack(1);
        assertEquals("Free", ta.deskShown(1));
        assertEquals("Ben", line.getSnapshot().getWaiting().get(0)
            .getName());
    }


    /**
     * Closing takes two clicks, and the closed line turns the desk
     * buttons off and shows the totals.
     */
    @Test
    public void testCloseTakesTwoClicks() {
        loginTa();
        ta.closeButton().doClick();
        assertFalse(line.getSnapshot().isClosed());
        assertEquals("Click again to close", ta.closeButton().getText());
        ta.closeButton().doClick();
        assertTrue(line.getSnapshot().isClosed());
        assertFalse(ta.closeButton().isEnabled());
        assertTrue(ta.statusText().startsWith("The line is closed."));

        join("Ana", "Q");
        assertEquals("The line is closed.", students.statusText());
    }


    /**
     * Bad input: closing while a desk is busy is refused, and any other
     * action cancels a half-done close.
     */
    @Test
    public void testCloseRefusedWhileHelping() {
        loginTa();
        join("Ana", "Q");
        ta.callNext(1);
        ta.closeLine();
        ta.finish(2);
        assertEquals("Close the line", ta.closeButton().getText());
        ta.closeLine();
        ta.closeLine();
        assertEquals("Finish with Ana first.", ta.statusText());
        assertFalse(line.getSnapshot().isClosed());
    }


    /**
     * Logging out returns to the login card.
     */
    @Test
    public void testLogout() {
        loginTa();
        ta.logout();
        assertEquals("login", ta.shownCard());
        assertFalse(controller.isTaMode());
    }


    /**
     * The whole window builds and lists its two observers. It needs a
     * screen, so it is skipped when there is none.
     */
    @Test
    public void testMainWindow() {
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());
        MainWindow window = new MainWindow(controller, 2);
        assertEquals(2, window.getObservers().size());
        window.showNotice("Hello");
        window.dispose();
    }


    /**
     * Closing the line swaps the desks for the new-line form; the right
     * PIN starts an empty line and goes back to the login card.
     */
    @Test
    public void testStartNewLineButton() {
        loginTa();
        join("Ana", "Q");
        ta.closeLine();
        ta.closeLine();
        assertEquals("new line", ta.shownCard());
        ta.newLinePinField().setText("0000");
        ta.startNewLine();
        assertEquals("Wrong PIN", ta.statusText());
        assertTrue(line.getSnapshot().isClosed());
        ta.newLinePinField().setText("1234");
        ta.startNewLine();
        assertEquals("login", ta.shownCard());
        assertFalse(line.getSnapshot().isClosed());
        assertTrue(line.getSnapshot().getWaiting().isEmpty());
        join("Ben", "Q");
        assertEquals(1, line.getSnapshot().getWaiting().size());
    }
}
