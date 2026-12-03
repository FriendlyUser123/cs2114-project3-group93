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

package nextup.controller;

import java.util.Random;
import nextup.model.FakeTimeSource;
import nextup.model.OfficeHoursLine;

/**
 * Tests the controller's desk actions for the two-TA stretch goal, with the
 * real model.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.12.02
 */
public class DeskControllerTest extends student.TestCase {

    private LineController controller;

    /**
     * A controller with Ana and Ben waiting and no PIN set yet.
     */
    public void setUp() {
        OfficeHoursLine line = new OfficeHoursLine(new FakeTimeSource(),
            new Random(42));
        controller = new LineController(line);
        controller.join("Ana", "Q");
        controller.join("Ben", "Q");
    }


    /**
     * Sets the PIN and logs in.
     */
    private void loginTa() {
        assertTrue(controller.setTaPin("1234").isOk());
        assertTrue(controller.taLogin("1234").isOk());
    }


    /**
     * hasTaPin is false until a PIN is set.
     */
    public void testHasTaPin() {
        assertFalse(controller.hasTaPin());
        controller.setTaPin("12");
        assertFalse(controller.hasTaPin());
        controller.setTaPin("1234");
        assertTrue(controller.hasTaPin());
    }


    /**
     * Bad input: desk actions need a TA login.
     */
    public void testDeskActionsNeedLogin() {
        assertEquals("Only a TA can do that.",
            controller.callNext(2).getMessage());
        assertEquals("Only a TA can do that.",
            controller.finishCurrent(2).getMessage());
        assertEquals("Only a TA can do that.",
            controller.putBack(1).getMessage());
    }


    /**
     * Two desks call, finish, and put back, with a message for each.
     */
    public void testDeskActions() {
        loginTa();
        ActionResult call = controller.callNext(2);
        assertTrue(call.isOk());
        assertEquals("Desk 2 is now helping Ana.", call.getMessage());
        assertEquals("Desk 1 is now helping Ben.",
            controller.callNext(1).getMessage());
        assertEquals("Desk 2 is free.",
            controller.finishCurrent(2).getMessage());
        assertEquals("Desk 1 put their student back at the front.",
            controller.putBack(1).getMessage());
        assertEquals("Ben", controller.refreshSnapshot().getWaiting().get(0)
            .getName());
    }


    /**
     * Bad input: a desk that doesn't exist, a busy desk, a free desk, and
     * an empty line all fail with the model's message.
     */
    public void testDeskBadInput() {
        loginTa();
        assertEquals("There is no desk 3.",
            controller.callNext(3).getMessage());
        controller.callNext(1);
        assertEquals("Finish with Ana first.",
            controller.callNext(1).getMessage());
        assertEquals("No one is being helped",
            controller.finishCurrent(2).getMessage());
        assertEquals("No one is being helped",
            controller.putBack(2).getMessage());
        controller.callNext(2);
        controller.finishCurrent(2);
        assertEquals("No one is waiting",
            controller.callNext(2).getMessage());
    }


    /**
     * Starting a new line needs the right PIN and a closed line.
     */
    public void testStartNewLine() {
        loginTa();
        assertEquals("The line is still open.",
            controller.startNewLine("1234").getMessage());
        assertTrue(controller.closeLine().isOk());
        assertEquals("Wrong PIN",
            controller.startNewLine("9999").getMessage());
        assertTrue(controller.refreshSnapshot().isClosed());
        assertTrue(controller.startNewLine("1234").isOk());
        assertFalse(controller.refreshSnapshot().isClosed());
        assertFalse(controller.isTaMode());
        assertTrue(controller.join("Ana", "Q").isOk());
    }
}
