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

import java.awt.Dimension;
import java.awt.Font;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import nextup.controller.ActionResult;
import nextup.controller.LineController;

/**
 * The student side of the window: join the line with a name and question,
 * or leave it with a ticket number. Every button sends its action to the
 * controller and shows the result; the board shows the line itself.
 *
 * It keeps no copy of the line: the only state here is what the student is
 * typing.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public final class StudentPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient LineController controller;
    private final JTextField nameField;
    private final JTextField questionField;
    private final JTextField ticketField;
    private final JButton joinButton;
    private final JButton leaveButton;
    private final JLabel status;

    /**
     * Builds the student panel.
     *
     * @param controller
     *            where every action goes
     */
    public StudentPanel(LineController controller) {
        this.controller = controller;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(Theme.card().getBorder());

        nameField = Theme.field(20);
        questionField = Theme.field(20);
        ticketField = Theme.field(6);
        joinButton = Theme.button("Join the line", true);
        leaveButton = Theme.button("Leave the line", false);
        status = Theme.label(" ", Font.PLAIN, 14, Theme.MUTED);

        add(Theme.label("Students", Font.BOLD, 22, Theme.TEXT));
        add(Box.createVerticalStrut(12));
        add(Theme.heading("YOUR NAME"));
        add(limitHeight(nameField));
        add(Box.createVerticalStrut(8));
        add(Theme.heading("YOUR QUESTION"));
        add(limitHeight(questionField));
        add(Box.createVerticalStrut(10));
        add(joinButton);
        add(Box.createVerticalStrut(18));
        add(Theme.heading("YOUR TICKET NUMBER"));
        add(limitHeight(ticketField));
        add(Box.createVerticalStrut(10));
        add(leaveButton);
        add(Box.createVerticalStrut(12));
        add(status);

        joinButton.addActionListener(e -> join());
        questionField.addActionListener(e -> join());
        nameField.addActionListener(e -> questionField.requestFocusInWindow());
        leaveButton.addActionListener(e -> leave());
        ticketField.addActionListener(e -> leave());
    }


    /**
     * Joins the line with what the student typed. On success the fields
     * are cleared for the next student, and the message shows the ticket.
     */
    void join() {
        ActionResult result = controller.join(nameField.getText(),
            questionField.getText());
        Theme.show(status, result);
        if (result.isOk()) {
            nameField.setText("");
            questionField.setText("");
            nameField.requestFocusInWindow();
        }
    }


    /**
     * Leaves the line with the ticket the student typed.
     */
    void leave() {
        ActionResult result = controller.leave(ticketField.getText());
        Theme.show(status, result);
        if (result.isOk()) {
            ticketField.setText("");
        }
    }


    /**
     * Returns the name field, for tests.
     *
     * @return the field
     */
    JTextField nameField() {
        return nameField;
    }


    /**
     * Returns the question field, for tests.
     *
     * @return the field
     */
    JTextField questionField() {
        return questionField;
    }


    /**
     * Returns the ticket field, for tests.
     *
     * @return the field
     */
    JTextField ticketField() {
        return ticketField;
    }


    /**
     * Returns the join button, for tests.
     *
     * @return the button
     */
    JButton joinButton() {
        return joinButton;
    }


    /**
     * Returns the leave button, for tests.
     *
     * @return the button
     */
    JButton leaveButton() {
        return leaveButton;
    }


    /**
     * Returns the message being shown, for tests.
     *
     * @return the status text
     */
    String statusText() {
        return status.getText();
    }


    /**
     * Stops a field from stretching taller in a BoxLayout.
     *
     * @param field
     *            the field
     * @return the same field
     */
    private static JTextField limitHeight(JTextField field) {
        Dimension size = field.getPreferredSize();
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, size.height));
        return field;
    }
}
