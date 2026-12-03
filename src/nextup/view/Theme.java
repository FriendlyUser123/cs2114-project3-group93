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

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.Border;
import nextup.controller.ActionResult;

/**
 * The colors, fonts, and small builders every window part shares, so the
 * student panel, TA panel, and board look like one app. Only styling lives
 * here: no state and no line logic.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
final class Theme {

    /** The window background. */
    static final Color BACKGROUND = new Color(0x14, 0x1B, 0x2D);
    /** The background of cards and lists. */
    static final Color PANEL = new Color(0x1F, 0x29, 0x42);
    /** The background of text fields and desk boxes. */
    static final Color FIELD = new Color(0x2A, 0x36, 0x55);
    /** The background of quiet (secondary) buttons. */
    static final Color QUIET = new Color(0x3A, 0x4A, 0x70);
    /** Main text. */
    static final Color TEXT = new Color(0xF4, 0xF1, 0xEA);
    /** Labels and secondary text. */
    static final Color MUTED = new Color(0xA9, 0xB3, 0xC7);
    /** Headlines and the main buttons (the Hokie orange family). */
    static final Color ACCENT = new Color(0xFF, 0x9E, 0x45);
    /** Text for messages that worked. */
    static final Color GOOD = new Color(0x7F, 0xD8, 0x9B);
    /** Text for messages that were refused. */
    static final Color BAD = new Color(0xFF, 0x8A, 0x80);

    /**
     * No instances: only static helpers.
     */
    private Theme() {
        // nothing
    }


    /**
     * Makes a label. HTML is turned off because student names and
     * messages go into labels, and Swing would otherwise render a name like
     * "&lt;html&gt;..." as markup.
     *
     * @param text
     *            the text
     * @param style
     *            Font.PLAIN or Font.BOLD
     * @param size
     *            the font size
     * @param color
     *            the text color
     * @return the label
     */
    static JLabel label(String text, int style, int size, Color color) {
        JLabel made = new JLabel(text);
        made.putClientProperty("html.disable", Boolean.TRUE);
        made.setFont(new Font(Font.SANS_SERIF, style, size));
        made.setForeground(color);
        made.setAlignmentX(Component.LEFT_ALIGNMENT);
        return made;
    }


    /**
     * Makes a small heading in capitals, like "NOW HELPING".
     *
     * @param text
     *            the heading
     * @return the label
     */
    static JLabel heading(String text) {
        return label(text, Font.BOLD, 13, MUTED);
    }


    /**
     * Makes a flat button.
     *
     * @param text
     *            the button's text
     * @param primary
     *            true for the orange main action, false for a quiet one
     * @return the button
     */
    static JButton button(String text, boolean primary) {
        JButton made = new JButton(text);
        made.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        made.setBackground(primary ? ACCENT : QUIET);
        made.setForeground(primary ? BACKGROUND : TEXT);
        made.setOpaque(true);
        made.setBorderPainted(false);
        made.setFocusPainted(false);
        made.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        // A turned-off button turns dark, so only the buttons that
        // work right now stand out.
        made.addPropertyChangeListener("enabled",
            e -> made.setBackground(!made.isEnabled() ? BACKGROUND
                : primary ? ACCENT : QUIET));
        return made;
    }


    /**
     * Makes a text field.
     *
     * @param columns
     *            its width in characters
     * @return the field
     */
    static JTextField field(int columns) {
        return style(new JTextField(columns));
    }


    /**
     * Makes a field whose characters are hidden, for the TA PIN.
     *
     * @return the field
     */
    static JPasswordField pinField() {
        return style(new JPasswordField(8));
    }


    /**
     * Makes a card: a padded panel with the card background.
     *
     * @return the panel
     */
    static JPanel card() {
        JPanel made = new JPanel();
        made.setBackground(PANEL);
        made.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        made.setAlignmentX(Component.LEFT_ALIGNMENT);
        return made;
    }


    /**
     * Shows an action's result in a status label, green if it worked and
     * red if it was refused.
     *
     * @param status
     *            the label
     * @param result
     *            the result
     */
    static void show(JLabel status, ActionResult result) {
        status.setForeground(result.isOk() ? GOOD : BAD);
        status.setText(result.getMessage());
    }


    /**
     * Applies the field colors and font.
     *
     * @param <F>
     *            the kind of field
     * @param field
     *            the field
     * @return the same field
     */
    private static <F extends JTextField> F style(F field) {
        Border line = BorderFactory.createLineBorder(MUTED.darker());
        field.setBorder(BorderFactory.createCompoundBorder(line,
            BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        field.setBackground(FIELD);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }
}
