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
// (Anthropic) to write this class for our Swing board stretch goal and to
// extend it in D5 for two TA desks and the main window. After using this tool,
// I reviewed and edited the content as needed to ensure its accuracy and take
// full responsibility for the content in relation to grading. I understand
// that I am responsible for being able to complete this work without the use
// of assistance.

package nextup.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import nextup.model.LineEntry;
import nextup.model.LineObserver;
import nextup.model.LineSnapshot;

/**
 * The live "Now Helping" board: the part of the window that faces the
 * room. It is a LineObserver, so it redraws on every change to the line
 * without the model or controller knowing it exists. It only displays.
 *
 * Threads: Swing components may be touched only on Swing's event thread,
 * so update hands the immutable snapshot to that thread with invokeLater.
 * The board keeps no snapshot.
 *
 * Like the student screen, it shows names but never questions or tickets.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public class BoardView implements LineObserver {

    private final JPanel content;
    private final JTextArea helpingArea;
    private final JTextArea waitingArea;
    private final JLabel statsLabel;
    private final JTextArea footerArea;
    private JFrame frame;

    /**
     * Builds the board's contents. No window appears until open is called
     * (or the main window adds getComponent()), so the board can be tested
     * without a screen.
     */
    public BoardView() {
        helpingArea = textArea(Font.BOLD, 34);
        helpingArea.setForeground(Theme.ACCENT);
        helpingArea.setBackground(Theme.BACKGROUND);
        helpingArea.setText(" ");
        statsLabel = Theme.label(" ", Font.PLAIN, 18, Theme.MUTED);
        footerArea = textArea(Font.PLAIN, 14);
        footerArea.setForeground(Theme.MUTED);
        footerArea.setBackground(Theme.BACKGROUND);
        footerArea.setLineWrap(true);
        footerArea.setWrapStyleWord(true);

        waitingArea = textArea(Font.PLAIN, 26);
        waitingArea.setForeground(Theme.TEXT);
        waitingArea.setBackground(Theme.PANEL);
        waitingArea.setBorder(
            BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(Theme.heading("NOW HELPING"), BorderLayout.NORTH);
        top.add(helpingArea, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(waitingArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel middle = new JPanel(new BorderLayout(0, 8));
        middle.setOpaque(false);
        middle.add(Theme.heading("UP NEXT"), BorderLayout.NORTH);
        middle.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setOpaque(false);
        bottom.add(statsLabel, BorderLayout.NORTH);
        bottom.add(footerArea, BorderLayout.SOUTH);

        content = new JPanel(new BorderLayout(0, 20));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        content.add(top, BorderLayout.NORTH);
        content.add(middle, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
    }


    /**
     * Returns the board's contents, so the main window can place it.
     *
     * @return the board panel
     */
    public JComponent getComponent() {
        return content;
    }


    /**
     * Opens the board in its own window. The terminal version uses this.
     * It never takes the keyboard, so typing keeps going to the terminal.
     */
    public void open() {
        SwingUtilities.invokeLater(() -> {
            frame = new JFrame("Next Up");
            frame.setDefaultCloseOperation(
                WindowConstants.DISPOSE_ON_CLOSE);
            frame.setAutoRequestFocus(false);
            frame.setFocusableWindowState(false);
            frame.setContentPane(content);
            frame.setSize(new Dimension(760, 620));
            frame.setVisible(true);
        });
    }


    /**
     * Redraws the board from a new snapshot.
     *
     * @param snapshot
     *            the new line
     */
    @Override
    public void update(LineSnapshot snapshot) {
        SwingUtilities.invokeLater(() -> {
            helpingArea.setText(helpingText(snapshot));
            waitingArea.setText(waitingText(snapshot));
            waitingArea.setCaretPosition(0);
            statsLabel.setText(statsText(snapshot));
        });
    }


    /**
     * Shows a short notice at the bottom of the board, such as "Restored
     * the line: 3 waiting."
     *
     * @param notice
     *            the sentence to show
     */
    public void showNotice(String notice) {
        SwingUtilities.invokeLater(() -> footerArea.setText(notice));
    }


    /**
     * Tells the user the terminal is done. An open Swing window keeps Java
     * running, so the terminal version ends when this window is closed.
     */
    public void programEnded() {
        SwingUtilities.invokeLater(() -> {
            if (frame != null && frame.isDisplayable()) {
                footerArea.setText("Close this window to exit.");
                System.out.println("Close the board window to exit.");
            }
        });
    }


    /**
     * Returns the "now helping" text: one line per TA desk.
     *
     * @param snapshot
     *            the line
     * @return who each desk is helping, or that the line is closed
     */
    static String helpingText(LineSnapshot snapshot) {
        if (snapshot.isClosed()) {
            return "Line closed";
        }
        StringBuilder text = new StringBuilder();
        for (int desk = 1; desk <= snapshot.getDeskCount(); desk++) {
            if (desk > 1) {
                text.append('\n');
            }
            LineEntry current = snapshot.getHelping(desk);
            text.append("Desk ").append(desk).append(": ")
                .append(current == null ? "free" : current.getName());
        }
        return text.toString();
    }


    /**
     * Returns the waiting list, one student per line.
     *
     * @param snapshot
     *            the line
     * @return the list, or a message if nobody is waiting
     */
    static String waitingText(LineSnapshot snapshot) {
        List<LineEntry> waiting = snapshot.getWaiting();
        if (waiting.isEmpty()) {
            return "No one is waiting.";
        }
        StringBuilder text = new StringBuilder();
        for (LineEntry entry : waiting) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(entry.getPosition()).append(". ")
                .append(entry.getName()).append(" (")
                .append(StudentView.estimateText(entry)).append(")");
        }
        return text.toString();
    }


    /**
     * Returns the line of totals at the bottom of the board.
     *
     * @param snapshot
     *            the line
     * @return the waiting count, helped count, and average wait
     */
    static String statsText(LineSnapshot snapshot) {
        return String.format("Waiting: %d    Helped: %d    Average wait: "
            + "%.1f min", snapshot.getWaiting().size(),
            snapshot.getHelpedCount(), snapshot.getAverageWaitMinutes());
    }


    /**
     * Returns the "now helping" text being shown. Call on the event
     * thread.
     *
     * @return the text
     */
    String shownHelping() {
        return helpingArea.getText();
    }


    /**
     * Returns the waiting list being shown. Call on the event thread.
     *
     * @return the list text
     */
    String shownWaiting() {
        return waitingArea.getText();
    }


    /**
     * Returns the totals being shown. Call on the event thread.
     *
     * @return the totals text
     */
    String shownStats() {
        return statsLabel.getText();
    }


    /**
     * Returns the notice being shown. Call on the event thread.
     *
     * @return the notice
     */
    String shownNotice() {
        return footerArea.getText();
    }


    /**
     * Makes a read-only text area. Text areas never render HTML, so a
     * name like "&lt;html&gt;..." always shows as plain text.
     *
     * @param style
     *            the font style
     * @param size
     *            the font size
     * @return the text area
     */
    private static JTextArea textArea(int style, int size) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setFont(new Font(Font.SANS_SERIF, style, size));
        return area;
    }
}
