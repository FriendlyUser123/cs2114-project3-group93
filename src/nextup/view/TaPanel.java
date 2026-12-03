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

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import nextup.controller.ActionResult;
import nextup.controller.LineController;
import nextup.model.LineEntry;
import nextup.model.LineObserver;
import nextup.model.LineSnapshot;

/**
 * The TA side of the window. It moves through three cards: choose a PIN
 * (first run only), log in, then one box per TA desk with Call next,
 * Finish, and Put back, plus Close line and Log out.
 *
 * It is a LineObserver: each new snapshot updates who each desk is helping
 * and turns buttons on or off (Finish only when that desk is busy, Call
 * next only when someone is waiting). It keeps no copy of the line.
 *
 * Every Swing call happens on the event thread: button clicks run there,
 * and so do the model's updates that the clicks cause.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.12.02
 */
public final class TaPanel extends JPanel implements LineObserver {

    private static final long serialVersionUID = 1L;
    private static final String PIN_CARD = "pin";
    private static final String LOGIN_CARD = "login";
    private static final String DESK_CARD = "desks";
    private static final String NEW_LINE_CARD = "new line";
    private static final String CLOSE_TEXT = "Close the line";
    private static final String CONFIRM_TEXT = "Click again to close";

    private final transient LineController controller;
    private final CardLayout cards;
    private final JPanel cardPanel;
    private final JPasswordField newPinField;
    private final JPasswordField loginPinField;
    private final JPasswordField newLinePinField;
    private final JLabel[] deskLabels;
    private final JButton[] callButtons;
    private final JButton[] finishButtons;
    private final JButton[] putBackButtons;
    private final JButton closeButton;
    private final JButton logoutButton;
    private final JLabel status;
    private String shownCard;

    /**
     * Builds the TA panel.
     *
     * @param controller
     *            where every action goes
     * @param desks
     *            how many TA desks the line has
     */
    public TaPanel(LineController controller, int desks) {
        this.controller = controller;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(Theme.card().getBorder());

        newPinField = Theme.pinField();
        loginPinField = Theme.pinField();
        newLinePinField = Theme.pinField();
        deskLabels = new JLabel[desks];
        callButtons = new JButton[desks];
        finishButtons = new JButton[desks];
        putBackButtons = new JButton[desks];
        closeButton = Theme.button(CLOSE_TEXT, false);
        logoutButton = Theme.button("Log out", false);
        status = Theme.label(" ", Font.PLAIN, 14, Theme.MUTED);

        cards = new CardLayout();
        cardPanel = new JPanel(cards);
        cardPanel.setOpaque(false);
        cardPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardPanel.add(pinCard(), PIN_CARD);
        cardPanel.add(loginCard(), LOGIN_CARD);
        cardPanel.add(deskCard(desks), DESK_CARD);
        cardPanel.add(newLineCard(), NEW_LINE_CARD);

        add(Theme.label("TA desk", Font.BOLD, 22, Theme.TEXT));
        add(Box.createVerticalStrut(12));
        add(cardPanel);
        add(Box.createVerticalStrut(10));
        add(status);

        showCard(controller.hasTaPin() ? LOGIN_CARD : PIN_CARD);
    }


    /**
     * Updates the desks and buttons from a new snapshot.
     *
     * @param snapshot
     *            the new line
     */
    @Override
    public void update(LineSnapshot snapshot) {
        boolean open = !snapshot.isClosed();
        boolean someoneWaiting = !snapshot.getWaiting().isEmpty();
        for (int i = 0; i < deskLabels.length; i++) {
            LineEntry current = i < snapshot.getDeskCount()
                ? snapshot.getHelping(i + 1)
                : null;
            deskLabels[i].setText(deskText(current));
            callButtons[i].setEnabled(open && current == null
                && someoneWaiting);
            finishButtons[i].setEnabled(current != null);
            putBackButtons[i].setEnabled(current != null);
        }
        closeButton.setEnabled(open);
        if (!open && DESK_CARD.equals(shownCard)) {
            // Closing logs the TA out, so the desks give way to the form
            // that starts the next session.
            showCard(NEW_LINE_CARD);
        }
        if (!open) {
            status.setForeground(Theme.MUTED);
            status.setText(String.format("The line is closed. Helped %d, "
                + "average wait %.1f min.", snapshot.getHelpedCount(),
                snapshot.getAverageWaitMinutes()));
        }
    }


    /**
     * Returns the text for one desk.
     *
     * @param current
     *            the student at the desk, or null if it is free
     * @return "Ana - Recursion?" or "Free"
     */
    static String deskText(LineEntry current) {
        if (current == null) {
            return "Free";
        }
        return current.getName() + " - " + current.getQuestion();
    }


    /**
     * Sets the TA PIN the first time the app runs.
     */
    void setPin() {
        ActionResult result = controller.setTaPin(
            new String(newPinField.getPassword()));
        newPinField.setText("");
        Theme.show(status, result);
        if (result.isOk()) {
            showCard(LOGIN_CARD);
        }
    }


    /**
     * Logs in with the PIN typed.
     */
    void login() {
        ActionResult result = controller.taLogin(
            new String(loginPinField.getPassword()));
        loginPinField.setText("");
        Theme.show(status, result);
        if (result.isOk()) {
            showCard(DESK_CARD);
        }
    }


    /**
     * Logs out and goes back to the login card.
     */
    void logout() {
        controller.taLogout();
        disarmClose();
        showCard(LOGIN_CARD);
        Theme.show(status, ActionResult.ok("Logged out."));
    }


    /**
     * Calls the next student to a desk.
     *
     * @param desk
     *            the desk, 1-based
     */
    void callNext(int desk) {
        disarmClose();
        Theme.show(status, controller.callNext(desk));
    }


    /**
     * Finishes with the student at a desk.
     *
     * @param desk
     *            the desk, 1-based
     */
    void finish(int desk) {
        disarmClose();
        Theme.show(status, controller.finishCurrent(desk));
    }


    /**
     * Puts the student at a desk back at the front of the line.
     *
     * @param desk
     *            the desk, 1-based
     */
    void putBack(int desk) {
        disarmClose();
        Theme.show(status, controller.putBack(desk));
    }


    /**
     * Closes the line on the second click, so one slip can't end office
     * hours.
     */
    void closeLine() {
        if (!CONFIRM_TEXT.equals(closeButton.getText())) {
            closeButton.setText(CONFIRM_TEXT);
            Theme.show(status, ActionResult.ok(
                "Click again to close the line for everyone."));
            return;
        }
        disarmClose();
        ActionResult result = controller.closeLine();
        if (!result.isOk()) {
            Theme.show(status, result);
        }
    }


    /**
     * Starts a new, empty line after this one was closed, if the PIN typed
     * is right. The TA then logs in again to run it.
     */
    void startNewLine() {
        ActionResult result = controller.startNewLine(
            new String(newLinePinField.getPassword()));
        newLinePinField.setText("");
        Theme.show(status, result);
        if (result.isOk()) {
            showCard(LOGIN_CARD);
        }
    }


    /**
     * Returns the card being shown: "pin", "login", "desks", or
     * "new line". For tests.
     *
     * @return the card's name
     */
    String shownCard() {
        return shownCard;
    }


    /**
     * Returns the field for choosing a PIN, for tests.
     *
     * @return the field
     */
    JPasswordField newPinField() {
        return newPinField;
    }


    /**
     * Returns the PIN field on the new-line card, for tests.
     *
     * @return the field
     */
    JPasswordField newLinePinField() {
        return newLinePinField;
    }


    /**
     * Returns the login PIN field, for tests.
     *
     * @return the field
     */
    JPasswordField loginPinField() {
        return loginPinField;
    }


    /**
     * Returns a desk's text, for tests.
     *
     * @param desk
     *            the desk, 1-based
     * @return the text being shown
     */
    String deskShown(int desk) {
        return deskLabels[desk - 1].getText();
    }


    /**
     * Returns a desk's Call next button, for tests.
     *
     * @param desk
     *            the desk, 1-based
     * @return the button
     */
    JButton callButton(int desk) {
        return callButtons[desk - 1];
    }


    /**
     * Returns a desk's Finish button, for tests.
     *
     * @param desk
     *            the desk, 1-based
     * @return the button
     */
    JButton finishButton(int desk) {
        return finishButtons[desk - 1];
    }


    /**
     * Returns the Close button, for tests.
     *
     * @return the button
     */
    JButton closeButton() {
        return closeButton;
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
     * Builds the card for choosing a PIN.
     *
     * @return the card
     */
    private JPanel pinCard() {
        JButton set = Theme.button("Set PIN", true);
        set.addActionListener(e -> setPin());
        newPinField.addActionListener(e -> setPin());
        return formCard("Choose a TA PIN (4 to 8 digits)", newPinField, set);
    }


    /**
     * Builds the card shown after the line closes: the TA PIN and a
     * button that starts the next session.
     *
     * @return the card
     */
    private JPanel newLineCard() {
        JButton start = Theme.button("Start a new line", true);
        start.addActionListener(e -> startNewLine());
        newLinePinField.addActionListener(e -> startNewLine());
        return formCard("Start a new line: TA PIN", newLinePinField, start);
    }


    /**
     * Builds the login card.
     *
     * @return the card
     */
    private JPanel loginCard() {
        JButton login = Theme.button("Log in", true);
        login.addActionListener(e -> login());
        loginPinField.addActionListener(e -> login());
        return formCard("TA PIN", loginPinField, login);
    }


    /**
     * Builds a small form: a heading, a PIN field, and a button.
     *
     * @param title
     *            the heading
     * @param field
     *            the PIN field
     * @param button
     *            the button
     * @return the card
     */
    private static JPanel formCard(
        String title,
        JPasswordField field,
        JButton button) {
        JPanel card = new JPanel();
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Theme.heading(title.toUpperCase()));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            field.getPreferredSize().height));
        card.add(field);
        card.add(Box.createVerticalStrut(10));
        card.add(button);
        return card;
    }


    /**
     * Builds the card with one box per desk and the line's buttons.
     *
     * @param desks
     *            how many desks
     * @return the card
     */
    private JPanel deskCard(int desks) {
        JPanel card = new JPanel();
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        for (int i = 0; i < desks; i++) {
            card.add(deskBox(i));
            card.add(Box.createVerticalStrut(10));
        }
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(closeButton);
        row.add(Box.createHorizontalStrut(8));
        row.add(logoutButton);
        card.add(row);
        closeButton.addActionListener(e -> closeLine());
        logoutButton.addActionListener(e -> logout());
        return card;
    }


    /**
     * Builds the box for one desk.
     *
     * @param i
     *            the desk's index, 0-based
     * @return the box
     */
    private JPanel deskBox(int i) {
        int desk = i + 1;
        deskLabels[i] = Theme.label("Free", Font.BOLD, 16, Theme.ACCENT);
        callButtons[i] = Theme.button("Call next", true);
        finishButtons[i] = Theme.button("Finish", false);
        putBackButtons[i] = Theme.button("Put back", false);
        callButtons[i].addActionListener(e -> callNext(desk));
        finishButtons[i].addActionListener(e -> finish(desk));
        putBackButtons[i].addActionListener(e -> putBack(desk));

        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(callButtons[i]);
        buttons.add(finishButtons[i]);
        buttons.add(putBackButtons[i]);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(Theme.FIELD);
        box.setBorder(Theme.card().getBorder());
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(Theme.heading("DESK " + desk));
        box.add(deskLabels[i]);
        box.add(Box.createVerticalStrut(8));
        box.add(buttons);
        return box;
    }


    /**
     * Shows a card.
     *
     * @param name
     *            the card's name
     */
    private void showCard(String name) {
        cards.show(cardPanel, name);
        shownCard = name;
    }


    /**
     * Puts the Close button back to its first-click state.
     */
    private void disarmClose() {
        closeButton.setText(CLOSE_TEXT);
    }
}
