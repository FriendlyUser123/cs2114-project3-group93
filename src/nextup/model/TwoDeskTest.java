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

package nextup.model;

import java.util.List;
import java.util.Random;

/**
 * Tests the two-TA stretch goal in the model: two desks that call, finish,
 * and put back students on their own, and estimates that account for two
 * TAs working.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.12.02
 */
public class TwoDeskTest extends student.TestCase {

    private FakeTimeSource clock;
    private OfficeHoursLine line;
    private RecordingObserver observer;

    /**
     * An open line with Ana, Ben, and Cal waiting.
     */
    public void setUp() {
        clock = new FakeTimeSource();
        line = new OfficeHoursLine(clock, new Random(42));
        observer = new RecordingObserver();
        line.addObserver(observer);
        line.join("Ana", "Recursion?");
        line.join("Ben", "Generics?");
        line.join("Cal", "Big-O?");
    }


    /**
     * Runs an action that must break a rule, and checks its message and
     * that observers were not told about any change.
     *
     * @param action
     *            the action
     * @param message
     *            the expected message
     */
    private void assertRefused(Runnable action, String message) {
        int updates = observer.getUpdateCount();
        try {
            action.run();
            fail("Expected: " + message);
        }
        catch (LineRuleException e) {
            assertEquals(message, e.getMessage());
        }
        assertEquals(updates, observer.getUpdateCount());
    }


    /**
     * Each desk calls the next student, and the snapshot shows both.
     */
    public void testDesksCallIndependently() {
        line.callNext(1);
        line.callNext(2);
        LineSnapshot snap = observer.getLast();
        assertEquals(2, snap.getDeskCount());
        assertEquals("Ana", snap.getHelping(1).getName());
        assertEquals("Ben", snap.getHelping(2).getName());
        assertEquals("Ana", snap.getNowHelping().getName());
        assertEquals(1, snap.getWaiting().size());
        assertEquals("Cal", snap.getWaiting().get(0).getName());
    }


    /**
     * A busy desk can't call again, but the other desk can.
     */
    public void testBusyDeskRefused() {
        line.callNext(2);
        assertRefused(() -> line.callNext(2), "Finish with Ana first.");
        line.callNext(1);
        assertEquals("Ben", observer.getLast().getHelping(1).getName());
    }


    /**
     * Bad input: desk numbers that don't exist are refused for every
     * desk action, and the line is unchanged.
     */
    public void testBadDeskNumber() {
        assertRefused(() -> line.callNext(0), "There is no desk 0.");
        assertRefused(() -> line.callNext(3), "There is no desk 3.");
        assertRefused(() -> line.finishCurrent(3), "There is no desk 3.");
        assertRefused(() -> line.putBack(-1), "There is no desk -1.");
        assertEquals(3, observer.getLast().getWaiting().size());
    }


    /**
     * Finishing or putting back at one desk leaves the other desk alone.
     */
    public void testFinishAndPutBackPerDesk() {
        line.callNext(1);
        line.callNext(2);
        line.finishCurrent(2);
        LineSnapshot snap = observer.getLast();
        assertEquals(1, snap.getHelpedCount());
        assertNull(snap.getHelping(2));
        assertEquals("Ana", snap.getHelping(1).getName());

        line.putBack(1);
        snap = observer.getLast();
        assertNull(snap.getHelping(1));
        assertEquals("Ana", snap.getWaiting().get(0).getName());
        assertEquals(1, snap.getHelpedCount());
    }


    /**
     * Bad input: finishing or putting back at a free desk is refused.
     */
    public void testFreeDeskRefused() {
        line.callNext(1);
        assertRefused(() -> line.finishCurrent(2), "No one is being helped");
        assertRefused(() -> line.putBack(2), "No one is being helped");
    }


    /**
     * A student being helped at desk 2 can't join again.
     */
    public void testJoinWhileAtDeskTwo() {
        line.callNext(2);
        assertRefused(() -> line.join(" ana ", "Again?"),
            "You're being helped right now.");
    }


    /**
     * The line can close only when both desks are free.
     */
    public void testCloseNeedsBothDesksFree() {
        line.callNext(2);
        assertRefused(() -> line.closeLine(), "Finish with Ana first.");
        line.finishCurrent(2);
        line.closeLine();
        assertTrue(observer.getLast().isClosed());
        assertRefused(() -> line.callNext(1), "The line is closed.");
    }


    /**
     * With two TAs working, estimates are halved and rounded up: sessions
     * of 4 and 6 minutes average 5, so positions 1, 2, and 3 are about 3,
     * 5, and 8 minutes away instead of 5, 10, and 15.
     */
    public void testEstimateWithTwoTas() {
        line.join("Dee", "Q");
        line.join("Eve", "Q");
        line.join("Fay", "Q");
        line.callNext(1);
        line.callNext(2);
        clock.advanceMinutes(4);
        line.finishCurrent(1);
        clock.advanceMinutes(2);
        line.finishCurrent(2);
        List<LineEntry> waiting = observer.getLast().getWaiting();
        assertEquals("Cal", waiting.get(0).getName());
        assertEquals(3, waiting.get(0).getEstimatedWaitMinutes());
        assertEquals(5, waiting.get(1).getEstimatedWaitMinutes());
        assertEquals(8, waiting.get(2).getEstimatedWaitMinutes());
    }


    /**
     * One TA working alone keeps the one-TA estimate, even though the line
     * has two desks.
     */
    public void testEstimateWithOneTa() {
        line.callNext(2);
        clock.advanceMinutes(5);
        line.finishCurrent(2);
        assertEquals(5, observer.getLast().getWaiting().get(0)
            .getEstimatedWaitMinutes());
    }


    /**
     * Bad input: asking a snapshot for a desk that doesn't exist.
     */
    public void testSnapshotBadDesk() {
        LineSnapshot snap = observer.getLast();
        Exception thrown = null;
        try {
            snap.getHelping(3);
        }
        catch (IllegalArgumentException e) {
            thrown = e;
        }
        assertNotNull(thrown);
    }


    /**
     * After closing, a new line starts empty and open: nobody waiting,
     * both desks free, stats at zero, joins work again, and observers hear
     * about it.
     */
    public void testStartNewLine() {
        line.callNext(1);
        clock.advanceMinutes(4);
        line.finishCurrent(1);
        line.closeLine();
        int updates = observer.getUpdateCount();
        line.startNewLine();
        LineSnapshot after = line.getSnapshot();
        assertFalse(after.isClosed());
        assertTrue(after.getWaiting().isEmpty());
        assertNull(after.getHelping(1));
        assertNull(after.getHelping(2));
        assertEquals(0, after.getHelpedCount());
        assertEquals(updates + 1, observer.getUpdateCount());
        line.join("Ana", "Again?");
        assertEquals(1, line.getSnapshot().getWaiting().size());
        assertEquals(-1, line.getSnapshot().getWaiting().get(0)
            .getEstimatedWaitMinutes());
    }


    /**
     * Bad input: a new line can't start while this one is open.
     */
    public void testStartNewLineWhileOpen() {
        LineRuleException thrown = null;
        try {
            line.startNewLine();
        }
        catch (LineRuleException e) {
            thrown = e;
        }
        assertNotNull(thrown);
        assertEquals("The line is still open.", thrown.getMessage());
        assertEquals(3, line.getSnapshot().getWaiting().size());
    }
}
