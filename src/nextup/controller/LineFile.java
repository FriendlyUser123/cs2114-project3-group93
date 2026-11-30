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

package nextup.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Random;
import java.util.function.Consumer;
import nextup.model.LineObserver;
import nextup.model.LineSnapshot;
import nextup.model.OfficeHoursLine;
import nextup.model.TimeSource;

/**
 * Saves the line to a text file after every change and restores it when
 * the app starts, so nobody loses their spot if the program closes (our
 * "save and restore" stretch goal).
 *
 * It is an observer of the line, like the views, so the model does not know
 * it exists. A missing, damaged, or unreadable file never stops the app: it
 * starts a new line and says why. A damaged file is kept with ".bad" added
 * to its name so nothing is silently lost.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public class LineFile implements LineObserver {

    /** The save file's name, in the folder the app runs from. */
    public static final String DEFAULT_NAME = "nextup-line.txt";

    private final Path path;
    private OfficeHoursLine line;
    private String loadMessage;
    private String saveError;
    private Consumer<String> problemListener;

    /**
     * Creates a save file manager.
     *
     * @param path
     *            where the line is saved
     */
    public LineFile(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Path must not be null.");
        }
        this.path = path;
        loadMessage = "";
        saveError = null;
        problemListener = null;
    }


    /**
     * Restores the saved line, or starts a new one, then saves after every
     * change from now on.
     *
     * @param clock
     *            the clock for the line
     * @param random
     *            where the line gets ticket numbers
     * @return the line (never null)
     */
    public OfficeHoursLine load(TimeSource clock, Random random) {
        line = null;
        if (!Files.exists(path)) {
            loadMessage = "Started a new line.";
        }
        else {
            try {
                String text = new String(Files.readAllBytes(path),
                    StandardCharsets.UTF_8);
                OfficeHoursLine saved = OfficeHoursLine.fromSaveText(text,
                    clock, random);
                if (saved.getSnapshot().isClosed()) {
                    loadMessage = "The last session was closed, so a new "
                        + "line was started.";
                }
                else {
                    line = saved;
                    loadMessage = "Restored the line: "
                        + saved.getSnapshot().getWaiting().size()
                        + " waiting.";
                }
            }
            catch (IllegalArgumentException e) {
                String reason = e.getMessage().replaceAll("\\.$", "");
                loadMessage = "The save file was damaged (" + reason
                    + "), so a new line was started. " + keepBadCopy();
            }
            catch (IOException e) {
                loadMessage = "The save file could not be read, so a new "
                    + "line was started.";
            }
        }
        if (line == null) {
            line = new OfficeHoursLine(clock, random);
        }
        line.addObserver(this); // saves right away, then on every change
        return line;
    }


    /**
     * Returns what happened when the line was loaded.
     *
     * @return a sentence for the user
     */
    public String getLoadMessage() {
        return loadMessage;
    }


    /**
     * Returns why the last save failed.
     *
     * @return the reason, or null if the last save worked
     */
    public String getSaveError() {
        return saveError;
    }


    /**
     * Sets who to tell when a save fails, such as the window's notice
     * area.
     *
     * @param listener
     *            receives a sentence for the user
     */
    public void setProblemListener(Consumer<String> listener) {
        problemListener = listener;
    }


    /**
     * Saves the line. Called by the line after every change.
     *
     * @param snapshot
     *            not used: the save needs tickets and exact times, which
     *            snapshots leave out on purpose
     */
    @Override
    public void update(LineSnapshot snapshot) {
        if (line == null) {
            return;
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.write(temp, line.toSaveText().getBytes(
                StandardCharsets.UTF_8));
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            saveError = null;
        }
        catch (IOException e) {
            saveError = "The line could not be saved, so it will not be "
                + "restored if the app closes.";
            if (problemListener != null) {
                problemListener.accept(saveError);
            }
        }
    }


    /**
     * Keeps a damaged save file under a new name.
     *
     * @return a sentence saying where it went
     */
    private String keepBadCopy() {
        Path bad = path.resolveSibling(path.getFileName() + ".bad");
        try {
            Files.move(path, bad, StandardCopyOption.REPLACE_EXISTING);
            return "The old file was kept as " + bad.getFileName() + ".";
        }
        catch (IOException e) {
            return "The old file could not be moved.";
        }
    }
}
