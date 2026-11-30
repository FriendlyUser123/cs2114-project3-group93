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
// (Anthropic) to write this class for our Deliverable 5 build. After using
// this tool, I reviewed and edited the content as needed to ensure its
// accuracy and take full responsibility for the content in relation to
// grading. I understand that I am responsible for being able to complete this
// work without the use of assistance.

package nextup.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import nextup.controller.LineController;
import nextup.model.LineObserver;
import nextup.model.LineSnapshot;

/**
 * The Next Up window: the student panel and TA panel on the left, the
 * live board on the right. It only arranges the three views; each one talks
 * to the controller on its own.
 *
 * A timer asks the controller for a fresh snapshot every 20 seconds, so the
 * minutes waited keep counting up even when no one clicks anything.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public final class MainWindow extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int REFRESH_MILLIS = 20000;

    private final TaPanel taPanel;
    private final transient BoardView board;

    /**
     * Builds the window. Call setVisible(true) to show it.
     *
     * @param controller
     *            where every action goes
     * @param desks
     *            how many TA desks the line has
     */
    public MainWindow(LineController controller, int desks) {
        super("Next Up · Office Hours");
        StudentPanel studentPanel = new StudentPanel(controller);
        taPanel = new TaPanel(controller, desks);
        board = new BoardView();

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(Theme.BACKGROUND);
        left.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 0));
        left.setPreferredSize(new Dimension(440, 0));
        left.add(studentPanel);
        left.add(Box.createVerticalStrut(16));
        left.add(taPanel);
        left.add(Box.createVerticalGlue());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(left, BorderLayout.WEST);
        root.add(board.getComponent(), BorderLayout.CENTER);
        setContentPane(root);

        // Closing the window disposes it; with no windows and the timer
        // stopped, Java exits on its own. (The line was already saved after
        // its last change.)
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);

        Timer refresh = new Timer(REFRESH_MILLIS, e -> {
            LineSnapshot snapshot = controller.refreshSnapshot();
            board.update(snapshot);
            taPanel.update(snapshot);
        });
        refresh.start();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                refresh.stop();
            }
        });
    }


    /**
     * Returns the parts of the window that must observe the line.
     *
     * @return the TA panel and the board
     */
    public List<LineObserver> getObservers() {
        return Arrays.asList(taPanel, board);
    }


    /**
     * Shows a notice at the bottom of the board.
     *
     * @param notice
     *            the sentence to show
     */
    public void showNotice(String notice) {
        board.showNotice(notice);
    }
}
