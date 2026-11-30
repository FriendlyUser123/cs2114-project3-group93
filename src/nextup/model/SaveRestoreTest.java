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
 * Tests the save-and-restore stretch goal in the model: a line written with
 * toSaveText comes back the same from fromSaveText, and damaged text is
 * rejected with a clear message.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public class SaveRestoreTest extends student.TestCase {

    private FakeTimeSource clock;
    private OfficeHoursLine line;
    private int calTicket;

    /**
     * A line with history: Ana was helped for 4 minutes, Ben is at desk 2,
     * and Cal, Dee, and Eve are waiting.
     */
    public void setUp() {
        clock = new FakeTimeSource();
        line = new OfficeHoursLine(clock, new Random(42));
        line.join("Ana", "Recursion?");
        line.join("Ben", "Generics?");
        calTicket = line.join("Cal", "Big-O of remove?");
        line.join("Dee", "Q");
        line.join("Eve", "Q");
        line.callNext(1);
        clock.advanceMinutes(4);
        line.finishCurrent(1);
        line.callNext(2);
        clock.advanceMinutes(1);
    }


    /**
     * Restores text with a fresh Random.
     *
     * @param text
     *            the saved text
     * @return the restored line
     */
    private OfficeHoursLine restore(String text) {
        return OfficeHoursLine.fromSaveText(text, clock, new Random(7));
    }


    /**
     * Checks that restoring some text fails with a message containing a
     * phrase.
     *
     * @param text
     *            the bad save text
     * @param phrase
     *            part of the expected message
     */
    private void assertBad(String text, String phrase) {
        Exception thrown = null;
        try {
            restore(text);
        }
        catch (IllegalArgumentException e) {
            thrown = e;
        }
        assertNotNull("Should reject: " + text, thrown);
        assertTrue(thrown.getMessage(), thrown.getMessage().contains(phrase));
    }


    /**
     * The good text with one row added at the end.
     *
     * @param row
     *            the row, without its newline
     * @return the text
     */
    private String withRow(String row) {
        return line.toSaveText() + row + "\n";
    }


    /**
     * A restored line has the same desks, order, totals, and estimates,
     * and saves to exactly the same text.
     */
    public void testRoundTrip() {
        String text = line.toSaveText();
        OfficeHoursLine copy = restore(text);
        LineSnapshot before = line.getSnapshot();
        LineSnapshot after = copy.getSnapshot();
        assertNull(after.getHelping(1));
        assertEquals("Ben", after.getHelping(2).getName());
        assertEquals(before.getHelpedCount(), after.getHelpedCount());
        assertEquals(before.getAverageWaitMinutes(),
            after.getAverageWaitMinutes(), 0.001);
        List<LineEntry> waiting = after.getWaiting();
        assertEquals(3, waiting.size());
        assertEquals("Cal", waiting.get(0).getName());
        assertEquals("Big-O of remove?", waiting.get(0).getQuestion());
        assertEquals("Eve", waiting.get(2).getName());
        for (int i = 0; i < waiting.size(); i++) {
            assertEquals(before.getWaiting().get(i).getEstimatedWaitMinutes(),
                waiting.get(i).getEstimatedWaitMinutes());
            assertEquals(before.getWaiting().get(i).getMinutesWaited(),
                waiting.get(i).getMinutesWaited());
        }
        assertEquals(text, copy.toSaveText());
    }


    /**
     * Restored students keep their tickets, and the restored line keeps
     * working: Cal can leave, and desk 2 can finish with Ben.
     */
    public void testRestoredLineKeepsWorking() {
        OfficeHoursLine copy = restore(line.toSaveText());
        copy.leave(calTicket);
        assertEquals("Dee", copy.getSnapshot().getWaiting().get(0)
            .getName());
        copy.finishCurrent(2);
        assertEquals(2, copy.getSnapshot().getHelpedCount());
        copy.callNext(1);
        assertEquals("Dee", copy.getSnapshot().getHelping(1).getName());
    }


    /**
     * A restored ticket is never handed out again, even by a Random that
     * would pick it first.
     */
    public void testRestoredTicketsAreNotReissued() {
        OfficeHoursLine first = new OfficeHoursLine(clock, new Random(5));
        int ticket = first.join("Ana", "Q");
        OfficeHoursLine copy = OfficeHoursLine.fromSaveText(
            first.toSaveText(), clock, new Random(5));
        assertFalse(ticket == copy.join("Ben", "Q"));
    }


    /**
     * A closed line and an empty line restore too.
     */
    public void testClosedAndEmptyLines() {
        OfficeHoursLine empty = new OfficeHoursLine(clock, new Random(1));
        assertEquals(0, restore(empty.toSaveText()).getSnapshot()
            .getWaiting().size());
        empty.closeLine();
        assertTrue(restore(empty.toSaveText()).getSnapshot().isClosed());
    }


    /**
     * Bad input: empty text, a file that isn't ours, and missing totals.
     */
    public void testNotASaveFile() {
        assertBad(null, "empty");
        assertBad("   \n", "empty");
        assertBad("hello\n", "not a Next Up save file");
        assertBad(OfficeHoursLine.SAVE_HEADER + "\n", "missing its totals");
    }


    /**
     * Bad input: unknown rows, rows with the wrong number of fields (a tab
     * in a name adds a field), and numbers that aren't numbers.
     */
    public void testBadRows() {
        assertBad(withRow("PIZZA\t1"), "not understood");
        assertBad(withRow("WAIT\t1500\t0\tZed\tQ\textra"), "not understood");
        assertBad(withRow("WAIT\tabc\t0\tZed\tQ"), "not valid");
        assertBad(withRow("STATS\t0\t0\t0\t0"), "not understood");
    }


    /**
     * Bad input: ticket numbers out of range or used twice.
     */
    public void testBadTickets() {
        assertBad(withRow("WAIT\t999\t0\tZed\tQ"), "Ticket 999");
        assertBad(withRow("WAIT\t" + calTicket + "\t0\tZed\tQ"),
            "appears twice");
    }


    /**
     * Bad input: names and questions join would never store.
     */
    public void testBadNames() {
        assertBad(withRow("WAIT\t1500\t0\tCal\tQ"), "appears twice");
        assertBad(withRow("WAIT\t1500\t0\t \tQ"), "not valid");
        assertBad(withRow("WAIT\t1500\t0\t Zed \tQ"), "not valid");
        assertBad(withRow("WAIT\t1500\t0\t"
            + "abcdefghijklmnopqrstuvwxyzabcde\tQ"), "not valid");
    }


    /**
     * Bad input: desks that don't exist, a desk used twice, and a closed
     * line with someone still at a desk.
     */
    public void testBadDesks() {
        assertBad(withRow("USED\t3"), "desk 3");
        assertBad(withRow("HELP\t2\t0\t1500\t0\tZed\tQ"), "appears twice");
        String closedBusy = line.toSaveText().replace("\t0\nUSED",
            "\t1\nUSED");
        assertBad(closedBusy, "closed line");
    }


    /**
     * Bad input: totals that are negative or a closed flag that isn't 0
     * or 1.
     */
    public void testBadTotals() {
        String header = OfficeHoursLine.SAVE_HEADER + "\n";
        assertBad(header + "STATS\t-1\t0\t0\t0\n", "totals");
        assertBad(header + "STATS\t0\t0\t0\t2\n", "totals");
    }


    /**
     * Bad input: a saved line longer than the line can ever get.
     */
    public void testTooManyWaiting() {
        StringBuilder text = new StringBuilder(OfficeHoursLine.SAVE_HEADER
            + "\nSTATS\t0\t0\t0\t0\n");
        for (int i = 0; i < OfficeHoursLine.MAX_WAITING
            + OfficeHoursLine.DESKS + 1; i++) {
            text.append("WAIT\t").append(2000 + i).append("\t0\tS")
                .append(i).append("\tQ\n");
        }
        assertBad(text.toString(), "too long");
    }
}
