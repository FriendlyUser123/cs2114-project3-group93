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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import nextup.model.FakeTimeSource;
import nextup.model.OfficeHoursLine;

/**
 * Tests LineFile: the line is saved after every change, restored at
 * startup, and a missing, damaged, or unreadable file never stops the app.
 * Every test uses its own temporary folder.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public class LineFileTest extends student.TestCase {

    private Path folder;
    private Path path;
    private FakeTimeSource clock;

    /**
     * Creates an empty temporary folder.
     *
     * @throws IOException
     *             if the folder can't be created
     */
    public void setUp() throws IOException {
        folder = Files.createTempDirectory("nextup-test");
        path = folder.resolve(LineFile.DEFAULT_NAME);
        clock = new FakeTimeSource();
    }


    /**
     * Deletes the temporary folder and everything in it.
     *
     * @throws IOException
     *             if a file can't be deleted
     */
    public void tearDown() throws IOException {
        deleteAll(folder);
    }


    /**
     * Deletes a file or folder and everything inside it.
     *
     * @param target
     *            what to delete
     * @throws IOException
     *             if something can't be deleted
     */
    private static void deleteAll(Path target) throws IOException {
        if (Files.isDirectory(target)) {
            for (Path child : Files.list(target).toArray(Path[]::new)) {
                deleteAll(child);
            }
        }
        Files.deleteIfExists(target);
    }


    /**
     * Loads the line from a new LineFile at path.
     *
     * @param file
     *            the LineFile
     * @return the line
     */
    private OfficeHoursLine load(LineFile file) {
        return file.load(clock, new Random(3));
    }


    /**
     * With no save file, a new line starts and is saved right away.
     */
    public void testNoFileStartsNewLine() {
        LineFile file = new LineFile(path);
        OfficeHoursLine line = load(file);
        assertEquals("Started a new line.", file.getLoadMessage());
        assertEquals(0, line.getSnapshot().getWaiting().size());
        assertTrue(Files.exists(path));
        assertNull(file.getSaveError());
    }


    /**
     * Every change is saved, and a second start restores the line.
     *
     * @throws IOException
     *             if the file can't be read
     */
    public void testSaveAndRestore() throws IOException {
        OfficeHoursLine line = load(new LineFile(path));
        line.join("Ana", "Q");
        line.join("Ben", "Q");
        String saved = new String(Files.readAllBytes(path),
            StandardCharsets.UTF_8);
        assertTrue(saved.contains("Ben"));

        LineFile again = new LineFile(path);
        OfficeHoursLine restored = load(again);
        assertEquals("Restored the line: 2 waiting.", again.getLoadMessage());
        assertEquals("Ana", restored.getSnapshot().getWaiting().get(0)
            .getName());
    }


    /**
     * A closed session is not restored: the next start gets a new line.
     */
    public void testClosedSessionStartsNewLine() {
        OfficeHoursLine line = load(new LineFile(path));
        line.join("Ana", "Q");
        line.callNext();
        line.finishCurrent();
        line.closeLine();

        LineFile again = new LineFile(path);
        OfficeHoursLine fresh = load(again);
        assertTrue(again.getLoadMessage().contains("last session was closed"));
        assertFalse(fresh.getSnapshot().isClosed());
        assertEquals(0, fresh.getSnapshot().getHelpedCount());
    }


    /**
     * Bad input: a damaged file is kept as ".bad" and a new line starts.
     *
     * @throws IOException
     *             if a file can't be written or read
     */
    public void testDamagedFileKept() throws IOException {
        Files.write(path, "not a save\n".getBytes(StandardCharsets.UTF_8));
        LineFile file = new LineFile(path);
        OfficeHoursLine line = load(file);
        assertTrue(file.getLoadMessage().contains("damaged"));
        assertTrue(file.getLoadMessage().contains(".bad"));
        assertEquals(0, line.getSnapshot().getWaiting().size());
        Path bad = folder.resolve(LineFile.DEFAULT_NAME + ".bad");
        assertEquals("not a save\n", new String(Files.readAllBytes(bad),
            StandardCharsets.UTF_8));
    }


    /**
     * Bad input: a save "file" that is really a folder can't be read or
     * written. The app still starts, and the listener hears about the
     * failed save.
     *
     * @throws IOException
     *             if the test folder can't be made
     */
    public void testUnreadableAndUnwritable() throws IOException {
        Files.createDirectories(path.resolve("inside"));
        LineFile file = new LineFile(path);
        String[] heard = new String[1];
        file.setProblemListener(message -> heard[0] = message);
        OfficeHoursLine line = load(file);
        assertTrue(file.getLoadMessage().contains("could not be read"));
        assertNotNull(file.getSaveError());
        assertNotNull(heard[0]);
        line.join("Ana", "Q");
        assertEquals(1, line.getSnapshot().getWaiting().size());
    }


    /**
     * Bad input: a null path is refused.
     */
    public void testNullPath() {
        Exception thrown = null;
        try {
            new LineFile(null);
        }
        catch (IllegalArgumentException e) {
            thrown = e;
        }
        assertNotNull(thrown);
    }
}
