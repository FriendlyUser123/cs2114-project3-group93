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
// (Anthropic) to write this class from our Deliverable 2 specification, and
// again in D5 to add two TA desks and save/restore. After using this tool, I
// reviewed and edited the content as needed to ensure its accuracy and take
// full responsibility for the content in relation to grading. I understand
// that I am responsible for being able to complete this work without the use
// of assistance.

package nextup.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The office-hours line and every rule about it. This is the heart of the
 * model: it decides who can join, who is helped next, and keeps the
 * session stats. It knows nothing about the terminal, the controller, or
 * any view. It tells the outside world about changes only through
 * LineObserver.
 *
 * The Queue lives here: waiting is a LinkedDeque of HelpRequest, front of
 * the line first. A student who is called moves out of the deque to one of
 * the DESKS TA desks until they are finished or put back. Two TAs can each
 * help a student at the same time; the no-argument TA methods use desk 1.
 *
 * The whole line can be written to text and rebuilt (toSaveText and
 * fromSaveText), so the app can restore it after it closes.
 *
 * Every method that breaks a rule throws LineRuleException and leaves the
 * line exactly as it was (no change, no observer update).
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.12.02
 */
public class OfficeHoursLine {

    /** Longest allowed name, after cleaning. */
    public static final int MAX_NAME = 30;

    /** Longest allowed question, after cleaning. */
    public static final int MAX_QUESTION = 120;

    /** Most students who can join. Put back may go one past this. */
    public static final int MAX_WAITING = 50;

    /** How many TAs (desks) can help students at the same time. */
    public static final int DESKS = 2;

    /** The first line of every save file. */
    static final String SAVE_HEADER = "NEXTUP-SAVE 1";

    private static final long MILLIS_PER_MINUTE = 60000;
    private static final int TICKET_COUNT =
        HelpRequest.MAX_TICKET - HelpRequest.MIN_TICKET + 1;

    private final TimeSource clock;
    private final Random random;
    private final LinkedDeque<HelpRequest> waiting;
    private final List<LineObserver> observers;
    private final boolean[] usedTickets;
    private int ticketsIssued;
    private final HelpRequest[] helping; // one slot per desk, null = free
    private final long[] calledAtMillis;  // when each desk called its student
    private final boolean[] deskUsed;     // has this desk ever called next?
    private int helpedCount;
    private long totalWaitMillis;
    private long totalHelpMillis;
    private boolean closed;

    /**
     * Creates an open, empty line.
     *
     * @param clock
     *            where to get the time; tests pass a fake clock
     * @param random
     *            used to pick ticket numbers; tests pass new Random(42)
     * @throws IllegalArgumentException
     *             if either argument is null
     */
    public OfficeHoursLine(TimeSource clock, Random random) {
        if (clock == null || random == null) {
            throw new IllegalArgumentException(
                "Clock and random must not be null.");
        }
        this.clock = clock;
        this.random = random;
        waiting = new LinkedDeque<HelpRequest>();
        observers = new ArrayList<LineObserver>();
        usedTickets = new boolean[TICKET_COUNT];
        ticketsIssued = 0;
        helping = new HelpRequest[DESKS];
        calledAtMillis = new long[DESKS];
        deskUsed = new boolean[DESKS];
        helpedCount = 0;
        totalWaitMillis = 0;
        totalHelpMillis = 0;
        closed = false;
    }


    /**
     * Registers an observer and immediately sends it the current snapshot,
     * so a view never has "no data yet."
     *
     * @param observer
     *            the observer to add
     * @throws IllegalArgumentException
     *             if observer is null
     */
    public void addObserver(LineObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException(
                "Observer must not be null.");
        }
        observers.add(observer);
        observer.update(getSnapshot());
    }


    /**
     * Adds a student to the back of the line. Both strings are cleaned
     * first: control characters (newlines, tabs, ...) are removed, then the
     * text is trimmed. Every rule is checked on the cleaned text.
     *
     * @param name
     *            the student's name
     * @param question
     *            the student's question
     * @return the new, random ticket number (1000 to 9999)
     * @throws LineRuleException
     *             if the line is closed or full, a value is blank or too
     *             long, or this name is already waiting or being helped
     */
    public int join(String name, String question) {
        if (closed) {
            throw new LineRuleException("The line is closed.");
        }
        String cleanName = cleanText(name);
        String cleanQuestion = cleanText(question);
        if (cleanName.isEmpty()) {
            throw new LineRuleException("Name can't be blank.");
        }
        if (cleanQuestion.isEmpty()) {
            throw new LineRuleException("Question can't be blank.");
        }
        if (cleanName.length() > MAX_NAME) {
            throw new LineRuleException(
                "Names can be at most " + MAX_NAME + " characters.");
        }
        if (cleanQuestion.length() > MAX_QUESTION) {
            throw new LineRuleException(
                "Questions can be at most " + MAX_QUESTION + " characters.");
        }
        if (deskHelping(cleanName) != -1) {
            throw new LineRuleException("You're being helped right now.");
        }
        int existing = positionOfName(cleanName);
        if (existing != -1) {
            throw new LineRuleException(
                "You're already in line at #" + existing + ".");
        }
        if (waiting.size() >= MAX_WAITING) {
            throw new LineRuleException("The line is full.");
        }

        int ticket = newTicket();
        waiting.enqueue(new HelpRequest(ticket, cleanName, cleanQuestion,
            clock.nowMillis()));
        notifyObservers();
        return ticket;
    }


    /**
     * Returns where a ticket is in the waiting line.
     *
     * @param ticket
     *            the ticket to look for
     * @return the 1-based position, or -1 if that ticket is not waiting
     *         (including the student being helped)
     */
    public int positionOf(int ticket) {
        List<HelpRequest> line = waiting.toList();
        for (int i = 0; i < line.size(); i++) {
            if (line.get(i).getTicket() == ticket) {
                return i + 1;
            }
        }
        return -1;
    }


    /**
     * Removes a waiting student. Everyone behind them moves up one.
     *
     * @param ticket
     *            the student's ticket
     * @throws LineRuleException
     *             if no waiting student has that ticket
     */
    public void leave(int ticket) {
        HelpRequest found = null;
        for (HelpRequest request : waiting.toList()) {
            if (request.getTicket() == ticket) {
                found = request;
            }
        }
        if (found == null) {
            throw new LineRuleException("No ticket #" + ticket + " in line");
        }
        waiting.remove(found);
        notifyObservers();
    }


        /**
     * Calls the student at the front of the line to desk 1. This is the
     * one-TA version of callNext(int), kept for the terminal screens.
     *
     * @throws LineRuleException
     *             if the line is closed, desk 1 is busy, or no one waits
     */
    public void callNext() {
        callNext(1);
    }


    /**
     * Calls the student at the front of the line to a desk.
     *
     * @param desk
     *            the desk, 1 to DESKS
     * @throws LineRuleException
     *             if there is no such desk, the line is closed, that desk
     *             is already helping someone, or no one is waiting
     */
    public void callNext(int desk) {
        int i = deskIndex(desk);
        if (closed) {
            throw new LineRuleException("The line is closed.");
        }
        if (helping[i] != null) {
            throw new LineRuleException(
                "Finish with " + helping[i].getName() + " first.");
        }
        if (waiting.isEmpty()) {
            throw new LineRuleException("No one is waiting");
        }
        helping[i] = waiting.dequeue();
        calledAtMillis[i] = clock.nowMillis();
        deskUsed[i] = true;
        notifyObservers();
    }


        /**
     * Finishes with the student at desk 1. See finishCurrent(int).
     *
     * @throws LineRuleException
     *             if no one is being helped at desk 1
     */
    public void finishCurrent() {
        finishCurrent(1);
    }


    /**
     * Finishes with the student at a desk: counts them as helped, adds
     * their wait (join to called) to the stats, and adds how long they were
     * helped (called to now) to the total that wait estimates use.
     *
     * @param desk
     *            the desk, 1 to DESKS
     * @throws LineRuleException
     *             if there is no such desk or no one is being helped there
     */
    public void finishCurrent(int desk) {
        int i = deskIndex(desk);
        requireSomeoneHelped(i);
        helpedCount++;
        totalWaitMillis += calledAtMillis[i] - helping[i].getJoinedAtMillis();
        totalHelpMillis += clock.nowMillis() - calledAtMillis[i];
        helping[i] = null;
        notifyObservers();
    }


        /**
     * Puts the student at desk 1 back. See putBack(int).
     *
     * @throws LineRuleException
     *             if no one is being helped at desk 1
     */
    public void putBack() {
        putBack(1);
    }


    /**
     * Puts the student at a desk back at the FRONT of the line, with the
     * same ticket and join time. This is the one case where FIFO would be
     * unfair, so it is allowed even with 50 waiting (making 51). The time
     * spent with them does not count toward wait estimates, because the
     * help session did not finish.
     *
     * @param desk
     *            the desk, 1 to DESKS
     * @throws LineRuleException
     *             if there is no such desk or no one is being helped there
     */
    public void putBack(int desk) {
        int i = deskIndex(desk);
        requireSomeoneHelped(i);
        waiting.addToFront(helping[i]);
        helping[i] = null;
        notifyObservers();
    }


    /**
     * Closes the line. Observers get one last snapshot with the final
     * stats and isClosed() true. After this, join and callNext are refused.
     *
     * @throws LineRuleException
     *             if the line is already closed or someone is still being
     *             helped
     */
    public void closeLine() {
        if (closed) {
            throw new LineRuleException("The line is already closed.");
        }
        for (HelpRequest current : helping) {
            if (current != null) {
                throw new LineRuleException(
                    "Finish with " + current.getName() + " first.");
            }
        }
        closed = true;
        notifyObservers();
    }


    /**
     * Starts a new, empty line after this one was closed: nobody waiting,
     * both desks free, stats back to zero, every ticket number free again.
     * The observers stay, so every screen and the save file see the new
     * line at once.
     *
     * @throws LineRuleException
     *             if the line is still open
     */
    public void startNewLine() {
        if (!closed) {
            throw new LineRuleException("The line is still open.");
        }
        while (!waiting.isEmpty()) {
            waiting.dequeue();
        }
        for (int i = 0; i < usedTickets.length; i++) {
            usedTickets[i] = false;
        }
        ticketsIssued = 0;
        for (int i = 0; i < DESKS; i++) {
            helping[i] = null;
            calledAtMillis[i] = 0;
            deskUsed[i] = false;
        }
        helpedCount = 0;
        totalWaitMillis = 0;
        totalHelpMillis = 0;
        closed = false;
        notifyObservers();
    }


    /**
     * Builds a new read-only snapshot of the line and the stats.
     *
     * @return a snapshot; never null
     */
    public LineSnapshot getSnapshot() {
        long now = clock.nowMillis();
        List<LineEntry> desks = new ArrayList<LineEntry>();
        for (int i = 0; i < DESKS; i++) {
            desks.add(helping[i] == null ? null
                : toEntry(helping[i], 0, calledAtMillis[i], 0));
        }
        List<LineEntry> entries = new ArrayList<LineEntry>();
        List<HelpRequest> line = waiting.toList();
        for (int i = 0; i < line.size(); i++) {
            entries.add(toEntry(line.get(i), i + 1, now,
                estimateMinutes(i + 1)));
        }
        double average = 0.0;
        if (helpedCount > 0) {
            average = totalWaitMillis / (double)helpedCount
                / MILLIS_PER_MINUTE;
        }
        return LineSnapshot.forDesks(desks, entries, helpedCount, average,
            closed);
    }


    // ----------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------

    /**
     * Removes control characters (newline, tab, ...) and trims.
     *
     * @param text
     *            raw text from the user, possibly null
     * @return the cleaned text; "" if text was null
     */
    private String cleanText(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isISOControl(c)) {
                builder.append(c);
            }
        }
        return builder.toString().trim();
    }


    /**
     * Finds a waiting student by name, ignoring case.
     *
     * @param name
     *            a cleaned name
     * @return the 1-based position, or -1 if nobody waiting has that name
     */
    private int positionOfName(String name) {
        List<HelpRequest> line = waiting.toList();
        for (int i = 0; i < line.size(); i++) {
            if (line.get(i).getName().equalsIgnoreCase(name)) {
                return i + 1;
            }
        }
        return -1;
    }


    /**
     * Picks a random ticket that has not been used this session. A ticket
     * is never reused, so an old ticket can never remove someone new.
     *
     * @return the ticket number
     * @throws LineRuleException
     *             if all 9000 tickets have been used
     */
    private int newTicket() {
        if (ticketsIssued == TICKET_COUNT) {
            throw new LineRuleException("No tickets are left this session.");
        }
        int index = random.nextInt(TICKET_COUNT);
        while (usedTickets[index]) {
            index = random.nextInt(TICKET_COUNT);
        }
        usedTickets[index] = true;
        ticketsIssued++;
        return index + HelpRequest.MIN_TICKET;
    }


    /**
     * Throws if no one is being helped at a desk.
     *
     * @param index
     *            the desk's index, 0 to DESKS - 1
     */
    private void requireSomeoneHelped(int index) {
        if (helping[index] == null) {
            throw new LineRuleException("No one is being helped");
        }
    }


    /**
     * Turns a request into a view-safe row (no ticket).
     *
     * @param request
     *            the request
     * @param position
     *            its position (0 for being helped)
     * @param untilMillis
     *            the end of the wait to measure
     * @param estimate
     *            the estimated wait in minutes, 0 for the student being
     *            helped, or -1 if there is no estimate yet
     * @return the row
     */
    private LineEntry toEntry(
        HelpRequest request,
        int position,
        long untilMillis,
        int estimate) {
        long waited = untilMillis - request.getJoinedAtMillis();
        int minutes = (int)(Math.max(0, waited) / MILLIS_PER_MINUTE);
        return new LineEntry(position, request.getName(),
            request.getQuestion(), minutes, estimate);
    }


    /**
     * Estimates how many minutes until the student at a position is
     * called: their position times the average length of a finished help
     * session, rounded up to a whole minute. Put-backs never count as a
     * session, so one long put-back can't skew the estimate.
     *
     * Example: sessions of 4 and 6 minutes average 5, so position 3 is
     * about 15 minutes away.
     *
     * @param position
     *            1 for the front of the line
     * @return the estimate in whole minutes, or -1 if nobody has been
     *         helped yet (there is nothing to base it on)
     */
    private int estimateMinutes(int position) {
        // With two TAs working, the line moves twice as fast.
        if (helpedCount == 0) {
            return -1;
        }
        long millis = position * totalHelpMillis
            / ((long)helpedCount * activeDesks());
        return (int)((millis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE);
    }


    /**
     * Turns a 1-based desk number into an array index.
     *
     * @param desk
     *            the desk, 1 to DESKS
     * @return the index
     * @throws LineRuleException
     *             if there is no such desk
     */
    private int deskIndex(int desk) {
        if (desk < 1 || desk > DESKS) {
            throw new LineRuleException("There is no desk " + desk + ".");
        }
        return desk - 1;
    }


    /**
     * Finds the desk helping a student, ignoring case.
     *
     * @param name
     *            the student's name
     * @return the desk's index, or -1 if no desk is helping them
     */
    private int deskHelping(String name) {
        for (int i = 0; i < DESKS; i++) {
            if (helping[i] != null
                && helping[i].getName().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }


    /**
     * Counts the desks that have called at least one student. Estimates
     * divide by this, so one TA working alone gets the one-TA estimate.
     *
     * @return the number of desks in use, at least 1
     */
    private int activeDesks() {
        int count = 0;
        for (boolean used : deskUsed) {
            if (used) {
                count++;
            }
        }
        return Math.max(1, count);
    }


    // ----------------------------------------------------------
    // Save and restore (D5 stretch goal)
    // ----------------------------------------------------------

    /**
     * Writes the whole line as text, so it can be saved to a file and
     * restored with fromSaveText. One record per line, fields separated by
     * tabs. Names and questions can never contain tabs or newlines,
     * because join removes control characters.
     *
     * <pre>
     * NEXTUP-SAVE 1
     * STATS  helped  totalWaitMillis  totalHelpMillis  closed(0/1)
     * USED   desk                       (a desk that has called someone)
     * HELP   desk  calledAt  ticket  joinedAt  name  question
     * WAIT   ticket  joinedAt  name  question   (front of the line first)
     * </pre>
     *
     * @return the save text
     */
    public String toSaveText() {
        StringBuilder text = new StringBuilder(SAVE_HEADER).append('\n');
        text.append("STATS\t").append(helpedCount).append('\t')
            .append(totalWaitMillis).append('\t').append(totalHelpMillis)
            .append('\t').append(closed ? 1 : 0).append('\n');
        for (int i = 0; i < DESKS; i++) {
            if (deskUsed[i]) {
                text.append("USED\t").append(i + 1).append('\n');
            }
            if (helping[i] != null) {
                text.append("HELP\t").append(i + 1).append('\t')
                    .append(calledAtMillis[i]).append('\t');
                appendRequest(text, helping[i]);
            }
        }
        for (HelpRequest request : waiting.toList()) {
            text.append("WAIT\t");
            appendRequest(text, request);
        }
        return text.toString();
    }


    /**
     * Rebuilds a line from text written by toSaveText. Every value is
     * checked with the same rules join uses, so a damaged or hand-edited
     * file is rejected instead of producing a broken line.
     *
     * @param text
     *            the saved text
     * @param clock
     *            where the restored line gets the current time
     * @param random
     *            where it gets new ticket numbers
     * @return the restored line, with no observers
     * @throws IllegalArgumentException
     *             if the text is not a valid save, with a message saying
     *             what is wrong
     */
    public static OfficeHoursLine fromSaveText(
        String text,
        TimeSource clock,
        Random random) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("The save file is empty.");
        }
        String[] rows = text.split("\\r?\\n");
        if (!rows[0].equals(SAVE_HEADER)) {
            throw new IllegalArgumentException(
                "This is not a Next Up save file.");
        }
        OfficeHoursLine line = new OfficeHoursLine(clock, random);
        boolean sawStats = false;
        try {
            for (int r = 1; r < rows.length; r++) {
                if (rows[r].isEmpty()) {
                    continue;
                }
                String[] f = rows[r].split("\t", -1);
                if (f[0].equals("STATS") && f.length == 5 && !sawStats) {
                    line.restoreStats(f);
                    sawStats = true;
                }
                else if (f[0].equals("USED") && f.length == 2) {
                    line.deskUsed[line.savedDesk(f[1])] = true;
                }
                else if (f[0].equals("HELP") && f.length == 7) {
                    int i = line.savedDesk(f[1]);
                    if (line.helping[i] != null) {
                        throw new IllegalArgumentException(
                            "Desk " + f[1] + " appears twice.");
                    }
                    line.calledAtMillis[i] = Long.parseLong(f[2]);
                    line.helping[i] = line.restoreRequest(f, 3);
                    line.deskUsed[i] = true;
                }
                else if (f[0].equals("WAIT") && f.length == 5) {
                    if (line.waiting.size() >= MAX_WAITING + DESKS) {
                        throw new IllegalArgumentException(
                            "The saved line is too long.");
                    }
                    line.waiting.enqueue(line.restoreRequest(f, 1));
                }
                else {
                    throw new IllegalArgumentException(
                        "Row " + (r + 1) + " is not understood.");
                }
            }
        }
        catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "The save file has a number that is not valid.");
        }
        if (!sawStats) {
            throw new IllegalArgumentException(
                "The save file is missing its totals.");
        }
        if (line.closed && line.deskHelpingAnyone()) {
            throw new IllegalArgumentException(
                "A closed line can't have anyone at a desk.");
        }
        return line;
    }


    /**
     * Appends one request's fields and a newline.
     *
     * @param text
     *            where to append
     * @param request
     *            the request
     */
    private static void appendRequest(StringBuilder text, HelpRequest request) {
        text.append(request.getTicket()).append('\t')
            .append(request.getJoinedAtMillis()).append('\t')
            .append(request.getName()).append('\t')
            .append(request.getQuestion()).append('\n');
    }


    /**
     * Restores the totals from a STATS row.
     *
     * @param f
     *            the row's fields
     */
    private void restoreStats(String[] f) {
        helpedCount = Integer.parseInt(f[1]);
        totalWaitMillis = Long.parseLong(f[2]);
        totalHelpMillis = Long.parseLong(f[3]);
        if (helpedCount < 0 || totalWaitMillis < 0 || totalHelpMillis < 0
            || !(f[4].equals("0") || f[4].equals("1"))) {
            throw new IllegalArgumentException(
                "The saved totals are not valid.");
        }
        closed = f[4].equals("1");
    }


    /**
     * Reads a desk number from a save file.
     *
     * @param text
     *            the desk number as text
     * @return the desk's index
     */
    private int savedDesk(String text) {
        int desk = Integer.parseInt(text);
        if (desk < 1 || desk > DESKS) {
            throw new IllegalArgumentException(
                "The save file names desk " + desk + ", which doesn't exist.");
        }
        return desk - 1;
    }


    /**
     * Rebuilds one request from saved fields, checking it with join's
     * rules and marking its ticket as used.
     *
     * @param f
     *            the row's fields
     * @param start
     *            where the ticket field is
     * @return the request
     */
    private HelpRequest restoreRequest(String[] f, int start) {
        int ticket = Integer.parseInt(f[start]);
        long joined = Long.parseLong(f[start + 1]);
        String name = f[start + 2];
        String question = f[start + 3];
        if (ticket < HelpRequest.MIN_TICKET || ticket > HelpRequest.MAX_TICKET
            || usedTickets[ticket - HelpRequest.MIN_TICKET]) {
            throw new IllegalArgumentException(
                "Ticket " + ticket + " is not valid or appears twice.");
        }
        if (!isCleanText(name, MAX_NAME) || !isCleanText(question,
            MAX_QUESTION)) {
            throw new IllegalArgumentException(
                "A saved name or question is not valid.");
        }
        if (positionOfName(name) != -1 || deskHelping(name) != -1) {
            throw new IllegalArgumentException(
                name + " appears twice in the save file.");
        }
        usedTickets[ticket - HelpRequest.MIN_TICKET] = true;
        ticketsIssued++;
        return new HelpRequest(ticket, name, question, joined);
    }


    /**
     * Checks that saved text is what join would have stored.
     *
     * @param text
     *            the text
     * @param max
     *            its maximum length
     * @return true if it is non-blank, short enough, and already clean
     */
    private boolean isCleanText(String text, int max) {
        String clean = cleanText(text);
        return !clean.isEmpty() && clean.length() <= max
            && clean.equals(text);
    }


    /**
     * Checks whether any desk is helping someone.
     *
     * @return true if a desk is busy
     */
    private boolean deskHelpingAnyone() {
        for (HelpRequest current : helping) {
            if (current != null) {
                return true;
            }
        }
        return false;
    }


    /**
     * Sends a fresh snapshot to every observer.
     */
    private void notifyObservers() {
        LineSnapshot snapshot = getSnapshot();
        for (LineObserver observer : observers) {
            observer.update(snapshot);
        }
    }
}
