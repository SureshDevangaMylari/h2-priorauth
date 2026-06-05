package com.WL.core;

import org.sikuli.script.*;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import net.sourceforge.tess4j.ITessAPI;
import net.sourceforge.tess4j.Word;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.WL.util.RootPath;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * PyAutoGUI Automation Functions Contains all screen automation functions using
 * SikuliX and Robot
 */
public class SikuliService {
    private static final Logger logger = LoggerFactory.getLogger(SikuliService.class);
    private static final int MAX_WAIT = 300; // 5 minutes
    private static final String BASE_DIR = System.getProperty("user.dir");
    private static final String IMAGE_PATH = BASE_DIR + File.separator + "src" + File.separator + "main"
	    + File.separator + "resources" + File.separator + "images" + File.separator;

    static private String resolveImagePath(String imagePath) {
	if (imagePath == null || imagePath.isEmpty()) {
	    return imagePath;
	}

	// If path is already absolute, return as-is
	String root = RootPath.BASE_DIR;
	if (!imagePath.contains("png")) {

	    imagePath = imagePath + ".png";
	}
	// Prepend the root folder - always use resources/images as base
	String resolvedPath = root + "/resources/images/" + imagePath;

	// Return the resolved path, ensuring it's a valid file path
	return resolvedPath;
    }

    private static Robot robot;
    private static Screen screen;
    private static Tesseract tesseract;
    private static boolean tesseractAvailable = false;

    static {
	try {

	    robot = new Robot();
	    screen = new Screen();
	    initializeTesseract();
	} catch (AWTException e) {
	    logger.error("Failed to initialize Robot", e);
	}
    }

    private static void initializeTesseract() {
	try {
	    tesseract = new Tesseract();
	    // Configure Tesseract path for Windows
	    String[] tesseractPaths = { "C:\\Program Files\\Tesseract-OCR\\tesseract.exe",
		    "C:\\Program Files (x86)\\Tesseract-OCR\\tesseract.exe" };

	    for (String path : tesseractPaths) {
		if (Files.exists(Paths.get(path))) {
		    tesseract.setDatapath(path.replace("tesseract.exe", "tessdata"));
		    tesseractAvailable = true;
		    logger.error("Tesseract initialized from: " + path);
		    break;
		}
	    }

	    if (!tesseractAvailable) {
		logger.error("Tesseract not available. Text clicking functions will not work.");
	    }
	} catch (Exception e) {
	    logger.error("Failed to initialize Tesseract: " + e.getMessage());
	    tesseractAvailable = false;
	}
    }

    /**
     * Wait for an image to appear on screen and return its center coordinates.
     */
    public static Point waitAndLocate(String imageName, int timeout) {
	String fullPath = resolveImagePath(imageName);
	logger.error("Waiting for image: {} for max {} seconds", fullPath, timeout);
	long startTime = System.currentTimeMillis();

	while ((System.currentTimeMillis() - startTime) / 1000 < timeout) {
	    try {
		Match match = screen.find(new Pattern(fullPath).similar(0.8f));
		if (match != null) {
		    Point center = new Point(match.getCenter().x, match.getCenter().y);
		    logger.error("Image found: {} at {}", fullPath, center);
		    return center;
		}
		Thread.sleep(1000);
	    } catch (Exception e) {
		logger.error("Error locating image {}: {}", imageName, e.getMessage());
	    }
	    try {
		Thread.sleep(1000);
	    } catch (InterruptedException e) {
		Thread.currentThread().interrupt();
	    }
	}

	logger.error("Timeout: Image not found -> {}", fullPath);
	return null;
    }

    public static Point waitAndLocate(String imageName) {
	return waitAndLocate(imageName, MAX_WAIT);
    }

    /**
     * Checks if the image exists on the screen.
     * 
     * @param imagePath Path of the image file
     * @return true if found, false if not
     */
    public boolean isElementDisplayed(String imagePath) {
	try {
	    String fullPath = resolveImagePath(imagePath);
	    Pattern pattern = new Pattern(fullPath).similar(0.80); // 80% match
	    if (screen.exists(pattern, 0.5) != null) { // wait up to 0.5 sec
		return true;
	    } else {
		return false;
	    }
	} catch (Exception e) {
	    System.out.println("Error checking element: " + e.getMessage());
	    return false;
	}
    }

    /**
     * Wait until an image is found on screen, then break the loop.
     */
    public static boolean waitUntilLoad(String imageName, int timeout, double confidence) {

	String fullPath = resolveImagePath(imageName);
	logger.error("Waiting until image is found: {} for max {} seconds", fullPath, timeout);
	long startTime = System.currentTimeMillis();

	while ((System.currentTimeMillis() - startTime) / 1000 < timeout) {
	    try {
		Match match = screen.find(new Pattern(fullPath).similar((float) confidence));
		if (match != null) {
		    logger.error("Image found: {} at {} - breaking loop", fullPath,
			    new Point(match.getCenter().x, match.getCenter().y));
		    return true;
		}
		Thread.sleep(1000);
	    } catch (Exception e) {
		// Image not found, continue checking
		try {
		    Thread.sleep(1000);
		} catch (InterruptedException ie) {
		    Thread.currentThread().interrupt();
		}
	    }
	}

	logger.error("Timeout: Image not found within {} seconds -> {}", timeout, fullPath);
	return false;
    }

    public static boolean waitUntilLoad(String imageName) {
	return waitUntilLoad(imageName, MAX_WAIT, 0.8);
    }

    /**
     * Click on an image when it appears on screen.
     */
    public static boolean click(String imageName, int timeout) {
	try {
	    Point pos = waitAndLocate(imageName, timeout);
	    if (pos != null) {
		robot.mouseMove(pos.getX(), pos.getY());
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Clicked on {}", imageName);
		return true;
	    } else {
		logger.error("Click failed: image not found {}", imageName);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Click action failed on {}: {}", imageName, e.getMessage());
	    return false;
	}
    }

    public static void click() {

	screen.click();
    }

    public static boolean click(String imageName) {
	return click(imageName, MAX_WAIT);
    }

    /**
     * Double-click on an image when it appears on screen.
     */
    public static boolean doubleClick(String imageName, int timeout) {
	try {
	    Point pos = waitAndLocate(imageName, timeout);
	    if (pos != null) {
		robot.mouseMove(pos.getX(), pos.getY());
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Double-clicked on {}", imageName);
		return true;
	    } else {
		logger.error("Double-click failed: image not found {}", imageName);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Double-click action failed on {}: {}", imageName, e.getMessage());
	    return false;
	}
    }

    public static boolean doubleClick(String imageName) {
	return doubleClick(imageName, MAX_WAIT);
    }

    /**
     * Press the Enter key.
     */
    public static boolean pressEnter() {
	try {
	    robot.keyPress(java.awt.event.KeyEvent.VK_ENTER);
	    robot.keyRelease(java.awt.event.KeyEvent.VK_ENTER);
	    logger.error("Pressed Enter");
	    return true;
	} catch (Exception e) {
	    logger.error("Enter key press failed: {}", e.getMessage());
	    return false;
	}
    }

    /**
     * Reads the clipboard by:
     * 1. Releasing Java's AWT clipboard ownership (Java holds a lock that
     *    prevents native apps from responding to WM_RENDERFORMAT)
     * 2. Reading via PowerShell WinForms API with -STA flag (required for
     *    clipboard access and proper Windows message pump handling)
     *
     * Call AFTER Ctrl+C has been pressed:
     * <pre>
     *   RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
     *   RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C);
     *   Thread.sleep(500);
     *   String value = SikuliService.getClipboardText();
     * </pre>
     */
    public static String getClipboardText() {
	try {
	    // Release Java's clipboard ownership so the native app can respond
	    // to WM_RENDERFORMAT when PowerShell requests the clipboard data
	    Toolkit.getDefaultToolkit().getSystemClipboard()
		    .setContents(new java.awt.datatransfer.StringSelection(""),
			    (cb, contents) -> {});
	    Thread.sleep(300);

	    String psScript = "Add-Type -AssemblyName System.Windows.Forms; "
		    + "[System.Windows.Forms.Clipboard]::GetText()";
	    Process process = new ProcessBuilder(
		    "powershell", "-NoProfile", "-NonInteractive", "-STA", "-command", psScript)
		    .redirectErrorStream(true)
		    .start();
	    String text = new String(process.getInputStream().readAllBytes()).trim();
	    process.waitFor();
	    System.out.println("Clipboard Data: " + text);
	    return text;
	} catch (Exception e) {
	    logger.error("Failed to read clipboard: {}", e.getMessage());
	    return "";
	}
    }

    /**
     * Presses Ctrl+C then reads the clipboard via PowerShell.
     */
    public static String copyAndGetClipboardText() {
	try {
	    robot.keyPress(java.awt.event.KeyEvent.VK_CONTROL);
	    robot.keyPress(java.awt.event.KeyEvent.VK_C);
	    robot.keyRelease(java.awt.event.KeyEvent.VK_C);
	    robot.keyRelease(java.awt.event.KeyEvent.VK_CONTROL);
	    Thread.sleep(500);
	    return getClipboardText();
	} catch (Exception e) {
	    logger.error("copyAndGetClipboardText failed: {}", e.getMessage());
	    return "";
	}
    }

    /**
     * Type text at the current cursor position.
     */
    public static boolean typeText(String text) {
	try {
	    screen.type(text, 0);
	    logger.error("Typed text: {}", text);
	    return true;
	} catch (Exception e) {
	    logger.error("Typing failed: {}", e.getMessage());
	    return false;
	}
    }

    public static boolean paste(String text) {
	try {
	    screen.paste(text);
	    logger.error("Typed text: {}", text);
	    return true;
	} catch (Exception e) {
	    logger.error("Typing failed: {}", e.getMessage());
	    return false;
	}
    }

    private static int getKeyCode(char c) {
	if (c >= 'a' && c <= 'z') {
	    return java.awt.event.KeyEvent.VK_A + (c - 'a');
	} else if (c >= 'A' && c <= 'Z') {
	    return java.awt.event.KeyEvent.VK_A + (c - 'A');
	} else if (c >= '0' && c <= '9') {
	    return java.awt.event.KeyEvent.VK_0 + (c - '0');
	} else if (c == ' ') {
	    return java.awt.event.KeyEvent.VK_SPACE;
	}
	return -1;
    }

    /**
     * Click on an image and then type text.
     */
    public static boolean clickType(String imageName, String text, int timeout) {
	try {
	    Point pos = waitAndLocate(imageName, timeout);
	    if (pos != null) {
		robot.mouseMove(pos.getX(), pos.getY());
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Clicked on {}", imageName);
		Thread.sleep(2000);
		typeText(text);
		logger.error("Typed {}", text);
		return true;
	    } else {
		logger.error("Click-type failed: image not found {}", imageName);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Click-type action failed on {}: {}", imageName, e.getMessage());
	    return false;
	}
    }

    public static boolean clickType(String imageName, String text) {
	return clickType(imageName, text, MAX_WAIT);
    }

    /**
     * Click at a position offset from an anchor image's center.
     */
    public static boolean anchorClick(String anchorImage, int left, int right, int top, int bottom, int timeout) {
	try {
	    Point anchorPos = waitAndLocate(anchorImage, timeout);
	    if (anchorPos != null) {
		int targetX = anchorPos.getX() + right - left;
		int targetY = anchorPos.getY() + bottom - top;

		// Validate coordinates are within screen bounds
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		targetX = Math.max(0, Math.min(targetX, screenSize.width - 1));
		targetY = Math.max(0, Math.min(targetY, screenSize.height - 1));

		logger.error("Anchor found at: ({}, {})", anchorPos.getX(), anchorPos.getY());
		logger.error("Clicking at offset position: ({}, {})", targetX, targetY);
		logger.error("Offset: right={}, left={}, bottom={}, top={}", right, left, bottom, top);

		robot.mouseMove(targetX, targetY);
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Anchor click successful at ({}, {})", targetX, targetY);
		return true;
	    } else {
		logger.error("Anchor click failed: anchor image not found {}", anchorImage);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Anchor click action failed on {}: {}", anchorImage, e.getMessage());
	    return false;
	}
    }

    public static boolean anchorClick(String anchorImage, int left, int right, int top, int bottom) {
	return anchorClick(anchorImage, left, right, top, bottom, MAX_WAIT);
    }

    /**
     * Wait for an image to appear on screen and return its Match object (for
     * getting dimensions).
     */
    private static Match waitAndLocateMatch(String imageName, int timeout) {
	String fullPath = resolveImagePath(imageName);
	logger.error("Waiting for image: {} for max {} seconds", fullPath, timeout);
	long startTime = System.currentTimeMillis();

	while ((System.currentTimeMillis() - startTime) / 1000 < timeout) {
	    try {
		Match match = screen.find(new Pattern(fullPath).similar(0.8f));
		if (match != null) {
		    logger.error("Image found: {} at ({}, {})", fullPath, match.getCenter().x, match.getCenter().y);
		    return match;
		}
		Thread.sleep(1000);
	    } catch (Exception e) {
		logger.error("Error locating image {}: {}", imageName, e.getMessage());
	    }
	    try {
		Thread.sleep(1000);
	    } catch (InterruptedException e) {
		Thread.currentThread().interrupt();
	    }
	}

	logger.error("Timeout: Image not found -> {}", fullPath);
	return null;
    }

    /**
     * Click at a position offset from an anchor image's center using
     * percentage-based offsets. First locates the image (max timeout), then clicks
     * at an offset position calculated as a percentage of the SCREEN width and
     * height (not the image size).
     * 
     * <p>
     * Examples:
     * <ul>
     * <li>anchorClickPercentage("button.png", 0, 10, 0, 0) - Clicks 10% of screen
     * width to the right</li>
     * <li>anchorClickPercentage("button.png", 10, 0, 0, 0) - Clicks 10% of screen
     * width to the left</li>
     * <li>anchorClickPercentage("button.png", 0, 0, 10, 0) - Clicks 10% of screen
     * height upward</li>
     * <li>anchorClickPercentage("button.png", 0, 0, 0, 10) - Clicks 10% of screen
     * height downward</li>
     * <li>anchorClickPercentage("button.png", 0, 10, 0, 10) - Clicks 10% screen
     * width right and 10% screen height down</li>
     * </ul>
     * 
     * @param anchorImage   Path to the anchor image file
     * @param leftPercent   Offset as percentage of screen width to the left (Range:
     *                      0-100)
     * @param rightPercent  Offset as percentage of screen width to the right
     *                      (Range: 0-100)
     * @param topPercent    Offset as percentage of screen height upward (Range:
     *                      0-100)
     * @param bottomPercent Offset as percentage of screen height downward (Range:
     *                      0-100)
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClickPercentage(String anchorImage, double leftPercent, double rightPercent,
	    double topPercent, double bottomPercent) {
	return anchorClickPercentage(anchorImage, leftPercent, rightPercent, topPercent, bottomPercent, MAX_WAIT);
    }

    /**
     * Click at a position offset from an anchor image's center using
     * percentage-based offsets with wait time. First locates the image (max
     * timeout), then clicks at an offset position calculated as a percentage of the
     * SCREEN width and height (not the image size).
     * 
     * <p>
     * Examples:
     * <ul>
     * <li>anchorClickPercentage("button.png", 0, 10, 0, 0, 10) - Clicks 10% of
     * screen width to the right, waits up to 10 seconds</li>
     * <li>anchorClickPercentage("button.png", 10, 0, 0, 0, 5) - Clicks 10% of
     * screen width to the left, waits up to 5 seconds</li>
     * <li>anchorClickPercentage("button.png", 0, 0, 10, 0, 15) - Clicks 10% of
     * screen height upward, waits up to 15 seconds</li>
     * <li>anchorClickPercentage("button.png", 0, 0, 0, 10, 15) - Clicks 10% of
     * screen height downward, waits up to 15 seconds</li>
     * </ul>
     * 
     * @param anchorImage   Path to the anchor image file
     * @param leftPercent   Offset as percentage of screen width to the left (Range:
     *                      0-100)
     * @param rightPercent  Offset as percentage of screen width to the right
     *                      (Range: 0-100)
     * @param topPercent    Offset as percentage of screen height upward (Range:
     *                      0-100)
     * @param bottomPercent Offset as percentage of screen height downward (Range:
     *                      0-100)
     * @param timeout       Wait time in seconds
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClickPercentage(String anchorImage, double leftPercent, double rightPercent,
	    double topPercent, double bottomPercent, int timeout) {
	try {
	    Match match = waitAndLocateMatch(anchorImage, timeout);
	    if (match != null) {
		// Get screen dimensions for percentage-based calculations
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int screenWidth = screenSize.width;
		int screenHeight = screenSize.height;

		// Calculate pixel offsets based on screen size percentages (convert from 1-100
		// scale to 0.0-1.0 scale)
		double leftPixelsDouble = screenWidth * leftPercent / 100.0;
		double rightPixelsDouble = screenWidth * rightPercent / 100.0;
		double topPixelsDouble = screenHeight * topPercent / 100.0;
		double bottomPixelsDouble = screenHeight * bottomPercent / 100.0;

		int leftPixels = (int) Math.round(leftPixelsDouble);
		int rightPixels = (int) Math.round(rightPixelsDouble);
		int topPixels = (int) Math.round(topPixelsDouble);
		int bottomPixels = (int) Math.round(bottomPixelsDouble);

		// Get anchor center position
		Point anchorPos = new Point(match.getCenter().x, match.getCenter().y);

		// Calculate target position (similar to anchorClick: right - left, bottom -
		// top)
		int targetX = anchorPos.getX() + rightPixels - leftPixels;
		int targetY = anchorPos.getY() + bottomPixels - topPixels;

		// Validate coordinates are within screen bounds
		targetX = Math.max(0, Math.min(targetX, screenWidth - 1));
		targetY = Math.max(0, Math.min(targetY, screenHeight - 1));

		logger.error("Anchor found at: ({}, {})", anchorPos.getX(), anchorPos.getY());
		logger.error("Screen dimensions: {}x{}", screenWidth, screenHeight);
		logger.error("Percentage offsets (relative to screen): left={}%, right={}%, top={}%, bottom={}%",
			leftPercent, rightPercent, topPercent, bottomPercent);
		logger.error("Pixel offsets (before rounding): left={}, right={}, top={}, bottom={}", leftPixelsDouble,
			rightPixelsDouble, topPixelsDouble, bottomPixelsDouble);
		logger.error("Pixel offsets (after rounding): left={}px, right={}px, top={}px, bottom={}px", leftPixels,
			rightPixels, topPixels, bottomPixels);
		logger.error(
			"Calculated offset from anchor: X={}px (right {}px - left {}px), Y={}px (bottom {}px - top {}px)",
			(rightPixels - leftPixels), rightPixels, leftPixels, (bottomPixels - topPixels), bottomPixels,
			topPixels);
		logger.error("Target position: ({}, {})", targetX, targetY);
		logger.error("Distance from anchor: {}px right, {}px down", (targetX - anchorPos.getX()),
			(targetY - anchorPos.getY()));

		robot.mouseMove(targetX, targetY);
		Thread.sleep(100); // Small delay to ensure mouse reaches position
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Anchor click percentage successful at ({}, {})", targetX, targetY);
		return true;
	    } else {
		logger.error("Anchor click percentage failed: anchor image not found {}", anchorImage);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Anchor click percentage action failed on {}: {}", anchorImage, e.getMessage());
	    return false;
	}
    }

    /**
     * Double-click at a position offset from an anchor image's center using
     * percentage-based offsets (screen-relative).
     *
     * @param anchorImage   Path to the anchor image file
     * @param leftPercent   Offset % of screen width to the left
     * @param rightPercent  Offset % of screen width to the right
     * @param topPercent    Offset % of screen height upward
     * @param bottomPercent Offset % of screen height downward
     * @return true if double-click was successful, false otherwise
     */
    public static boolean anchorDoubleClickPercentage(String anchorImage, double leftPercent, double rightPercent,
	    double topPercent, double bottomPercent) {
	return anchorDoubleClickPercentage(anchorImage, leftPercent, rightPercent, topPercent, bottomPercent, MAX_WAIT);
    }

    /**
     * Double-click at a position offset from an anchor image's center using
     * percentage-based offsets with a custom timeout.
     *
     * @param anchorImage   Path to the anchor image file
     * @param leftPercent   Offset % of screen width to the left
     * @param rightPercent  Offset % of screen width to the right
     * @param topPercent    Offset % of screen height upward
     * @param bottomPercent Offset % of screen height downward
     * @param timeout       Wait time in seconds
     * @return true if double-click was successful, false otherwise
     */
    public static boolean anchorDoubleClickPercentage(String anchorImage, double leftPercent, double rightPercent,
	    double topPercent, double bottomPercent, int timeout) {
	try {
	    Match match = waitAndLocateMatch(anchorImage, timeout);
	    if (match != null) {
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int screenWidth = screenSize.width;
		int screenHeight = screenSize.height;

		int leftPixels = (int) Math.round(screenWidth * leftPercent / 100.0);
		int rightPixels = (int) Math.round(screenWidth * rightPercent / 100.0);
		int topPixels = (int) Math.round(screenHeight * topPercent / 100.0);
		int bottomPixels = (int) Math.round(screenHeight * bottomPercent / 100.0);

		Point anchorPos = new Point(match.getCenter().x, match.getCenter().y);
		int targetX = Math.max(0, Math.min(anchorPos.getX() + rightPixels - leftPixels, screenWidth - 1));
		int targetY = Math.max(0, Math.min(anchorPos.getY() + bottomPixels - topPixels, screenHeight - 1));

		logger.info("anchorDoubleClickPercentage anchor=({},{}) target=({},{})", anchorPos.getX(),
			anchorPos.getY(), targetX, targetY);

		robot.mouseMove(targetX, targetY);
		Thread.sleep(100);
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		Thread.sleep(80);
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.info("anchorDoubleClickPercentage successful at ({}, {})", targetX, targetY);
		return true;
	    } else {
		logger.error("anchorDoubleClickPercentage failed: anchor image not found {}", anchorImage);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("anchorDoubleClickPercentage action failed on {}: {}", anchorImage, e.getMessage());
	    return false;
	}
    }

    /**
     * Click at a position offset from an anchor image's center, then type text.
     */
    public static boolean anchorType(String anchorImage, String text, int left, int right, int top, int bottom,
	    int timeout) {
	try {
	    Point anchorPos = waitAndLocate(anchorImage, timeout);
	    if (anchorPos != null) {
		int targetX = anchorPos.getX() + right - left;
		int targetY = anchorPos.getY() + bottom - top;

		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		targetX = Math.max(0, Math.min(targetX, screenSize.width - 1));
		targetY = Math.max(0, Math.min(targetY, screenSize.height - 1));

		logger.error("Anchor found at: ({}, {})", anchorPos.getX(), anchorPos.getY());
		logger.error("Clicking at offset position: ({}, {})", targetX, targetY);

		robot.mouseMove(targetX, targetY);
		robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
		logger.error("Clicked at offset position");
		Thread.sleep(2000);
		typeText(text);
		logger.error("Typed text: {}", text);
		return true;
	    } else {
		logger.error("Anchor type failed: anchor image not found {}", anchorImage);
		return false;
	    }
	} catch (Exception e) {
	    logger.error("Anchor type action failed on {}: {}", anchorImage, e.getMessage());
	    return false;
	}
    }

    public static boolean anchorType(String anchorImage, String text, int left, int right, int top, int bottom) {
	return anchorType(anchorImage, text, left, right, top, bottom, MAX_WAIT);
    }

    /**
     * Press a combination of keys simultaneously (hotkey) using Robot class.
     * Correctly handles modifier keys (CTRL, ALT, SHIFT) and regular keys.
     * 
     * @param keys Variable number of key names (e.g., "ctrl", "alt", "v", "c")
     * @return true if successful, false otherwise
     */
    public static boolean pressHotkey(String... keys) {
	if (keys == null || keys.length == 0) {
	    logger.error("No keys provided to pressHotkey");
	    return false;
	}

	String keysStr = String.join("+", keys);
	logger.error("Pressing hotkey using Robot: {}", keysStr);

	try {
	    // Convert string keys to key codes
	    List<Integer> keyCodes = new ArrayList<>();
	    for (String key : keys) {
		int keyCode = getKeyCodeFromString(key.toLowerCase());
		if (keyCode == -1) {
		    logger.error("Unknown key: {}", key);
		    return false;
		}
		keyCodes.add(keyCode);
	    }

	    // Execute hotkey using Robot class
	    return executeHotkeyWithRobot(keyCodes);

	} catch (Exception e) {
	    logger.error("Hotkey press failed for {}: {}", keysStr, e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Execute hotkey using Robot class with proper key press/release sequence. Uses
     * Robot.keyPress() and Robot.keyRelease() methods.
     * 
     * @param keyCodes List of key codes to press
     * @return true if successful, false otherwise
     */
    private static boolean executeHotkeyWithRobot(List<Integer> keyCodes) {
	if (keyCodes == null || keyCodes.isEmpty()) {
	    logger.error("No key codes provided to executeHotkeyWithRobot");
	    return false;
	}

	try {
	    // Separate modifier keys from regular keys
	    List<Integer> modifierKeys = new ArrayList<>();
	    List<Integer> regularKeys = new ArrayList<>();

	    for (Integer keyCode : keyCodes) {
		if (isModifierKey(keyCode)) {
		    modifierKeys.add(keyCode);
		} else {
		    regularKeys.add(keyCode);
		}
	    }

	    // Log the hotkey combination being pressed
	    StringBuilder keyCombo = new StringBuilder();
	    for (int i = 0; i < keyCodes.size(); i++) {
		if (i > 0)
		    keyCombo.append("+");
		keyCombo.append(getKeyName(keyCodes.get(i)));
	    }
	    logger.error("Executing hotkey with Robot: {}", keyCombo.toString());

	    // Step 1: Press all modifier keys first using Robot
	    for (Integer keyCode : modifierKeys) {
		robot.keyPress(keyCode);
		Thread.sleep(10); // Small delay for key press to register
	    }

	    // Step 2: Press all regular keys while modifiers are held
	    for (Integer keyCode : regularKeys) {
		robot.keyPress(keyCode);
		Thread.sleep(10);
	    }

	    // Step 3: Release regular keys first (reverse order)
	    for (int i = regularKeys.size() - 1; i >= 0; i--) {
		robot.keyRelease(regularKeys.get(i));
		Thread.sleep(10);
	    }

	    // Step 4: Release modifier keys last (reverse order)
	    for (int i = modifierKeys.size() - 1; i >= 0; i--) {
		robot.keyRelease(modifierKeys.get(i));
		Thread.sleep(10);
	    }

	    logger.error("Hotkey executed successfully: {}", keyCombo.toString());
	    return true;

	} catch (InterruptedException e) {
	    Thread.currentThread().interrupt();
	    logger.error("Hotkey execution interrupted: {}", e.getMessage());
	    // Try to release any pressed keys
	    releaseAllKeys(keyCodes);
	    return false;
	} catch (Exception e) {
	    logger.error("Error executing hotkey with Robot: {}", e.getMessage(), e);
	    // Try to release any pressed keys
	    releaseAllKeys(keyCodes);
	    return false;
	}
    }

    /**
     * Release all keys in case of error or interruption.
     */
    private static void releaseAllKeys(List<Integer> keyCodes) {
	try {
	    for (int i = keyCodes.size() - 1; i >= 0; i--) {
		try {
		    robot.keyRelease(keyCodes.get(i));
		} catch (Exception e) {
		    // Ignore individual release errors
		}
	    }
	} catch (Exception e) {
	    // Ignore cleanup errors
	}
    }

    /**
     * Get human-readable name for a key code.
     */
    private static String getKeyName(int keyCode) {
	switch (keyCode) {
	case java.awt.event.KeyEvent.VK_CONTROL:
	    return "Ctrl";
	case java.awt.event.KeyEvent.VK_ALT:
	    return "Alt";
	case java.awt.event.KeyEvent.VK_SHIFT:
	    return "Shift";
	case java.awt.event.KeyEvent.VK_WINDOWS:
	    return "Win";
	case java.awt.event.KeyEvent.VK_ENTER:
	    return "Enter";
	case java.awt.event.KeyEvent.VK_ESCAPE:
	    return "Esc";
	case java.awt.event.KeyEvent.VK_BACK_SPACE:
	    return "Backspace";
	case java.awt.event.KeyEvent.VK_DELETE:
	    return "Delete";
	case java.awt.event.KeyEvent.VK_TAB:
	    return "Tab";
	case java.awt.event.KeyEvent.VK_SPACE:
	    return "Space";
	default:
	    if (keyCode >= java.awt.event.KeyEvent.VK_A && keyCode <= java.awt.event.KeyEvent.VK_Z) {
		return String.valueOf((char) ('A' + (keyCode - java.awt.event.KeyEvent.VK_A)));
	    } else if (keyCode >= java.awt.event.KeyEvent.VK_0 && keyCode <= java.awt.event.KeyEvent.VK_9) {
		return String.valueOf((char) ('0' + (keyCode - java.awt.event.KeyEvent.VK_0)));
	    }
	    return "Key" + keyCode;
	}
    }

    /**
     * Press hotkey using Robot class with direct key codes. This is the most direct
     * way to use Robot class for hotkeys.
     * 
     * @param keyCodes Variable number of key codes (KeyEvent constants)
     * @return true if successful, false otherwise
     * 
     *         Example: pressHotkeyWithRobot(KeyEvent.VK_CONTROL, KeyEvent.VK_ALT,
     *         KeyEvent.VK_V, KeyEvent.VK_C)
     */
    public static boolean pressHotkeyWithRobot(int... keyCodes) {
	if (keyCodes == null || keyCodes.length == 0) {
	    logger.error("No key codes provided to pressHotkeyWithRobot");
	    return false;
	}

	logger.error("Pressing hotkey using Robot class with {} key codes", keyCodes.length);

	try {
	    List<Integer> keyCodeList = new ArrayList<>();
	    for (int keyCode : keyCodes) {
		keyCodeList.add(keyCode);
	    }
	    return executeHotkeyWithRobot(keyCodeList);
	} catch (Exception e) {
	    logger.error("Hotkey press with Robot failed: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Check if a key code is a modifier key.
     */
    private static boolean isModifierKey(int keyCode) {
	return keyCode == java.awt.event.KeyEvent.VK_CONTROL || keyCode == java.awt.event.KeyEvent.VK_ALT
		|| keyCode == java.awt.event.KeyEvent.VK_SHIFT || keyCode == java.awt.event.KeyEvent.VK_WINDOWS
		|| keyCode == java.awt.event.KeyEvent.VK_META;
    }

    /**
     * Press hotkey using Robot class (supports SikuliX Key objects and strings).
     * This is an alias for sikuliHotkey() for convenience. Example:
     * hotKey(Key.CTRL, Key.ALT, "v", "c")
     * 
     * @param keys Variable number of keys (Key objects, strings, or integers)
     * @return true if successful, false otherwise
     */
//    public static boolean hotKey(Object... keys) {
//        return sikuliHotkey(keys);
//    }

    /**
     * Press hotkey using Robot class (supports SikuliX Key objects and strings).
     * This method converts SikuliX Key objects to Robot key codes and uses Robot
     * class. Example: sikuliHotkey(Key.CTRL, Key.ALT, "v", "c")
     * 
     * @param keys Variable number of keys (Key objects, strings, or integers)
     * @return true if successful, false otherwise
     */
    public static boolean sikuliHotkey(Object... keys) {
	if (keys == null || keys.length == 0) {
	    logger.error("No keys provided to sikuliHotkey");
	    return false;
	}

	logger.error("Pressing hotkey using Robot (from SikuliX Key objects)");

	try {
	    // Convert SikuliX Key objects, strings, or integers to key codes
	    List<Integer> keyCodes = new ArrayList<>();

	    for (Object key : keys) {
		int keyCode = -1;

		if (key instanceof Key) {
		    // SikuliX Key object - convert to Robot key code
		    Key sikuliKey = (Key) key;
		    keyCode = convertSikuliKeyToRobotKeyCode(sikuliKey);
		} else if (key instanceof String) {
		    // String key name
		    keyCode = getKeyCodeFromString(((String) key).toLowerCase());
		} else if (key instanceof Integer) {
		    // Direct key code
		    keyCode = (Integer) key;
		}

		if (keyCode == -1) {
		    logger.error("Unknown key: {}", key);
		    return false;
		}
		keyCodes.add(keyCode);
	    }

	    // Execute hotkey using Robot class
	    return executeHotkeyWithRobot(keyCodes);

	} catch (Exception e) {
	    logger.error("Sikuli hotkey press failed: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Convert SikuliX Key object to Robot key code. Uses Robot class key codes
     * (KeyEvent constants).
     * 
     * @param sikuliKey SikuliX Key object
     * @return Robot key code (KeyEvent constant)
     */
    private static int convertSikuliKeyToRobotKeyCode(Key sikuliKey) {
	if (sikuliKey == null) {
	    return -1;
	}

	// Get string representation of the Key object
	String keyName = sikuliKey.toString().toLowerCase().trim();

	// Map SikuliX Key constants to Robot KeyEvent constants using string matching
	if (keyName.contains("ctrl") || keyName.contains("cmd") || keyName.equals("ctrl") || keyName.equals("cmd")) {
	    return java.awt.event.KeyEvent.VK_CONTROL;
	} else if (keyName.contains("alt") || keyName.equals("alt")) {
	    return java.awt.event.KeyEvent.VK_ALT;
	} else if (keyName.contains("shift") || keyName.equals("shift")) {
	    return java.awt.event.KeyEvent.VK_SHIFT;
	} else if (keyName.contains("win") || keyName.contains("meta") || keyName.equals("win")
		|| keyName.equals("meta")) {
	    return java.awt.event.KeyEvent.VK_WINDOWS;
	} else if (keyName.contains("enter") || keyName.equals("enter")) {
	    return java.awt.event.KeyEvent.VK_ENTER;
	} else if (keyName.contains("esc") || keyName.equals("esc") || keyName.equals("escape")) {
	    return java.awt.event.KeyEvent.VK_ESCAPE;
	} else if (keyName.contains("backspace") || keyName.equals("backspace")) {
	    return java.awt.event.KeyEvent.VK_BACK_SPACE;
	} else if (keyName.contains("delete") || keyName.equals("delete") || keyName.equals("del")) {
	    return java.awt.event.KeyEvent.VK_DELETE;
	} else if (keyName.contains("tab") || keyName.equals("tab")) {
	    return java.awt.event.KeyEvent.VK_TAB;
	} else if (keyName.contains("space") || keyName.equals("space") || keyName.equals(" ")) {
	    return java.awt.event.KeyEvent.VK_SPACE;
	} else {
	    // Try to extract character from Key object for letter/number keys
	    try {
		// SikuliX Key objects for letters/numbers can be converted directly
		if (keyName.length() == 1) {
		    char keyChar = keyName.charAt(0);
		    if (keyChar >= 'a' && keyChar <= 'z') {
			return java.awt.event.KeyEvent.VK_A + (keyChar - 'a');
		    } else if (keyChar >= '0' && keyChar <= '9') {
			return java.awt.event.KeyEvent.VK_0 + (keyChar - '0');
		    }
		}
	    } catch (Exception e) {
		// Fall through to string-based lookup
	    }
	    // Final fallback: use getKeyCodeFromString
	    return getKeyCodeFromString(keyName);
	}
    }

    private static int getKeyCodeFromString(String key) {
	switch (key.toLowerCase()) {
	case "ctrl":
	    return java.awt.event.KeyEvent.VK_CONTROL;
	case "alt":
	    return java.awt.event.KeyEvent.VK_ALT;
	case "shift":
	    return java.awt.event.KeyEvent.VK_SHIFT;
	case "win":
	case "cmd":
	    return java.awt.event.KeyEvent.VK_WINDOWS;
	case "enter":
	    return java.awt.event.KeyEvent.VK_ENTER;
	case "esc":
	case "escape":
	    return java.awt.event.KeyEvent.VK_ESCAPE;
	case "backspace":
	    return java.awt.event.KeyEvent.VK_BACK_SPACE;
	case "delete":
	    return java.awt.event.KeyEvent.VK_DELETE;
	case "a":
	    return java.awt.event.KeyEvent.VK_A;
	case "b":
	    return java.awt.event.KeyEvent.VK_B;
	case "c":
	    return java.awt.event.KeyEvent.VK_C;
	case "d":
	    return java.awt.event.KeyEvent.VK_D;
	case "e":
	    return java.awt.event.KeyEvent.VK_E;
	case "f":
	    return java.awt.event.KeyEvent.VK_F;
	case "g":
	    return java.awt.event.KeyEvent.VK_G;
	case "h":
	    return java.awt.event.KeyEvent.VK_H;
	case "i":
	    return java.awt.event.KeyEvent.VK_I;
	case "j":
	    return java.awt.event.KeyEvent.VK_J;
	case "k":
	    return java.awt.event.KeyEvent.VK_K;
	case "l":
	    return java.awt.event.KeyEvent.VK_L;
	case "m":
	    return java.awt.event.KeyEvent.VK_M;
	case "n":
	    return java.awt.event.KeyEvent.VK_N;
	case "o":
	    return java.awt.event.KeyEvent.VK_O;
	case "p":
	    return java.awt.event.KeyEvent.VK_P;
	case "q":
	    return java.awt.event.KeyEvent.VK_Q;
	case "r":
	    return java.awt.event.KeyEvent.VK_R;
	case "s":
	    return java.awt.event.KeyEvent.VK_S;
	case "t":
	    return java.awt.event.KeyEvent.VK_T;
	case "u":
	    return java.awt.event.KeyEvent.VK_U;
	case "v":
	    return java.awt.event.KeyEvent.VK_V;
	case "w":
	    return java.awt.event.KeyEvent.VK_W;
	case "x":
	    return java.awt.event.KeyEvent.VK_X;
	case "y":
	    return java.awt.event.KeyEvent.VK_Y;
	case "z":
	    return java.awt.event.KeyEvent.VK_Z;
	case "tab":
	    return java.awt.event.KeyEvent.VK_TAB;
	case "space":
	    return java.awt.event.KeyEvent.VK_SPACE;
	default:
	    return -1;
	}
    }

    /**
     * Find text on screen using OCR and return its coordinates.
     */
    public static List<Point> findTextCoordinates(String text, boolean caseSensitive, int[] region,
	    boolean regionPercentage) {
	if (!tesseractAvailable) {
	    logger.error("Tesseract not available. Cannot find text.");
	    return new ArrayList<>();
	}

	try {
	    BufferedImage screenshot;
	    int offsetX = 0, offsetY = 0;
	    Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();

	    if (region != null && region.length == 4) {
		int left = region[0];
		int top = region[1];
		int width = region[2];
		int height = region[3];

		if (regionPercentage) {
		    left = (int) ((left / 100.0) * screenSize.width);
		    top = (int) ((top / 100.0) * screenSize.height);
		    width = (int) ((width / 100.0) * screenSize.width);
		    height = (int) ((height / 100.0) * screenSize.height);
		}

		left = Math.max(0, Math.min(left, screenSize.width - 1));
		top = Math.max(0, Math.min(top, screenSize.height - 1));
		width = Math.min(width, screenSize.width - left);
		height = Math.min(height, screenSize.height - top);

		Rectangle rect = new Rectangle(left, top, width, height);
		screenshot = robot.createScreenCapture(rect);
		offsetX = left;
		offsetY = top;
	    } else {
		Rectangle rect = new Rectangle(0, 0, screenSize.width, screenSize.height);
		screenshot = robot.createScreenCapture(rect);
	    }

	    // Use Tess4J to get word-level OCR results with bounding boxes
	    List<Word> words = tesseract.getWords(screenshot, ITessAPI.TessPageIteratorLevel.RIL_WORD);

	    List<Point> coordinates = new ArrayList<>();
	    if (words == null || words.isEmpty()) {
		return coordinates;
	    }

	    String[] targetTokens = text == null ? new String[0] : text.trim().split("\\s+");

	    for (int i = 0; i < words.size(); i++) {
		// Single token match
		if (targetTokens.length == 1) {
		    String w = words.get(i).getText().trim();
		    if (w.isEmpty())
			continue;
		    boolean match = caseSensitive ? w.equals(targetTokens[0]) : w.equalsIgnoreCase(targetTokens[0]);
		    if (match) {
			Rectangle b = words.get(i).getBoundingBox();
			coordinates.add(new Point(offsetX + b.x + b.width / 2, offsetY + b.y + b.height / 2));
		    }
		} else {
		    // Multi-token sequence match
		    boolean matched = true;
		    for (int j = 0; j < targetTokens.length; j++) {
			int idx = i + j;
			if (idx >= words.size()) {
			    matched = false;
			    break;
			}
			String w = words.get(idx).getText().trim();
			if (w.isEmpty()) {
			    matched = false;
			    break;
			}
			if (caseSensitive) {
			    if (!w.equals(targetTokens[j])) {
				matched = false;
				break;
			    }
			} else {
			    if (!w.equalsIgnoreCase(targetTokens[j])) {
				matched = false;
				break;
			    }
			}
		    }
		    if (matched) {
			// union bounding box across matched words
			Rectangle union = words.get(i).getBoundingBox();
			for (int j = 1; j < targetTokens.length; j++) {
			    union = union.union(words.get(i + j).getBoundingBox());
			}
			coordinates.add(
				new Point(offsetX + union.x + union.width / 2, offsetY + union.y + union.height / 2));
		    }
		}
	    }

	    return coordinates;
	} catch (Exception e) {
	    logger.error("Error finding text '{}': {}", text, e.getMessage());
	    return new ArrayList<>();
	}
    }

    public static List<Point> findTextCoordinates(String text) {
	return findTextCoordinates(text, false, null, false);
    }

    /**
     * Perform OCR on the provided image file and return extracted text.
     *
     * @param imageFile image file to OCR
     * @return extracted plain text (may be empty)
     */
    public static String doOCRForFile(File imageFile) {
	if (!tesseractAvailable) {
	    logger.error("Tesseract not available. OCR will not run.");
	    return "";
	}
	try {
	    return tesseract.doOCR(imageFile);
	} catch (TesseractException e) {
	    logger.error("Tesseract OCR failed: {}", e.getMessage());
	    return "";
	}
    }

    /**
     * Find text on screen using OCR and click on it.
     */
    public static boolean clickText(String text, int timeout, boolean caseSensitive, int[] region,
	    boolean regionPercentage, int clickIndex) {
	// Implementation similar to Python version
	List<Point> coords = findTextCoordinates(text, caseSensitive, region, regionPercentage);
	if (coords.isEmpty() || clickIndex >= coords.size()) {
	    logger.error("Text '{}' not found on screen", text);
	    return false;
	}

	Point target = coords.get(clickIndex);
	robot.mouseMove(target.getX(), target.getY());
	robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
	robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
	logger.error("Clicked on text '{}' at ({}, {})", text, target.getX(), target.getY());
	return true;
    }

    public static boolean clickText(String text) {
	return clickText(text, MAX_WAIT, false, null, false, 0);
    }

}
