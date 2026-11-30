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

import java.awt.GraphicsEnvironment;
import java.nio.file.Paths;
import java.util.Random;
import javax.swing.SwingUtilities;
import nextup.model.LineObserver;
import nextup.model.OfficeHoursLine;
import nextup.view.MainWindow;

/**
 * The program's entry point: the Next Up window. It restores the saved
 * line (or starts a new one), creates the controller and window, and
 * connects the window's views to the line as observers. No logic of its
 * own.
 *
 * Run it in Eclipse: right-click Runner.java, Run As, Java Application.
 * The terminal version is ConsoleRunner.
 *
 * @author Aditya Banerjee (adityab7)
 * @version 2026.11.30
 */
public class Runner {

    /**
     * Private: nobody makes a Runner.
     */
    private Runner() {
        // only main() is used
    }


    /**
     * Builds and opens the window. Swing objects must be created on
     * Swing's event thread, so everything happens inside invokeLater.
     *
     * @param args
     *            not used
     */
    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Next Up needs a screen. For the terminal "
                + "version, run nextup.controller.ConsoleRunner.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            LineFile file = new LineFile(Paths.get(LineFile.DEFAULT_NAME));
            OfficeHoursLine line = file.load(System::currentTimeMillis,
                new Random());
            LineController controller = new LineController(line);
            MainWindow window = new MainWindow(controller,
                OfficeHoursLine.DESKS);
            for (LineObserver observer : window.getObservers()) {
                line.addObserver(observer);
            }
            file.setProblemListener(window::showNotice);
            window.showNotice(file.getLoadMessage());
            window.setVisible(true);
        });
    }
}
