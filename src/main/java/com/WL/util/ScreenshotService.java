package com.WL.util;

import org.sikuli.script.Region;
import org.sikuli.script.Screen;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Service for taking screenshots with percentage-based region selection.
 */
public class ScreenshotService {

    private Screen screen;
    private String outputDirectory;
    private static final String DEFAULT_OUTPUT_DIR = "screenshots";

    /**
     * Default constructor that initializes with a new Screen instance.
     */
    public ScreenshotService() {
	this.screen = new Screen();
	this.outputDirectory = DEFAULT_OUTPUT_DIR;
	createOutputDirectory();
    }

    /**
     * Constructor that accepts a custom Screen instance.
     * 
     * @param screen The Screen instance to use
     */
    public ScreenshotService(Screen screen) {
	this.screen = screen;
	this.outputDirectory = DEFAULT_OUTPUT_DIR;
	createOutputDirectory();
    }

    /**
     * Constructor that accepts a custom output directory.
     * 
     * @param outputDirectory The directory to save screenshots
     */
    public ScreenshotService(String outputDirectory) {
	this.screen = new Screen();
	this.outputDirectory = outputDirectory;
	createOutputDirectory();
    }

    /**
     * Constructor that accepts both Screen and output directory.
     * 
     * @param screen          The Screen instance to use
     * @param outputDirectory The directory to save screenshots
     */
    public ScreenshotService(Screen screen, String outputDirectory) {
	this.screen = screen;
	this.outputDirectory = outputDirectory;
	createOutputDirectory();
    }

    /**
     * Takes a screenshot of the entire screen.
     * 
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeScreenshot() throws IOException {
	return takeScreenshot(generateFileName());
    }

    /**
     * Takes a screenshot of the entire screen with a custom filename.
     * 
     * @param fileName The name of the file (without extension)
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeScreenshot(String fileName) throws IOException {
	return takeScreenshot(fileName, 0, 0, 100, 100);
    }

    /**
     * Takes a screenshot of a region defined by percentage coordinates.
     * 
     * @param startXPercent Starting X position as percentage (0-100)
     * @param startYPercent Starting Y position as percentage (0-100)
     * @param widthPercent  Width as percentage (0-100)
     * @param heightPercent Height as percentage (0-100)
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeScreenshot(double startXPercent, double startYPercent, double widthPercent, double heightPercent)
	    throws IOException {
	return takeScreenshot(generateFileName(), startXPercent, startYPercent, widthPercent, heightPercent);
    }

    /**
     * Takes a screenshot of a region defined by percentage coordinates with a
     * custom filename.
     * 
     * @param fileName      The name of the file (without extension)
     * @param startXPercent Starting X position as percentage (0-100)
     * @param startYPercent Starting Y position as percentage (0-100)
     * @param widthPercent  Width as percentage (0-100)
     * @param heightPercent Height as percentage (0-100)
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeScreenshot(String fileName, double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent) throws IOException {
	Rectangle screenBounds = screen.getBounds();
	PopUp.showSnackbarOn(" Agent : analyzing the screen", PopUp.StatusType.WARNING);

	// Calculate actual pixel coordinates from percentages
	int startX = (int) (screenBounds.width * startXPercent / 100.0);
	int startY = (int) (screenBounds.height * startYPercent / 100.0);
	int width = (int) (screenBounds.width * widthPercent / 100.0);
	int height = (int) (screenBounds.height * heightPercent / 100.0);

	// Ensure coordinates are within screen bounds
	startX = Math.max(0, Math.min(startX, screenBounds.width - 1));
	startY = Math.max(0, Math.min(startY, screenBounds.height - 1));
	width = Math.max(1, Math.min(width, screenBounds.width - startX));
	height = Math.max(1, Math.min(height, screenBounds.height - startY));

	Rectangle captureRect = new Rectangle(startX, startY, width, height);
	Region region = new Region(captureRect.x, captureRect.y, captureRect.width, captureRect.height);

	// highlight for 1.5 seconds
	region.highlight(1.5);

	try {
	    Robot robot = new Robot();
	    BufferedImage screenshot = robot.createScreenCapture(captureRect);

	    // Ensure filename has .png extension
	    if (!fileName.toLowerCase().endsWith(".png")) {
		fileName += ".png";
	    }

	    File outputFile = new File(outputDirectory, fileName);
	    ImageIO.write(screenshot, "png", outputFile);
	    PopUp.showSnackbarOf(" Agent : analyzed", PopUp.StatusType.SUCCESS);

	    return outputFile.getAbsolutePath();
	} catch (AWTException e) {
	    throw new IOException("Error capturing screenshot: " + e.getMessage(), e);
	}
    }

    /**
     * Takes a screenshot of the center region of the screen.
     * 
     * @param widthPercent  Width as percentage (0-100)
     * @param heightPercent Height as percentage (0-100)
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeCenterScreenshot(double widthPercent, double heightPercent) throws IOException {
	double startXPercent = (100 - widthPercent) / 2.0;
	double startYPercent = (100 - heightPercent) / 2.0;
	return takeScreenshot(startXPercent, startYPercent, widthPercent, heightPercent);
    }

    /**
     * Takes a screenshot of the top-left quadrant.
     * 
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeTopLeftScreenshot() throws IOException {
	return takeScreenshot(0, 0, 50, 50);
    }

    /**
     * Takes a screenshot of the top-right quadrant.
     * 
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeTopRightScreenshot() throws IOException {
	return takeScreenshot(50, 0, 50, 50);
    }

    /**
     * Takes a screenshot of the bottom-left quadrant.
     * 
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeBottomLeftScreenshot() throws IOException {
	return takeScreenshot(0, 50, 50, 50);
    }

    /**
     * Takes a screenshot of the bottom-right quadrant.
     * 
     * @return File path of the saved screenshot
     * @throws IOException If there's an error saving the screenshot
     */
    public String takeBottomRightScreenshot() throws IOException {
	return takeScreenshot(50, 50, 50, 50);
    }

    /**
     * Generates a unique filename with timestamp.
     * 
     * @return Generated filename
     */
    private String generateFileName() {
	SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS");
	return "screenshot_" + dateFormat.format(new Date()) + ".png";
    }

    /**
     * Creates the output directory if it doesn't exist.
     */
    private void createOutputDirectory() {
	File dir = new File(outputDirectory);
	if (!dir.exists()) {
	    dir.mkdirs();
	}
    }

    /**
     * Sets the output directory for screenshots.
     * 
     * @param outputDirectory The directory to save screenshots
     */
    public void setOutputDirectory(String outputDirectory) {
	this.outputDirectory = outputDirectory;
	createOutputDirectory();
    }

    /**
     * Gets the output directory.
     * 
     * @return The output directory path
     */
    public String getOutputDirectory() {
	return outputDirectory;
    }

    /**
     * Gets the Screen instance.
     * 
     * @return The Screen instance
     */
    public Screen getScreen() {
	return screen;
    }

    /**
     * Sets a custom Screen instance.
     * 
     * @param screen The Screen instance to set
     */
    public void setScreen(Screen screen) {
	this.screen = screen;
    }
}
