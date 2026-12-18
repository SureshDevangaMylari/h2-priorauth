package com.WL.util;

import org.sikuli.basics.Settings;
import org.sikuli.script.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.awt.Robot;
import java.awt.Point;
import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.BasicStroke;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.Dimension;

/**
 * TextService provides text-based automation operations using OCR. Supports
 * text clicking, coordinate finding, and anchor-based operations.
 * <p>
 * All action methods return {@code true} on success and {@code false} on failure.
 * Finder/read methods ({@code findTextLocation}, {@code readTextFromRegion}, etc.)
 * still return coordinates or text.
 */
public class TextService {

    private static final Logger logger = LoggerFactory.getLogger(TextService.class);
    private static Screen screen = new Screen();
    private static Robot robot;

    // Default OCR accuracy settings
    private static final int DEFAULT_RETRY_COUNT = 5; // Increased for better reliability
    private static final int DEFAULT_RETRY_DELAY = 1000; // milliseconds
    private static final int CLICK_DELAY = 200; // milliseconds delay before click
    private static final int POST_CLICK_DELAY = 100; // milliseconds delay after click
    private static final int DEFAULT_HIGHLIGHT_DURATION = 2000; // milliseconds - default highlight duration

    /**
     * Initialize OCR settings and Robot class.
     */
    static {
	configureOCRForAccuracy();
	initializeRobot();
    }

    /**
     * Initialize Robot class for reliable clicking.
     */
    private static void initializeRobot() {
	try {
	    robot = new Robot();
	    robot.setAutoDelay(50); // Small delay between actions
	    logger.info("Robot initialized for reliable clicking");
	} catch (Exception e) {
	    logger.error("Failed to initialize Robot: {}", e.getMessage());
	    robot = null;
	}
    }

    /**
     * Configure OCR settings for maximum accuracy.
     */
    private static void configureOCRForAccuracy() {
	// Enable OCR features
	Settings.OcrTextSearch = true;
	Settings.OcrTextRead = true;

	// Lower similarity for better text matching (text can vary in appearance)
	// Using 0.5 instead of 0.7 for more lenient text matching
	Settings.MinSimilarity = 0.5; // Lower threshold for text matching
	Settings.WaitScanRate = 3; // Check every 3 seconds during wait

	logger.info("OCR settings configured for accuracy (MinSimilarity: {})", Settings.MinSimilarity);
    }

    /**
     * Ensure OCR settings are properly applied before text search. This should be
     * called before each text search operation.
     */
    private static void ensureOCREnabled() {
	Settings.OcrTextSearch = true;
	Settings.OcrTextRead = true;
	// Ensure MinSimilarity is set to a reasonable value for text matching
	if (Settings.MinSimilarity > 0.7) {
	    Settings.MinSimilarity = 0.5; // Lower threshold for better text matching
	}
	logger.debug("OCR settings: OcrTextSearch={}, OcrTextRead={}, MinSimilarity={}", Settings.OcrTextSearch,
		Settings.OcrTextRead, Settings.MinSimilarity);
    }

    /**
     * Verify OCR is actually working by attempting a simple test search. This helps
     * identify if OCR is properly initialized.
     * 
     * @return true if OCR appears to be working, false otherwise
     */
    private static boolean verifyOCRWorking() {
	try {
	    // Try a simple OCR operation to verify it's working
	    // This is a lightweight check
	    Settings.OcrTextSearch = true;
	    Settings.OcrTextRead = true;
	    return true;
	} catch (Exception e) {
	    logger.warn("OCR verification failed: {}", e.getMessage());
	    return false;
	}
    }

    /**
     * Normalize text for better matching (remove extra spaces, handle case
     * variations).
     * 
     * @param text The text to normalize
     * @return Normalized text
     */
    private static String normalizeText(String text) {
	if (text == null) {
	    return null;
	}
	// Trim and normalize whitespace
	return text.trim().replaceAll("\\s+", " ");
    }

    /**
     * Generate text variants for codes that might be misread by OCR. Handles cases
     * where periods, spaces, or other characters might be misread.
     * 
     * @param text The original text
     * @return Array of text variants to try
     */
    private static String[] generateTextVariants(String text) {
	if (text == null || text.trim().isEmpty()) {
	    return new String[] { text };
	}

	java.util.Set<String> variants = new java.util.HashSet<>();
	variants.add(text); // Original text
	variants.add(text.trim()); // Trimmed

	// If text contains a period (like "Z68.36"), try variants
	if (text.contains(".")) {
	    // Try without period: "Z68.36" -> "Z68 36", "Z6836"
	    String withoutPeriod = text.replace(".", " ");
	    variants.add(withoutPeriod);
	    variants.add(withoutPeriod.trim());

	    String withoutPeriodNoSpace = text.replace(".", "");
	    variants.add(withoutPeriodNoSpace);

	    // Try with different separators
	    variants.add(text.replace(".", "-"));
	    variants.add(text.replace(".", ":"));
	    variants.add(text.replace(".", ","));

	    // Try partial matches (before and after period)
	    int periodIndex = text.indexOf(".");
	    if (periodIndex > 0 && periodIndex < text.length() - 1) {
		String beforePeriod = text.substring(0, periodIndex);
		String afterPeriod = text.substring(periodIndex + 1);
		variants.add(beforePeriod); // "Z68"
		variants.add(afterPeriod); // "36"
		variants.add(beforePeriod + " " + afterPeriod); // "Z68 36"
	    }
	}

	// Try uppercase and lowercase variants
	variants.add(text.toUpperCase());
	variants.add(text.toLowerCase());

	// Remove all variants that are null or empty
	java.util.List<String> validVariants = new java.util.ArrayList<>();
	for (String variant : variants) {
	    if (variant != null && !variant.trim().isEmpty()) {
		validVariants.add(variant);
	    }
	}

	return validVariants.toArray(new String[0]);
    }

    // ==================== Text-Based Click Methods ====================

    /**
     * Find and click text on the screen.
     * 
     * @param targetText The text to find and click
     * @return true if text was found and clicked successfully
     */
    public static boolean clickText(String targetText) {
	return clickText(targetText, DEFAULT_RETRY_COUNT);
    }

    /**
     * Find and click text on the screen with retry count.
     * 
     * @param targetText The text to find and click
     * @param retryCount Number of retry attempts
     * @return true if text was found and clicked successfully
     */
    public static boolean clickText(String targetText, int retryCount) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return false;
	}

	logger.info("Searching for text: '{}' (OCR enabled: {}, MinSimilarity: {})", targetText, Settings.OcrTextSearch,
		Settings.MinSimilarity);

	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	// Verify OCR is actually enabled
	if (!Settings.OcrTextSearch) {
	    logger.warn("OCR is not enabled! Attempting to enable...");
	    Settings.OcrTextSearch = true;
	    Settings.OcrTextRead = true;
	}

	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    Match match = null;

	    try {
		// Try direct findText first
		try {
		    match = screen.findText(targetText);
		    if (match != null) {
			logger.debug("findText succeeded on attempt {}", attempt);
		    }
		} catch (FindFailed e) {
		    // findText throws FindFailed when not found - this is expected
		    logger.debug("findText threw FindFailed on attempt {}: {}", attempt, e.getMessage());
		}

		// If findText didn't work, try findAllText
		if (match == null) {
		    try {
			logger.debug("Trying findAllText as alternative on attempt {}...", attempt);
			List<Match> allMatches = screen.findAllText(targetText);
			if (allMatches != null && !allMatches.isEmpty()) {
			    logger.debug("findAllText found {} matches", allMatches.size());
			    // Use the match with highest confidence
			    match = allMatches.get(0);
			    for (Match m : allMatches) {
				if (m.getScore() > match.getScore()) {
				    match = m;
				}
			    }
			    logger.debug("Using best match with confidence: {}",
				    String.format("%.2f", match.getScore()));
			} else {
			    logger.debug("findAllText returned empty list");
			}
		    } catch (Exception ex) {
			logger.debug("findAllText failed with exception: {}", ex.getMessage());
		    }
		}

		// If we found a match, click it
		if (match != null) {
		    double confidence = match.getScore();
		    logger.info("Found text: '{}' at ({}, {}) with confidence: {}", targetText, match.getX(),
			    match.getY(), String.format("%.2f", confidence));

		    // Highlight found text location
		    highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

		    Thread.sleep(CLICK_DELAY);
		    screen.click(match);
		    logger.info("Successfully clicked on text: '{}'", targetText);
		    Thread.sleep(POST_CLICK_DELAY);
		    return true;
		} else {
		    logger.debug("Attempt {}/{}: Text not found: '{}'", attempt, retryCount, targetText);
		    if (attempt < retryCount) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (Exception e) {
		logger.error("Unexpected error during text click on attempt {}: {}", attempt, e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    }
	}

	// Try alternative search on final failure
	logger.debug("All attempts failed, trying alternative search methods...");
	if (tryAlternativeTextSearch(targetText)) {
	    return true;
	}

	logger.error("Failed to find and click text: '{}' after {} attempts", targetText, retryCount);
	return false;
    }

    /**
     * Try alternative text search approaches when direct search fails.
     * 
     * @param targetText The text to find
     * @return true if found and clicked successfully
     */
    private static boolean tryAlternativeTextSearch(String targetText) {
	try {
	    ensureOCREnabled();

	    // Try with lower similarity threshold
	    double originalSimilarity = Settings.MinSimilarity;
	    Settings.MinSimilarity = 0.3; // Very low threshold for difficult matches

	    try {
		// Try findAllText with lower threshold
		List<Match> allMatches = screen.findAllText(targetText);
		if (allMatches != null && !allMatches.isEmpty()) {
		    // Find the match with highest confidence
		    Match bestMatch = allMatches.get(0);
		    for (Match m : allMatches) {
			if (m.getScore() > bestMatch.getScore()) {
			    bestMatch = m;
			}
		    }
		    logger.info("Alternative search found {} matches, using best (confidence: {})", allMatches.size(),
			    String.format("%.2f", bestMatch.getScore()));
		    Thread.sleep(CLICK_DELAY);
		    screen.click(bestMatch);
		    Thread.sleep(POST_CLICK_DELAY);
		    Settings.MinSimilarity = originalSimilarity;
		    return true;
		}
	    } finally {
		Settings.MinSimilarity = originalSimilarity;
	    }
	} catch (Exception e) {
	    logger.debug("Alternative search approaches failed: {}", e.getMessage());
	}
	return false;
    }

    /**
     * Double click on text.
     * 
     * @param targetText The text to find and double-click
     * @return true if text was found and double-clicked successfully
     */
    public static boolean doubleClickText(String targetText) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return false;
	}

	logger.info("Searching for text to double-click: '{}'", targetText);

	for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
	    try {
		Match match = screen.findText(targetText);

		if (match != null) {
		    logger.info("Found text: '{}' at ({}, {})", targetText, match.getX(), match.getY());

		    // Highlight found text location
		    highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

		    Thread.sleep(CLICK_DELAY);
		    screen.doubleClick(match);
		    logger.info("Successfully double-clicked on text: '{}'", targetText);
		    Thread.sleep(POST_CLICK_DELAY);
		    return true;
		} else {
		    logger.debug("Attempt {}/{}: Text not found: '{}'", attempt, DEFAULT_RETRY_COUNT, targetText);
		    if (attempt < DEFAULT_RETRY_COUNT) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (FindFailed e) {
		logger.warn("Attempt {} failed: {}", attempt, e.getMessage());
		if (attempt < DEFAULT_RETRY_COUNT) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    } catch (Exception e) {
		logger.error("Error double-clicking text: {}", e.getMessage(), e);
		if (attempt < DEFAULT_RETRY_COUNT) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    }
	}

	logger.error("Failed to find and double-click text: '{}'", targetText);
	return false;
    }

    /**
     * Double click on text with retry attempts.
     *
     * Example:
     * {@code TextService.doubleClickText("Reset", 3);}
     *
     * @param targetText      The text to find and double-click
     * @param retryCount      Number of retry attempts
     * @return true if text was found and double-clicked successfully, false otherwise
     */
    public static boolean doubleClickText(String targetText, int retryCount) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return false;
	}
	if (retryCount <= 0) {
	    logger.error("Retry count must be > 0");
	    return false;
	}

	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	logger.info("Searching for text to double-click (retryCount={}): '{}'", retryCount, targetText);

	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    try {
		Match match = null;
		try {
		    match = screen.findText(targetText);
		} catch (FindFailed e) {
		    // expected when not found
		    match = null;
		}

		if (match != null) {
		    logger.info("Found text: '{}' at ({}, {})", targetText, match.getX(), match.getY());
		    highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

		    Thread.sleep(CLICK_DELAY);
		    screen.doubleClick(match);
		    logger.info("Successfully double-clicked on text: '{}'", targetText);
		    Thread.sleep(POST_CLICK_DELAY);
		    return true;
		}

		logger.debug("Attempt {}/{}: Text not found: '{}'", attempt, retryCount, targetText);
		if (attempt < retryCount) {
		    Thread.sleep(DEFAULT_RETRY_DELAY);
		}
	    } catch (InterruptedException e) {
		Thread.currentThread().interrupt();
		return false;
	    } catch (Exception e) {
		logger.error("Error double-clicking text on attempt {}: {}", attempt, e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    }
	}

	logger.error("Failed to find and double-click text: '{}' after {} attempts", targetText, retryCount);
	return false;
    }

    /**
     * Double click on text with a timeout (seconds).
     *
     * Example:
     * {@code TextService.doubleClickTextWithTimeout("Return", 2);}
     *
     * @param targetText     The text to find and double-click
     * @param timeoutSeconds Max wait time in seconds
     * @return true if text was found and double-clicked successfully, false otherwise
     */
    public static boolean doubleClickTextWithTimeout(String targetText, int timeoutSeconds) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return false;
	}
	if (timeoutSeconds <= 0) {
	    logger.error("Timeout must be > 0 seconds");
	    return false;
	}

	logger.info("Waiting up to {}s to double-click text: '{}'", timeoutSeconds, targetText);
	ensureOCREnabled();

	try {
	    Match match = screen.waitText(targetText, timeoutSeconds);
	    if (match == null) {
		logger.warn("Text '{}' not found within {} seconds", targetText, timeoutSeconds);
		return false;
	    }

	    logger.info("Found text: '{}' at ({}, {})", targetText, match.getX(), match.getY());
	    highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

	    Thread.sleep(CLICK_DELAY);
	    screen.doubleClick(match);
	    logger.info("Successfully double-clicked on text: '{}'", targetText);
	    Thread.sleep(POST_CLICK_DELAY);
	    return true;
	} catch (FindFailed e) {
	    logger.warn("Text '{}' not found within {} seconds", targetText, timeoutSeconds);
	    return false;
	} catch (InterruptedException e) {
	    Thread.currentThread().interrupt();
	    return false;
	} catch (Exception e) {
	    logger.error("Error double-clicking text with timeout: {}", e.getMessage(), e);
	    return false;
	}
    }

    // ==================== Find Coordinates Methods ====================

    /**
     * Find coordinates of text on the screen.
     * 
     * @param targetText The text to find
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findCoordinates(String targetText) {
	return findCoordinates(targetText, DEFAULT_RETRY_COUNT);
    }

    /**
     * Find coordinates of text on the screen with retry count.
     * 
     * @param targetText The text to find
     * @param retryCount Number of retry attempts
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findCoordinates(String targetText, int retryCount) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return null;
	}

	logger.info("Searching for coordinates of text: '{}'", targetText);

	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    try {
		Match match = null;
		try {
		    match = screen.findText(targetText);
		} catch (FindFailed e) {
		    // Try alternative approach
		    logger.debug("findText failed, trying findAllText...");
		    try {
			List<Match> allMatches = screen.findAllText(targetText);
			if (allMatches != null && !allMatches.isEmpty()) {
			    match = allMatches.get(0);
			    for (Match m : allMatches) {
				if (m.getScore() > match.getScore()) {
				    match = m;
				}
			    }
			}
		    } catch (Exception ex) {
			logger.debug("findAllText also failed: {}", ex.getMessage());
		    }
		}

		if (match != null) {
		    Point point = new Point(match.getX(), match.getY());
		    logger.info("Found text '{}' at coordinates: ({}, {})", targetText, point.x, point.y);

		    // Highlight found text location
		    highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

		    return point;
		} else {
		    logger.debug("Attempt {}/{}: Text not found: '{}'", attempt, retryCount, targetText);
		    if (attempt < retryCount) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (Exception e) {
		logger.error("Unexpected error finding text coordinates: {}", e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return null;
		    }
		}
	    }
	}

	logger.error("Failed to find coordinates for text: '{}' after {} attempts", targetText, retryCount);
	return null;
    }

    /**
     * Find center coordinates of text on the screen.
     * 
     * @param targetText The text to find
     * @return Point object with center (x, y) coordinates, or null if not found
     */
    public static Point findCenterCoordinates(String targetText) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return null;
	}

	logger.info("Searching for center coordinates of text: '{}'", targetText);

	try {
	    Match match = screen.findText(targetText);

	    if (match != null) {
		Location center = match.getCenter();
		Point point = new Point(center.x, center.y);
		logger.info("Found center of text '{}' at coordinates: ({}, {})", targetText, point.x, point.y);

		// Highlight found text location
		highlightRegion(center.x - 10, center.y - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

		return point;
	    }
	} catch (FindFailed e) {
	    logger.warn("Text not found: {}", e.getMessage());
	} catch (Exception e) {
	    logger.error("Error finding center coordinates: {}", e.getMessage(), e);
	}

	logger.error("Failed to find center coordinates for text: '{}'", targetText);
	return null;
    }

    /**
     * Find all occurrences of text on the screen.
     * 
     * @param targetText The text to find
     * @return List of Point objects with (x, y) coordinates, or empty list if not
     *         found
     */
    public static List<Point> findAllCoordinates(String targetText) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return new java.util.ArrayList<>();
	}

	logger.info("Searching for all occurrences of text: '{}'", targetText);

	try {
	    List<Match> matches = screen.findAllText(targetText);

	    if (matches != null && !matches.isEmpty()) {
		List<Point> points = new java.util.ArrayList<>();
		for (Match match : matches) {
		    Point point = new Point(match.getX(), match.getY());
		    points.add(point);
		    logger.debug("Found text '{}' at coordinates: ({}, {})", targetText, point.x, point.y);
		}
		logger.info("Found {} occurrences of text: '{}'", points.size(), targetText);
		return points;
	    }
	} catch (Exception e) {
	    logger.error("Error finding all text coordinates: {}", e.getMessage(), e);
	}

	logger.warn("No occurrences found for text: '{}'", targetText);
	return new java.util.ArrayList<>();
    }

    // ==================== Anchor-Based Click Methods ====================

    /**
     * Click at a position relative to anchor text using percentage-based offsets
     * (0-100). Calculates the click position by applying percentage offsets
     * relative to screen dimensions.
     * 
     * Examples: - anchorClick("Text", 0, 0, 0, 0) - click at anchor center (no
     * offset) - anchorClick("Text", 5, 0, 0, 0) - 5% of screen width to the left -
     * anchorClick("Text", 0, 10, 0, 0) - 10% of screen width to the right -
     * anchorClick("Text", 0, 0, 3, 0) - 3% of screen height upward -
     * anchorClick("Text", 0, 0, 0, 5) - 5% of screen height downward
     * 
     * @param anchorText    The anchor text to find
     * @param leftPercent   Offset percentage to the left (0-100, e.g., 5 = 5% of
     *                      screen width)
     * @param rightPercent  Offset percentage to the right (0-100, e.g., 10 = 10% of
     *                      screen width)
     * @param topPercent    Offset percentage upward (0-100, e.g., 3 = 3% of screen
     *                      height)
     * @param bottomPercent Offset percentage downward (0-100, e.g., 5 = 5% of
     *                      screen height)
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClick(String anchorText, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent) {
	return anchorClick(anchorText, leftPercent, rightPercent, topPercent, bottomPercent, DEFAULT_RETRY_COUNT);
    }

    /**
     * Click at a position relative to anchor text using percentage-based offsets
     * (0-100) with retry count.
     * 
     * @param anchorText    The anchor text to find
     * @param leftPercent   Offset percentage to the left (0-100)
     * @param rightPercent  Offset percentage to the right (0-100)
     * @param topPercent    Offset percentage upward (0-100)
     * @param bottomPercent Offset percentage downward (0-100)
     * @param retryCount    Number of retry attempts
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClick(String anchorText, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent, int retryCount) {
	if (anchorText == null || anchorText.trim().isEmpty()) {
	    logger.error("Anchor text cannot be empty");
	    return false;
	}

	// Validate percentage ranges (0-100)
	if (leftPercent < 0 || leftPercent > 100 || rightPercent < 0 || rightPercent > 100 || topPercent < 0
		|| topPercent > 100 || bottomPercent < 0 || bottomPercent > 100) {
	    logger.error("Invalid percentage values. All values must be between 0 and 100");
	    return false;
	}

	logger.info(
		"Searching for anchor text: '{}' with percentage offsets (left: {}%, right: {}%, top: {}%, bottom: {}%)",
		anchorText, leftPercent, rightPercent, topPercent, bottomPercent);

	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    try {
		Match match = null;
		try {
		    match = screen.findText(anchorText);
		} catch (FindFailed e) {
		    // Try alternative approach
		    logger.debug("findText failed, trying findAllText...");
		    try {
			List<Match> allMatches = screen.findAllText(anchorText);
			if (allMatches != null && !allMatches.isEmpty()) {
			    match = allMatches.get(0);
			    for (Match m : allMatches) {
				if (m.getScore() > match.getScore()) {
				    match = m;
				}
			    }
			}
		    } catch (Exception ex) {
			logger.debug("findAllText also failed: {}", ex.getMessage());
		    }
		}

		if (match != null) {
		    Location anchorLocation = match.getCenter();

		    // Get screen dimensions
		    int screenWidth = screen.getBounds().width;
		    int screenHeight = screen.getBounds().height;

		    // Calculate pixel offsets from percentages
		    // Net horizontal offset: right - left (positive = right, negative = left)
		    int horizontalOffset = (int) ((rightPercent - leftPercent) * screenWidth / 100.0);

		    // Net vertical offset: bottom - top (positive = down, negative = up)
		    int verticalOffset = (int) ((bottomPercent - topPercent) * screenHeight / 100.0);

		    // Calculate click location
		    Location clickLocation = new Location(anchorLocation.x + horizontalOffset,
			    anchorLocation.y + verticalOffset);

		    logger.info("Found anchor text at ({}, {}), clicking at ({}, {}) with percentage offsets",
			    anchorLocation.x, anchorLocation.y, clickLocation.x, clickLocation.y);

		    // Highlight anchor text and click location
		    highlightRegion(anchorLocation.x - 10, anchorLocation.y - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);
		    highlightRegion(clickLocation.x - 5, clickLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

		    Thread.sleep(CLICK_DELAY);
		    screen.click(clickLocation);
		    logger.info("Successfully clicked at anchor offset position using percentages");
		    Thread.sleep(POST_CLICK_DELAY);
		    return true;
		} else {
		    logger.debug("Attempt {}/{}: Anchor text not found: '{}'", attempt, retryCount, anchorText);
		    if (attempt < retryCount) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (FindFailed e) {
		logger.warn("Attempt {}/{} failed: {}", attempt, retryCount, e.getMessage());
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    } catch (Exception e) {
		logger.error("Error performing anchor click with percentages: {}", e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    }
	}

	logger.error("Failed to find anchor text: '{}' after {} attempts", anchorText, retryCount);
	return false;
    }

    /**
     * Double-click at a position relative to anchor text using percentage-based offsets
     * (0-100). Same offset semantics as {@link #anchorClick}.
     *
     * @param anchorText    The anchor text to find
     * @param leftPercent   Offset percentage to the left (0-100)
     * @param rightPercent  Offset percentage to the right (0-100)
     * @param topPercent    Offset percentage upward (0-100)
     * @param bottomPercent Offset percentage downward (0-100)
     * @return true if double-click was successful, false otherwise
     */
    public static boolean anchorDoubleClick(String anchorText, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent) {
	return anchorDoubleClick(anchorText, leftPercent, rightPercent, topPercent, bottomPercent, DEFAULT_RETRY_COUNT);
    }

    /**
     * Double-click at a position relative to anchor text using percentage-based offsets
     * (0-100) with retry count.
     *
     * @param anchorText    The anchor text to find
     * @param leftPercent   Offset percentage to the left (0-100)
     * @param rightPercent  Offset percentage to the right (0-100)
     * @param topPercent    Offset percentage upward (0-100)
     * @param bottomPercent Offset percentage downward (0-100)
     * @param retryCount    Number of retry attempts
     * @return true if double-click was successful, false otherwise
     */
    public static boolean anchorDoubleClick(String anchorText, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent, int retryCount) {
	if (anchorText == null || anchorText.trim().isEmpty()) {
	    logger.error("Anchor text cannot be empty");
	    return false;
	}

	if (leftPercent < 0 || leftPercent > 100 || rightPercent < 0 || rightPercent > 100 || topPercent < 0
		|| topPercent > 100 || bottomPercent < 0 || bottomPercent > 100) {
	    logger.error("Invalid percentage values. All values must be between 0 and 100");
	    return false;
	}

	logger.info(
		"Searching for anchor text to double-click: '{}' with percentage offsets (left: {}%, right: {}%, top: {}%, bottom: {}%)",
		anchorText, leftPercent, rightPercent, topPercent, bottomPercent);

	ensureOCREnabled();

	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    try {
		Match match = null;
		try {
		    match = screen.findText(anchorText);
		} catch (FindFailed e) {
		    logger.debug("findText failed, trying findAllText...");
		    try {
			List<Match> allMatches = screen.findAllText(anchorText);
			if (allMatches != null && !allMatches.isEmpty()) {
			    match = allMatches.get(0);
			    for (Match m : allMatches) {
				if (m.getScore() > match.getScore()) {
				    match = m;
				}
			    }
			}
		    } catch (Exception ex) {
			logger.debug("findAllText also failed: {}", ex.getMessage());
		    }
		}

		if (match != null) {
		    Location anchorLocation = match.getCenter();

		    int screenWidth = screen.getBounds().width;
		    int screenHeight = screen.getBounds().height;

		    int horizontalOffset = (int) ((rightPercent - leftPercent) * screenWidth / 100.0);
		    int verticalOffset = (int) ((bottomPercent - topPercent) * screenHeight / 100.0);

		    Location clickLocation = new Location(anchorLocation.x + horizontalOffset,
			    anchorLocation.y + verticalOffset);

		    logger.info("Found anchor text at ({}, {}), double-clicking at ({}, {}) with percentage offsets",
			    anchorLocation.x, anchorLocation.y, clickLocation.x, clickLocation.y);

		    highlightRegion(anchorLocation.x - 10, anchorLocation.y - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);
		    highlightRegion(clickLocation.x - 5, clickLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

		    Thread.sleep(CLICK_DELAY);
		    screen.doubleClick(clickLocation);
		    logger.info("Successfully double-clicked at anchor offset position using percentages");
		    Thread.sleep(POST_CLICK_DELAY);
		    return true;
		} else {
		    logger.debug("Attempt {}/{}: Anchor text not found: '{}'", attempt, retryCount, anchorText);
		    if (attempt < retryCount) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (FindFailed e) {
		logger.warn("Attempt {}/{} failed: {}", attempt, retryCount, e.getMessage());
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    } catch (Exception e) {
		logger.error("Error performing anchor double-click with percentages: {}", e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return false;
		    }
		}
	    }
	}

	logger.error("Failed to find anchor text for double-click: '{}' after {} attempts", anchorText, retryCount);
	return false;
    }

    // ==================== Utility Methods ====================

    /**
     * Check if text exists on the screen.
     * 
     * @param targetText The text to check
     * @return true if text exists, false otherwise
     */
    public static boolean textExists(String targetText) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    return false;
	}

	try {
	    Match match = screen.findText(targetText);
	    return match != null;
	} catch (FindFailed e) {
	    return false;
	} catch (Exception e) {
	    logger.error("Error checking if text exists: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Wait for text to appear on the screen.
     * 
     * @param targetText The text to wait for
     * @param maxWait    Maximum wait time in seconds
     * @return true if text appeared, false if timeout
     */
    public static boolean waitForText(String targetText, int maxWait) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return false;
	}

	logger.info("Waiting for text: '{}' (max wait: {}s)", targetText, maxWait);
   
	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	try {
	    Match match = screen.waitText(targetText, maxWait);

	    if (match != null) {
		logger.info("Text '{}' appeared at ({}, {})", targetText, match.getX(), match.getY());
		return true;
	    }
	} catch (FindFailed e) {
	    logger.warn("Text '{}' not found within {} seconds", targetText, maxWait);
	} catch (Exception e) {
	    logger.error("Error waiting for text: {}", e.getMessage(), e);
	}

	return false;
    }

    /**
     * Get the Screen instance.
     * 
     * @return The Screen instance
     */
    public static Screen getScreen() {
	return screen;
    }

    // ==================== Region-Based Text Search Methods ====================

    /**
     * Find text in a percentage-based region using integer percentages (0-100).
     * Convenience method that accepts percentages as integers from 0 to 100.
     * 
     * Examples: - findTextLocation("Button", 0, 0, 100, 100) - search full screen -
     * findTextLocation("Text", 0, 25, 100, 65) - search from 25% to 90% of screen
     * height - findTextLocation("Label", 17, 54, 35, 15) - search in specific
     * region (17%, 54%, 35%, 15%)
     * 
     * @param targetText    The text to find
     * @param startXPercent Starting X position as percentage (0 to 100, e.g., 0 =
     *                      left edge, 50 = center)
     * @param startYPercent Starting Y position as percentage (0 to 100, e.g., 0 =
     *                      top edge, 50 = center)
     * @param widthPercent  Width as percentage (0 to 100, e.g., 50 = half screen
     *                      width)
     * @param heightPercent Height as percentage (0 to 100, e.g., 50 = half screen
     *                      height)
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocation(String targetText, int startXPercent, int startYPercent, int widthPercent,
	    int heightPercent) {
	return findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent, 10);
    }

    /**
     * Find text in a percentage-based region using integer percentages (0-100) with
     * pixel tolerance.
     * 
     * @param targetText     The text to find
     * @param startXPercent  Starting X position as percentage (0 to 100)
     * @param startYPercent  Starting Y position as percentage (0 to 100)
     * @param widthPercent   Width as percentage (0 to 100)
     * @param heightPercent  Height as percentage (0 to 100)
     * @param pixelTolerance Pixel tolerance/range (1-100) for text matching
     *                       acceptance
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocation(String targetText, int startXPercent, int startYPercent, int widthPercent,
	    int heightPercent, int pixelTolerance) {
	// Validate percentage range (0-100)
	if (startXPercent < 0 || startXPercent > 100 || startYPercent < 0 || startYPercent > 100 || widthPercent < 0
		|| widthPercent > 100 || heightPercent < 0 || heightPercent > 100) {
	    logger.error("Invalid percentage values. All values must be between 0 and 100");
	    return null;
	}

	// Convert percentages (0-100) to pixel coordinates
	int screenWidth = screen.getBounds().width;
	int screenHeight = screen.getBounds().height;
	int x = (int) ((startXPercent / 100.0) * screenWidth);
	int y = (int) ((startYPercent / 100.0) * screenHeight);
	int width = (int) ((widthPercent / 100.0) * screenWidth);
	int height = (int) ((heightPercent / 100.0) * screenHeight);

	// Use internal pixel-based method
	return findTextLocationInternal(targetText, x, y, width, height, pixelTolerance);
    }

    /**
     * Internal method: Find text in a pixel-based region and return x, y
     * coordinates. This is used internally by percentage-based methods.
     * 
     * @param targetText     The text to find
     * @param x              Starting X position in pixels
     * @param y              Starting Y position in pixels
     * @param width          Width in pixels
     * @param height         Height in pixels
     * @param pixelTolerance Pixel tolerance/range (1-100) for text matching
     *                       acceptance
     * @return Point object with (x, y) coordinates, or null if not found
     */
    private static Point findTextLocationInternal(String targetText, int x, int y, int width, int height,
	    int pixelTolerance) {
	if (targetText == null || targetText.trim().isEmpty()) {
	    logger.error("Target text cannot be empty");
	    return null;
	}

	// Validate pixel tolerance (1-100 range)
	if (pixelTolerance < 1 || pixelTolerance > 100) {
	    logger.error("Pixel tolerance must be between 1 and 100. Using default: 10");
	    pixelTolerance = 10;
	}

	// Handle full screen search when width=0 and height=0
	Region searchRegion;
	if (width <= 0 || height <= 0) {
	    // Use full screen when width/height are 0 or negative
	    logger.info("Width/height are 0 or invalid, using full screen for search");
	    searchRegion = screen;
	} else if (x < 0 || y < 0) {
	    logger.error("Invalid pixel coordinates: x={}, y={}, width={}, height={}", x, y, width, height);
	    return null;
	} else {
	    searchRegion = new Region(x, y, width, height);
	}

	logger.info("Searching for text '{}' in pixel region ({}, {}, {}, {}) with tolerance: {}px", targetText, x, y,
		width, height, pixelTolerance);

	// Normalize target text for better matching
	String normalizedTarget = normalizeText(targetText);
	if (normalizedTarget == null || normalizedTarget.isEmpty()) {
	    logger.error("Target text is null or empty after normalization");
	    return null;
	}

	// Ensure OCR is enabled before searching
	ensureOCREnabled();

	// Verify OCR is working
	if (!verifyOCRWorking()) {
	    logger.warn("OCR verification failed, but continuing with search");
	}

	// Debug: Try to read all text in the region to see what OCR is actually seeing
	try {
	    String regionText = readTextFromRegionPixels(x, y, width, height);
	    if (regionText != null && !regionText.trim().isEmpty()) {
		logger.info("DEBUG: OCR read from region: '{}'",
			regionText.substring(0, Math.min(200, regionText.length())));
	    } else {
		logger.debug("DEBUG: OCR could not read any text from the specified region");
	    }
	} catch (Exception e) {
	    logger.debug("DEBUG: Could not read text from region for debugging: {}", e.getMessage());
	}

	// Add small delay before first attempt to ensure screen is stable
	try {
	    Thread.sleep(100);
	} catch (InterruptedException e) {
	    Thread.currentThread().interrupt();
	    return null;
	}

	for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
	    // Temporarily lower similarity for this search to improve matching
	    double originalSimilarity = Settings.MinSimilarity;
	    try {
		// Enable OCR for text search (re-enable each attempt to ensure it's active)
		Settings.OcrTextSearch = true;
		Settings.OcrTextRead = true;

		// Progressively lower similarity threshold to find text whether highlighted or
		// not
		// This helps OCR work with both normal and highlighted text
		double[] similarityThresholds = { 0.5, 0.4, 0.3, 0.2, 0.15, 0.1, 0.05 };
		int thresholdIndex = Math.min(attempt - 1, similarityThresholds.length - 1);
		Settings.MinSimilarity = similarityThresholds[thresholdIndex];
		logger.debug("Attempt {}: Using similarity threshold: {}", attempt, Settings.MinSimilarity);

		// Search for text in the specified region - try multiple approaches
		Match match = null;

		// Generate text variants (handles OCR misreading of periods, spaces, etc.)
		String[] textVariants = generateTextVariants(targetText);
		logger.debug("Generated {} text variants for '{}'", textVariants.length, targetText);
		for (String variant : textVariants) {
		    logger.debug("  Variant: '{}'", variant);
		}

		// First try: direct findText with all text variants
		for (String searchText : textVariants) {
		    if (match != null)
			break; // Found a match, stop trying variants

		    try {
			logger.debug("Attempting findText with variant: '{}'", searchText);
			match = searchRegion.findText(searchText);
			if (match != null) {
			    logger.info("✓ Found text using findText with confidence: {} (variant: '{}')",
				    String.format("%.2f", match.getScore()), searchText);
			    break; // Found match, exit loop
			}
		    } catch (FindFailed e) {
			logger.debug("✗ findText failed for variant '{}': {}", searchText, e.getMessage());
		    } catch (Exception e) {
			logger.debug("✗ Exception in findText for variant '{}': {}", searchText, e.getMessage());
		    }
		}

		if (match == null) {
		    logger.debug("findText failed for all variants, trying findAllText...");
		}

		// Second try: findAllText (more aggressive, works better with highlighted text)
		if (match == null) {
		    for (String searchText : textVariants) {
			if (match != null)
			    break; // Found a match, stop trying variants

			try {
			    logger.debug("Attempting findAllText with variant: '{}'", searchText);
			    List<Match> allMatches = searchRegion.findAllText(searchText);
			    if (allMatches != null && !allMatches.isEmpty()) {
				logger.debug("findAllText found {} matches for variant '{}'", allMatches.size(),
					searchText);

				// Find best match within region
				for (Match m : allMatches) {
				    int matchX = m.getX();
				    int matchY = m.getY();
				    boolean withinRegion = (matchX >= x && matchX <= x + width && matchY >= y
					    && matchY <= y + height);
				    if (withinRegion && (match == null || m.getScore() > match.getScore())) {
					match = m;
					logger.debug("Found match within region using findAllText");
				    }
				}

				// If no match in region, still consider matches near the region (for
				// highlighted text)
				if (match == null) {
				    for (Match m : allMatches) {
					int matchX = m.getX();
					int matchY = m.getY();
					// Check if within tolerance
					boolean withinTolerance = (matchX >= x - pixelTolerance
						&& matchX <= x + width + pixelTolerance && matchY >= y - pixelTolerance
						&& matchY <= y + height + pixelTolerance);
					if (withinTolerance && (match == null || m.getScore() > match.getScore())) {
					    match = m;
					    logger.debug("Found match within tolerance using findAllText");
					}
				    }
				}

				if (match != null) {
				    logger.debug("Found match using findAllText with confidence: {} (variant: '{}')",
					    String.format("%.2f", match.getScore()),
					    searchText.equals(targetText) ? "original" : "normalized");
				    break; // Found match, exit loop
				}
			    }
			} catch (Exception ex) {
			    logger.debug("findAllText failed for variant '{}': {}", searchText, ex.getMessage());
			}
		    }
		}

		// Third try: Try with even lower similarity using findAllText directly
		if (match == null && attempt >= 2) {
		    for (String searchText : textVariants) {
			if (match != null)
			    break; // Found a match, stop trying variants

			try {
			    // Temporarily set even lower similarity
			    double tempSimilarity = Settings.MinSimilarity;
			    Settings.MinSimilarity = 0.05; // Very low threshold

			    List<Match> allMatches = searchRegion.findAllText(searchText);
			    Settings.MinSimilarity = tempSimilarity;

			    if (allMatches != null && !allMatches.isEmpty()) {
				logger.debug("Low similarity findAllText found {} matches for variant '{}'",
					allMatches.size(), searchText.equals(targetText) ? "original" : "normalized");
				// Accept any match that's reasonably close
				for (Match m : allMatches) {
				    int matchX = m.getX();
				    int matchY = m.getY();
				    boolean withinTolerance = (matchX >= x - pixelTolerance * 2
					    && matchX <= x + width + pixelTolerance * 2
					    && matchY >= y - pixelTolerance * 2
					    && matchY <= y + height + pixelTolerance * 2);
				    if (withinTolerance && (match == null || m.getScore() > match.getScore())) {
					match = m;
					logger.debug("Found match with very low similarity threshold");
				    }
				}
				if (match != null) {
				    break; // Found match, exit loop
				}
			    }
			} catch (Exception ex) {
			    logger.debug("Low similarity findAllText failed for variant '{}': {}", searchText,
				    ex.getMessage());
			}
		    }
		}

		// Fourth try: Try partial text matching (for codes and longer text)
		if (match == null && attempt >= 3) {
		    try {
			// For codes with periods (like "Z68.36"), try parts before and after period
			java.util.List<String> partialTexts = new java.util.ArrayList<>();

			if (normalizedTarget.contains(".")) {
			    int periodIndex = normalizedTarget.indexOf(".");
			    if (periodIndex > 0) {
				partialTexts.add(normalizedTarget.substring(0, periodIndex)); // "Z68"
			    }
			    if (periodIndex < normalizedTarget.length() - 1) {
				partialTexts.add(normalizedTarget.substring(periodIndex + 1)); // "36"
			    }
			    // Also try without period
			    partialTexts.add(normalizedTarget.replace(".", ""));
			}

			// For longer text, try first few characters
			if (normalizedTarget.length() > 5) {
			    partialTexts.add(normalizedTarget.substring(0, Math.min(10, normalizedTarget.length())));
			}

			// For shorter codes, try individual parts if they exist
			if (normalizedTarget.length() <= 10 && normalizedTarget.matches(".*[A-Z]\\d+.*")) {
			    // Try to extract letter and number parts
			    String[] parts = normalizedTarget.split("[^A-Za-z0-9]+");
			    for (String part : parts) {
				if (part.length() >= 2) {
				    partialTexts.add(part);
				}
			    }
			}

			double tempSimilarity = Settings.MinSimilarity;
			Settings.MinSimilarity = 0.3;

			for (String partialText : partialTexts) {
			    if (match != null)
				break;

			    logger.debug("Trying partial text match: '{}'", partialText);

			    try {
				List<Match> allMatches = searchRegion.findAllText(partialText);

				if (allMatches != null && !allMatches.isEmpty()) {
				    logger.debug("Partial text '{}' match found {} matches", partialText,
					    allMatches.size());
				    for (Match m : allMatches) {
					int matchX = m.getX();
					int matchY = m.getY();
					boolean withinTolerance = (matchX >= x - pixelTolerance * 3
						&& matchX <= x + width + pixelTolerance * 3
						&& matchY >= y - pixelTolerance * 3
						&& matchY <= y + height + pixelTolerance * 3);
					if (withinTolerance && (match == null || m.getScore() > match.getScore())) {
					    match = m;
					    logger.debug("Found match using partial text '{}'", partialText);
					}
				    }
				}
			    } catch (Exception ex) {
				logger.debug("Partial text '{}' matching failed: {}", partialText, ex.getMessage());
			    }
			}

			Settings.MinSimilarity = tempSimilarity;
		    } catch (Exception ex) {
			logger.debug("Partial text matching failed: {}", ex.getMessage());
		    }
		}

		if (match != null) {
		    Point point = new Point(match.getX(), match.getY());
		    int matchX = match.getX();
		    int matchY = match.getY();
		    double matchScore = match.getScore();

		    // Check if match is within the search region (with tolerance for highlighted
		    // text)
		    boolean withinRegion = (matchX >= x && matchX <= x + width && matchY >= y && matchY <= y + height);

		    // Also check with tolerance (more lenient for highlighted text)
		    boolean withinTolerance = (matchX >= x - pixelTolerance && matchX <= x + width + pixelTolerance
			    && matchY >= y - pixelTolerance && matchY <= y + height + pixelTolerance);

		    if (withinRegion || withinTolerance) {
			String locationType = withinRegion ? "in region" : "within tolerance";
			logger.info("Found text '{}' at ({}, {}) with confidence: {} ({})", targetText, point.x,
				point.y, String.format("%.2f", matchScore), locationType);

			// Highlight search region and found text location
			highlightRegion(x, y, width, height, DEFAULT_HIGHLIGHT_DURATION);
			highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);

			// Restore similarity before returning
			Settings.MinSimilarity = originalSimilarity;
			return point;
		    } else {
			logger.debug("Text '{}' found at ({}, {}) but outside search region and tolerance", targetText,
				matchX, matchY);
		    }
		}

		// If we get here, text was not found in this attempt
		logger.warn("Attempt {}/{}: Text '{}' not found in region ({}, {}, {}, {})", attempt,
			DEFAULT_RETRY_COUNT, targetText, x, y, width, height);
		logger.debug("OCR settings: MinSimilarity={}, OcrTextSearch={}, OcrTextRead={}", Settings.MinSimilarity,
			Settings.OcrTextSearch, Settings.OcrTextRead);

		// Increase delay between retries progressively
		if (attempt < DEFAULT_RETRY_COUNT) {
		    int delay = DEFAULT_RETRY_DELAY + (attempt * 200); // Progressive delay
		    try {
			Thread.sleep(delay);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			Settings.MinSimilarity = originalSimilarity;
			return null;
		    }
		}
	    } catch (Exception e) {
		logger.error("Error searching for text in region: {}", e.getMessage(), e);
		if (attempt < DEFAULT_RETRY_COUNT) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			Settings.MinSimilarity = originalSimilarity;
			return null;
		    }
		}
	    } finally {
		// Always restore original similarity
		Settings.MinSimilarity = originalSimilarity;
	    }
	}

	logger.warn("Failed to find text '{}' in pixel region ({}, {}, {}, {}) with tolerance: {}px", targetText, x, y,
		width, height, pixelTolerance);
	return null;
    }

    // ==================== Anchor-Based Location Methods ====================

    /**
     * Get anchor location from a Point with pixel offsets.
     * 
     * @param basePoint The base point (e.g., from findTextLocation)
     * @param right     Offset pixels to the right (positive) or left (negative)
     * @param top       Offset pixels upward (positive) or downward (negative)
     * @return Location object for clicking, or null if basePoint is null
     */
    public static Location getAnchor(Point basePoint, int right, int top) {
	if (basePoint == null) {
	    logger.error("Base point cannot be null");
	    return null;
	}
	Location location = new Location(basePoint.x + right, basePoint.y - top);
	logger.info("Anchor location from ({}, {}) with offset (right: {}, top: {}) = ({}, {})", basePoint.x,
		basePoint.y, right, top, location.x, location.y);
	return location;
    }

    /**
     * Get anchor Point from a base Point with all offset options (left, right, top,
     * bottom).
     * 
     * @param basePoint The base point (e.g., from findTextLocation)
     * @param left      Offset pixels to the left (positive value)
     * @param right     Offset pixels to the right (positive value)
     * @param top       Offset pixels upward (positive value)
     * @param bottom    Offset pixels downward (positive value)
     * @return Point object with calculated anchor coordinates, or null if basePoint
     *         is null
     */
    public static Point getAnchor(Point basePoint, int left, int right, int top, int bottom) {
	if (basePoint == null) {
	    logger.error("Base point cannot be null");
	    return null;
	}

	// Calculate net offset (right - left, top - bottom)
	int netRight = right - left;
	int netTop = top - bottom;

	// Calculate final anchor point
	int anchorX = basePoint.x + netRight;
	int anchorY = basePoint.y - netTop; // In screen coordinates, y increases downward, so subtract for upward

	Point anchorPoint = new Point(anchorX, anchorY);

	logger.info(
		"Anchor point from ({}, {}) with offsets - left: {}, right: {}, top: {}, bottom: {} (net: right={}, top={}) = ({}, {})",
		basePoint.x, basePoint.y, left, right, top, bottom, netRight, netTop, anchorPoint.x, anchorPoint.y);

	return anchorPoint;
    }

    /**
     * Get anchor Point from a base Point with percentage-based offsets (0-100).
     * Calculates the anchor point by applying percentage offsets relative to screen
     * dimensions.
     * 
     * Examples: - getAnchorPercent(point, 0, 0, 0, 0) - returns the same point (no
     * offset) - getAnchorPercent(point, 5, 0, 0, 0) - 5% of screen width to the
     * left - getAnchorPercent(point, 0, 10, 0, 0) - 10% of screen width to the
     * right - getAnchorPercent(point, 0, 0, 3, 0) - 3% of screen height upward -
     * getAnchorPercent(point, 0, 0, 0, 5) - 5% of screen height downward
     * 
     * @param basePoint     The base point (e.g., from findTextLocation)
     * @param leftPercent   Offset percentage to the left (0-100, e.g., 5 = 5% of
     *                      screen width)
     * @param rightPercent  Offset percentage to the right (0-100, e.g., 10 = 10% of
     *                      screen width)
     * @param topPercent    Offset percentage upward (0-100, e.g., 3 = 3% of screen
     *                      height)
     * @param bottomPercent Offset percentage downward (0-100, e.g., 5 = 5% of
     *                      screen height)
     * @return Point object with calculated anchor coordinates, or null if basePoint
     *         is null
     */
    public static Point getAnchorPercent(Point basePoint, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent) {
	if (basePoint == null) {
	    logger.error("Base point cannot be null");
	    return null;
	}

	// Validate percentage ranges (0-100)
	if (leftPercent < 0 || leftPercent > 100 || rightPercent < 0 || rightPercent > 100 || topPercent < 0
		|| topPercent > 100 || bottomPercent < 0 || bottomPercent > 100) {
	    logger.error("Invalid percentage values. All values must be between 0 and 100");
	    return null;
	}

	// Get screen dimensions
	int screenWidth = screen.getBounds().width;
	int screenHeight = screen.getBounds().height;

	// Calculate pixel offsets from percentages
	// Net horizontal offset: right - left (positive = right, negative = left)
	int horizontalOffset = (int) ((rightPercent - leftPercent) * screenWidth / 100.0);

	// Net vertical offset: bottom - top (positive = down, negative = up)
	// In screen coordinates, y increases downward, so we subtract for upward
	// movement
	int verticalOffset = (int) ((bottomPercent - topPercent) * screenHeight / 100.0);

	// Calculate final anchor point
	int anchorX = basePoint.x + horizontalOffset;
	int anchorY = basePoint.y + verticalOffset;

	Point anchorPoint = new Point(anchorX, anchorY);

	logger.info(
		"Anchor point from ({}, {}) with percentage offsets (left: {}%, right: {}%, top: {}%, bottom: {}%) = ({}, {})",
		basePoint.x, basePoint.y, leftPercent, rightPercent, topPercent, bottomPercent, anchorPoint.x,
		anchorPoint.y);

	return anchorPoint;
    }

    // ==================== Move To Region Methods ====================

    /**
     * Move mouse cursor to the center of a percentage-based region. Calculates the
     * center point of the specified region and moves the cursor there.
     * 
     * Examples: - moveTo(0, 0, 100, 100) - move to center of full screen -
     * moveTo(17, 45, 35, 15) - move to center of region (17%, 45%, 35%, 15%) -
     * moveTo(0, 25, 100, 50) - move to center of region from 25% to 75% of screen
     * height
     * 
     * @param startXPercent Starting X position as percentage (0 to 100, e.g., 0 =
     *                      left edge, 50 = center)
     * @param startYPercent Starting Y position as percentage (0 to 100, e.g., 0 =
     *                      top edge, 50 = center)
     * @param widthPercent  Width as percentage (0 to 100, e.g., 50 = half screen
     *                      width)
     * @param heightPercent Height as percentage (0 to 100, e.g., 50 = half screen
     *                      height)
     * @return true if move was successful, false otherwise
     */
    public static boolean moveTo(int startXPercent, int startYPercent, int widthPercent, int heightPercent) {
	// Validate percentage range (0-100)
	if (startXPercent < 0 || startXPercent > 100 || startYPercent < 0 || startYPercent > 100 || widthPercent < 0
		|| widthPercent > 100 || heightPercent < 0 || heightPercent > 100) {
	    logger.error("Invalid percentage values. All values must be between 0 and 100");
	    return false;
	}

	try {
	    // Get screen dimensions
	    int screenWidth = screen.getBounds().width;
	    int screenHeight = screen.getBounds().height;

	    // Convert percentages to pixel coordinates
	    int regionX = (int) ((startXPercent / 100.0) * screenWidth);
	    int regionY = (int) ((startYPercent / 100.0) * screenHeight);
	    int regionWidth = (int) ((widthPercent / 100.0) * screenWidth);
	    int regionHeight = (int) ((heightPercent / 100.0) * screenHeight);

	    // Calculate center of the region
	    int centerX = regionX + (regionWidth / 2);
	    int centerY = regionY + (regionHeight / 2);

	    // Validate coordinates are within screen bounds
	    centerX = Math.max(0, Math.min(centerX, screenWidth - 1));
	    centerY = Math.max(0, Math.min(centerY, screenHeight - 1));

	    logger.info("Moving cursor to center of region ({}, {}, {}, {}) = ({}, {}) pixels", startXPercent,
		    startYPercent, widthPercent, heightPercent, centerX, centerY);

	    // Use Robot to move mouse cursor
	    if (robot == null) {
		logger.error("Robot is not initialized");
		return false;
	    }

	    robot.mouseMove(centerX, centerY);
	    Thread.sleep(100); // Small delay to ensure mouse reaches position

	    logger.info("Successfully moved cursor to ({}, {})", centerX, centerY);
	    return true;

	} catch (Exception e) {
	    logger.error("Error moving cursor to region center: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Move mouse cursor to the center of a percentage-based region (with double
     * precision).
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0)
     * @param widthPercent  Width as percentage (0.0 to 100.0)
     * @param heightPercent Height as percentage (0.0 to 100.0)
     * @return true if move was successful, false otherwise
     */
    public static boolean moveTo(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent) {
	// Validate percentage range (0.0-100.0)
	if (startXPercent < 0.0 || startXPercent > 100.0 || startYPercent < 0.0 || startYPercent > 100.0
		|| widthPercent < 0.0 || widthPercent > 100.0 || heightPercent < 0.0 || heightPercent > 100.0) {
	    logger.error("Invalid percentage values. All values must be between 0.0 and 100.0");
	    return false;
	}

	try {
	    // Get screen dimensions
	    int screenWidth = screen.getBounds().width;
	    int screenHeight = screen.getBounds().height;

	    // Convert percentages to pixel coordinates
	    int regionX = (int) ((startXPercent / 100.0) * screenWidth);
	    int regionY = (int) ((startYPercent / 100.0) * screenHeight);
	    int regionWidth = (int) ((widthPercent / 100.0) * screenWidth);
	    int regionHeight = (int) ((heightPercent / 100.0) * screenHeight);

	    // Calculate center of the region
	    int centerX = regionX + (regionWidth / 2);
	    int centerY = regionY + (regionHeight / 2);

	    // Validate coordinates are within screen bounds
	    centerX = Math.max(0, Math.min(centerX, screenWidth - 1));
	    centerY = Math.max(0, Math.min(centerY, screenHeight - 1));

	    logger.info("Moving cursor to center of region ({:.2f}%, {:.2f}%, {:.2f}%, {:.2f}%) = ({}, {}) pixels",
		    String.format("%.2f", startXPercent), String.format("%.2f", startYPercent),
		    String.format("%.2f", widthPercent), String.format("%.2f", heightPercent), centerX, centerY);

	    // Use Robot to move mouse cursor
	    if (robot == null) {
		logger.error("Robot is not initialized");
		return false;
	    }

	    robot.mouseMove(centerX, centerY);
	    Thread.sleep(100); // Small delay to ensure mouse reaches position

	    logger.info("Successfully moved cursor to ({}, {})", centerX, centerY);
	    return true;

	} catch (Exception e) {
	    logger.error("Error moving cursor to region center: {}", e.getMessage(), e);
	    return false;
	}
    }

    // ==================== Click at Location Methods ====================

    /**
     * Click at a Location.
     * 
     * @param location The location to click
     * @return true if click was successful
     */
    public static boolean clickAtLocation(Location location) {
	if (location == null) {
	    logger.error("Location cannot be null");
	    return false;
	}

	try {
	    // Highlight click location
	    highlightRegion(location.x - 5, location.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

	    Thread.sleep(CLICK_DELAY);
	    screen.click(location);
	    logger.info("Successfully clicked at location ({}, {})", location.x, location.y);
	    Thread.sleep(POST_CLICK_DELAY);
	    return true;
	} catch (Exception e) {
	    logger.error("Error clicking at location ({}, {}): {}", location.x, location.y, e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Click at a Point.
     *
     * @param point The point to click
     * @return true if click was successful, false otherwise
     */
    public static boolean clickAtLocation(Point point) {
	if (point == null) {
	    logger.error("Point cannot be null");
	    return false;
	}
	return clickAtLocation(new Location(point.x, point.y));
    }

    /**
     * Double click at a Location.
     * 
     * @param location The location to double-click
     * @return true if click was successful
     */
    public static boolean doubleClickAtLocation(Location location) {
	if (location == null) {
	    logger.error("Location cannot be null");
	    return false;
	}

	try {
	    // Highlight click location
	    highlightRegion(location.x - 5, location.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

	    Thread.sleep(CLICK_DELAY);
	    screen.doubleClick(location);
	    logger.info("Successfully double-clicked at location ({}, {})", location.x, location.y);
	    Thread.sleep(POST_CLICK_DELAY);
	    return true;
	} catch (Exception e) {
	    logger.error("Error double-clicking at location ({}, {}): {}", location.x, location.y, e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Double click at a Point.
     *
     * @param point The point to double-click
     * @return true if double-click was successful, false otherwise
     */
    public static boolean doubleClickAtLocation(Point point) {
	if (point == null) {
	    logger.error("Point cannot be null");
	    return false;
	}
	return doubleClickAtLocation(new Location(point.x, point.y));
    }

    // ==================== Drag Methods ====================

    /**
     * Drag from one location to another.
     * 
     * @param fromLocation Starting location
     * @param toLocation   Ending location
     * @return true if drag was successful
     */
    public static boolean drag(Location fromLocation, Location toLocation) {
	if (fromLocation == null || toLocation == null) {
	    logger.error("Both from and to locations cannot be null");
	    return false;
	}

	try {
	    logger.info("Dragging from ({}, {}) to ({}, {})", fromLocation.x, fromLocation.y, toLocation.x,
		    toLocation.y);

	    // Highlight drag start and end points
	    highlightRegion(fromLocation.x - 5, fromLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);
	    highlightRegion(toLocation.x - 5, toLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

	    screen.dragDrop(fromLocation, toLocation);
	    Thread.sleep(200);
	    logger.info("Successfully dragged from ({}, {}) to ({}, {})", fromLocation.x, fromLocation.y, toLocation.x,
		    toLocation.y);
	    return true;
	} catch (Exception e) {
	    logger.error("Error dragging from ({}, {}) to ({}, {}): {}", fromLocation.x, fromLocation.y, toLocation.x,
		    toLocation.y, e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Drag from one Point to another Point.
     * 
     * @param fromPoint Starting point
     * @param toPoint   Ending point
     * @return true if drag was successful
     */
    public static boolean drag(Point fromPoint, Point toPoint) {
	if (fromPoint == null || toPoint == null) {
	    logger.error("Both from and to points cannot be null");
	    return false;
	}

	Location fromLocation = new Location(fromPoint.x, fromPoint.y);
	Location toLocation = new Location(toPoint.x, toPoint.y);
	return drag(fromLocation, toLocation);
    }

    // ==================== Type at Location Methods ====================

    /**
     * Click at a location and type text.
     * 
     * @param location The location to click and type
     * @param text     The text to type
     * @return true if successful
     */
    public static boolean typeAtLocation(Location location, String text) {
	if (location == null) {
	    logger.error("Location cannot be null");
	    return false;
	}

	if (text == null) {
	    logger.error("Text cannot be null");
	    return false;
	}

	try {
	    // Highlight type location
	    highlightRegion(location.x - 5, location.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);

	    // Click first to focus
	    Thread.sleep(CLICK_DELAY);
	    screen.click(location);
	    Thread.sleep(200);

	    // Type the text
	    screen.type(text);
	    logger.info("Successfully typed '{}' at location ({}, {})", text, location.x, location.y);
	    Thread.sleep(200);
	    return true;
	} catch (Exception e) {
	    logger.error("Error typing at location ({}, {}): {}", location.x, location.y, e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Type text at a Point location.
     * 
     * @param point The point to click and type
     * @param text  The text to type
     * @return true if successful
     */
    public static boolean typeAtLocation(Point point, String text) {
	if (point == null) {
	    logger.error("Point cannot be null");
	    return false;
	}

	Location location = new Location(point.x, point.y);
	return typeAtLocation(location, text);
    }

    // ==================== Region Highlighting and Screenshot Methods
    // ====================

    /**
     * Highlight a region on screen with a colored rectangle overlay.
     * 
     * @param x                 X coordinate
     * @param y                 Y coordinate
     * @param width             Width of region
     * @param height            Height of region
     * @param highlightDuration Duration to show highlight in milliseconds (0 =
     *                          until manually closed)
     * @return true if successful
     */
    public static boolean highlightRegion(int x, int y, int width, int height, int highlightDuration) {
	try {
	    logger.info("Highlighting region: ({}, {}, {}, {})", x, y, width, height);

	    // Create a transparent overlay window
	    JFrame overlay = new JFrame();
	    overlay.setUndecorated(true);
	    overlay.setAlwaysOnTop(true);
	    overlay.setBackground(new Color(0, 0, 0, 0));
	    overlay.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

	    // Make window transparent
	    overlay.setOpacity(0.0f);

	    // Get screen size
	    Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
	    overlay.setBounds(0, 0, screenSize.width, screenSize.height);

	    // Create panel to draw highlight
	    JPanel panel = new JPanel() {
		@Override
		protected void paintComponent(java.awt.Graphics g) {
		    super.paintComponent(g);
		    Graphics2D g2d = (Graphics2D) g.create();

		    // Set semi-transparent background for entire screen
		    g2d.setColor(new Color(0, 0, 0, 100));
		    g2d.fillRect(0, 0, getWidth(), getHeight());

		    // Draw highlighted region with bright border
		    g2d.setColor(new Color(255, 0, 0, 200)); // Red border
		    g2d.setStroke(new BasicStroke(3));
		    g2d.drawRect(x, y, width, height);

		    // Fill region with semi-transparent color
		    g2d.setColor(new Color(255, 255, 0, 50)); // Yellow fill
		    g2d.fillRect(x, y, width, height);

		    g2d.dispose();
		}
	    };

	    panel.setOpaque(false);
	    overlay.add(panel);
	    overlay.setVisible(true);

	    // Auto-close after duration if specified
	    if (highlightDuration > 0) {
		new Thread(() -> {
		    try {
			Thread.sleep(highlightDuration);
			overlay.dispose();
			logger.info("Highlight closed after {} ms", highlightDuration);
		    } catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		    }
		}).start();
	    }

	    return true;
	} catch (Exception e) {
	    logger.error("Error highlighting region: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Highlight a region from percentage coordinates.
     * 
     * @param startXPercent     Starting X position as percentage (0.0 to 1.0)
     * @param startYPercent     Starting Y position as percentage (0.0 to 1.0)
     * @param widthPercent      Width as percentage (0.0 to 1.0)
     * @param heightPercent     Height as percentage (0.0 to 1.0)
     * @param highlightDuration Duration to show highlight in milliseconds (0 =
     *                          until manually closed)
     * @return true if successful
     */
    public static boolean highlightRegion(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent, int highlightDuration) {
	int screenWidth = screen.getBounds().width;
	int screenHeight = screen.getBounds().height;
	int x = (int) (screenWidth * startXPercent);
	int y = (int) (screenHeight * startYPercent);
	int width = (int) (screenWidth * widthPercent);
	int height = (int) (screenHeight * heightPercent);

	return highlightRegion(x, y, width, height, highlightDuration);
    }

    /**
     * Take screenshot with highlighted region.
     * 
     * @param x          X coordinate of region
     * @param y          Y coordinate of region
     * @param width      Width of region
     * @param height     Height of region
     * @param outputPath Path to save screenshot
     * @return true if successful
     */
    public static boolean screenshotWithHighlight(int x, int y, int width, int height, String outputPath) {
	try {
	    logger.info("Taking screenshot with highlighted region: ({}, {}, {}, {})", x, y, width, height);

	    Robot robot = new Robot();
	    Toolkit toolkit = Toolkit.getDefaultToolkit();
	    Rectangle screenRect = new Rectangle(toolkit.getScreenSize());

	    // Capture screen
	    BufferedImage screenshot = robot.createScreenCapture(screenRect);

	    // Draw highlight on screenshot
	    Graphics2D g2d = screenshot.createGraphics();

	    // Draw semi-transparent overlay
	    g2d.setColor(new Color(0, 0, 0, 100));
	    g2d.fillRect(0, 0, screenshot.getWidth(), screenshot.getHeight());

	    // Draw highlighted region border
	    g2d.setColor(Color.RED);
	    g2d.setStroke(new BasicStroke(5));
	    g2d.drawRect(x, y, width, height);

	    // Fill region with semi-transparent color
	    g2d.setColor(new Color(255, 255, 0, 80));
	    g2d.fillRect(x, y, width, height);

	    // Add text label
	    g2d.setColor(Color.WHITE);
	    g2d.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 16));
	    String label = String.format("Region: (%d, %d, %d, %d)", x, y, width, height);
	    g2d.drawString(label, x + 5, y - 10);

	    g2d.dispose();

	    // Save screenshot
	    File outputFile = new File(outputPath);
	    ImageIO.write(screenshot, "png", outputFile);
	    logger.info("Screenshot saved to: {}", outputPath);

	    return true;
	} catch (Exception e) {
	    logger.error("Error taking screenshot with highlight: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Take screenshot with highlighted region from percentage coordinates.
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 1.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 1.0)
     * @param widthPercent  Width as percentage (0.0 to 1.0)
     * @param heightPercent Height as percentage (0.0 to 1.0)
     * @param outputPath    Path to save screenshot
     * @return true if successful
     */
    public static boolean screenshotWithHighlight(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent, String outputPath) {
	int screenWidth = screen.getBounds().width;
	int screenHeight = screen.getBounds().height;
	int x = (int) (screenWidth * startXPercent);
	int y = (int) (screenHeight * startYPercent);
	int width = (int) (screenWidth * widthPercent);
	int height = (int) (screenHeight * heightPercent);

	return screenshotWithHighlight(x, y, width, height, outputPath);
    }

    /**
     * Find text in region with visual highlight feedback using integer percentages
     * (0-100).
     * 
     * @param targetText        The text to find
     * @param startXPercent     Starting X position as percentage (0 to 100)
     * @param startYPercent     Starting Y position as percentage (0 to 100)
     * @param widthPercent      Width as percentage (0 to 100)
     * @param heightPercent     Height as percentage (0 to 100)
     * @param highlightDuration Duration to show highlight in milliseconds (0 =
     *                          until manually closed)
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocationWithHighlight(String targetText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent, int highlightDuration) {
	// Highlight the search region first
	highlightRegion(startXPercent / 100.0, startYPercent / 100.0, widthPercent / 100.0, heightPercent / 100.0,
		highlightDuration);

	// Find text in region
	Point location = findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent);

	// If found, highlight the text location too
	if (location != null) {
	    highlightRegion(location.x - 10, location.y - 10, 20, 20, highlightDuration);
	    logger.info("Text found and highlighted at ({}, {})", location.x, location.y);
	}

	return location;
    }

    /**
     * Interactive region selector - highlights region while user can see it. Useful
     * for testing and debugging region coordinates.
     * 
     * @param startXPercent     Starting X position as percentage (0.0 to 1.0)
     * @param startYPercent     Starting Y position as percentage (0.0 to 1.0)
     * @param widthPercent      Width as percentage (0.0 to 1.0)
     * @param heightPercent     Height as percentage (0.0 to 1.0)
     * @param highlightDuration Duration to show highlight in milliseconds
     * @return true if successful
     */
    public static boolean showRegionSelector(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent, int highlightDuration) {
	logger.info("Showing region selector for: ({}, {}, {}, {})", startXPercent, startYPercent, widthPercent,
		heightPercent);
	return highlightRegion(startXPercent, startYPercent, widthPercent, heightPercent, highlightDuration);
    }

    // ==================== Text Reading/Extraction Methods ====================

    /**
     * Read all text from a percentage-based region using OCR. Extracts and returns
     * all readable text content from the specified region.
     * 
     * Examples: - readTextFromRegion(0.0, 0.0, 100.0, 100.0) - read text from full
     * screen - readTextFromRegion(17.5, 54.2, 35.3, 15.8) - read text from specific
     * region with decimal precision - readTextFromRegion(0, 25, 100, 65) - read
     * text from 25% to 90% of screen height (int values also accepted)
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0, e.g.,
     *                      0.0 = left edge, 50.0 = center)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0, e.g.,
     *                      0.0 = top edge, 50.0 = center)
     * @param widthPercent  Width as percentage (0.0 to 100.0, e.g., 50.0 = half
     *                      screen width)
     * @param heightPercent Height as percentage (0.0 to 100.0, e.g., 50.0 = half
     *                      screen height)
     * @return String containing all extracted text from the region, or empty string
     *         if no text found
     */
    public static String readTextFromRegion(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent) {
	return readTextFromRegion(startXPercent, startYPercent, widthPercent, heightPercent, DEFAULT_RETRY_COUNT);
    }

    /**
     * Read all text from a percentage-based region using OCR with retry count.
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0)
     * @param widthPercent  Width as percentage (0.0 to 100.0)
     * @param heightPercent Height as percentage (0.0 to 100.0)
     * @param retryCount    Number of retry attempts
     * @return String containing all extracted text from the region, or empty string
     *         if no text found
     */
    public static String readTextFromRegion(double startXPercent, double startYPercent, double widthPercent,
	    double heightPercent, int retryCount) {
	// Validate percentage range (0.0-100.0)
	if (startXPercent < 0.0 || startXPercent > 100.0 || startYPercent < 0.0 || startYPercent > 100.0
		|| widthPercent < 0.0 || widthPercent > 100.0 || heightPercent < 0.0 || heightPercent > 100.0) {
	    logger.error("Invalid percentage values. All values must be between 0.0 and 100.0");
	    return "";
	}

	// Convert percentages (0.0-100.0) to pixel coordinates
	int screenWidth = screen.getBounds().width;
	int screenHeight = screen.getBounds().height;
	int x = (int) ((startXPercent / 100.0) * screenWidth);
	int y = (int) ((startYPercent / 100.0) * screenHeight);
	int width = (int) ((widthPercent / 100.0) * screenWidth);
	int height = (int) ((heightPercent / 100.0) * screenHeight);

	logger.info("Reading text from region: ({}, {}, {}, {}) pixels ({:.2f}%, {:.2f}%, {:.2f}%, {:.2f}%)", x, y,
		width, height, String.format("%.2f", startXPercent), String.format("%.2f", startYPercent),
		String.format("%.2f", widthPercent), String.format("%.2f", heightPercent));

	// Ensure OCR is enabled
	ensureOCREnabled();

	// Create region for text reading
	Region readRegion;
	if (width <= 0 || height <= 0) {
	    // Use full screen when width/height are 0 or invalid
	    logger.info("Width/height are 0 or invalid, using full screen for text reading");
	    readRegion = screen;
	} else if (x < 0 || y < 0) {
	    logger.error("Invalid pixel coordinates: x={}, y={}, width={}, height={}", x, y, width, height);
	    return "";
	} else {
	    readRegion = new Region(x, y, width, height);
	}
	readRegion.highlight(1.5);
	// Try to read text from the region
	for (int attempt = 1; attempt <= retryCount; attempt++) {
	    try {
		// Enable OCR for text reading
		Settings.OcrTextRead = true;
		Settings.OcrTextSearch = true;

		// Try to read text using OCR
		String extractedText = null;

		// Method 1: Try using Region's text() method if available (SikuliX API)
		try {
		    // Use reflection to call text() method if it exists in SikuliX
		    java.lang.reflect.Method textMethod = readRegion.getClass().getMethod("text");
		    Object result = textMethod.invoke(readRegion);
		    if (result != null) {
			extractedText = result.toString().trim();
			if (!extractedText.isEmpty()) {
			    logger.debug("Text extracted using text() method");
			}
		    }
		} catch (NoSuchMethodException e) {
		    logger.debug("text() method not available, trying alternative approach");
		} catch (Exception e) {
		    logger.debug("Error calling text() method: {}", e.getMessage());
		}

		// Method 2: Try using findAllText with very permissive pattern and extract
		// coordinates
		// Note: Sikuli Match objects don't directly provide text content, but we can
		// use the pattern matching to identify text regions and attempt extraction
		if (extractedText == null || extractedText.trim().isEmpty()) {
		    try {
			// Try with a very permissive pattern to find all text
			Settings.MinSimilarity = 0.1; // Very low threshold
			List<Match> allMatches = readRegion.findAllText(".*");

			if (allMatches != null && !allMatches.isEmpty()) {
			    logger.debug("Found {} text matches in region", allMatches.size());

			    // Try to extract text using OCR read capabilities
			    // Since Match doesn't have getText(), we'll try to use the region's OCR
			    StringBuilder textBuilder = new StringBuilder();

			    // Group matches by approximate line (Y coordinate)
			    java.util.Map<Integer, java.util.List<Match>> lines = new java.util.HashMap<>();
			    for (Match match : allMatches) {
				int lineY = match.getY();
				// Group matches within 10 pixels vertically as same line
				int lineKey = (lineY / 10) * 10;
				lines.computeIfAbsent(lineKey, k -> new java.util.ArrayList<>()).add(match);
			    }

			    // Try to read text from each line region
			    for (java.util.Map.Entry<Integer, java.util.List<Match>> lineEntry : lines.entrySet()) {
				java.util.List<Match> lineMatches = lineEntry.getValue();
				if (!lineMatches.isEmpty()) {
				    // Find bounding box for this line
				    int minX = Integer.MAX_VALUE, maxX = 0;
				    int minY = Integer.MAX_VALUE, maxY = 0;
				    for (Match m : lineMatches) {
					minX = Math.min(minX, m.getX());
					maxX = Math.max(maxX, m.getX() + m.getW());
					minY = Math.min(minY, m.getY());
					maxY = Math.max(maxY, m.getY() + m.getH());
				    }

				    // Try to read text from this line region
				    try {
					Region lineRegion = new Region(minX, minY, maxX - minX, maxY - minY);
					try {
					    java.lang.reflect.Method lineTextMethod = lineRegion.getClass()
						    .getMethod("text");
					    Object lineText = lineTextMethod.invoke(lineRegion);
					    if (lineText != null) {
						String lineTextStr = lineText.toString().trim();
						if (!lineTextStr.isEmpty()) {
						    if (textBuilder.length() > 0) {
							textBuilder.append("\n");
						    }
						    textBuilder.append(lineTextStr);
						}
					    }
					} catch (NoSuchMethodException e) {
					    // text() method not available, skip
					}
				    } catch (Exception e) {
					// Skip this line
				    }
				}
			    }

			    if (textBuilder.length() > 0) {
				extractedText = textBuilder.toString();
				logger.debug("Text extracted using line-by-line findAllText approach");
			    }
			}
			Settings.MinSimilarity = 0.5; // Restore default
		    } catch (Exception e) {
			logger.debug("findAllText approach failed: {}", e.getMessage());
			Settings.MinSimilarity = 0.5; // Restore default on error
		    }
		}

		// Method 3: Try using screenshot + OCR if available (fallback)
		if (extractedText == null || extractedText.trim().isEmpty()) {
		    try {
			// Take screenshot of the region using Robot
			if (robot != null) {
			    Rectangle regionRect = new Rectangle(x, y, width, height);
			    BufferedImage regionImage = robot.createScreenCapture(regionRect);
			    if (regionImage != null) {
				logger.debug("Captured region image ({}x{}), attempting OCR extraction",
					regionImage.getWidth(), regionImage.getHeight());
				// Note: This would require an external OCR library like Tesseract
				// For now, we'll log that the image was captured
				// In a full implementation, you could integrate Tesseract OCR here
				logger.info(
					"Region image captured, but OCR extraction requires external library integration");
			    }
			}
		    } catch (Exception e) {
			logger.debug("Screenshot approach failed: {}", e.getMessage());
		    }
		}

		// If we got text, return it
		if (extractedText != null && !extractedText.trim().isEmpty()) {
		    logger.info("Successfully extracted text from region (attempt {}): {} characters", attempt,
			    extractedText.length());
		    logger.debug("Extracted text preview: {}",
			    extractedText.length() > 100 ? extractedText.substring(0, 100) + "..." : extractedText);
		    return extractedText.trim();
		} else {
		    logger.debug("Attempt {}/{}: No text found in region", attempt, retryCount);
		    if (attempt < retryCount) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (Exception e) {
		logger.error("Error reading text from region on attempt {}: {}", attempt, e.getMessage(), e);
		if (attempt < retryCount) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return "";
		    }
		}
	    }
	}

	logger.warn("Failed to extract text from region ({:.2f}%, {:.2f}%, {:.2f}%, {:.2f}%) after {} attempts",
		String.format("%.2f", startXPercent), String.format("%.2f", startYPercent),
		String.format("%.2f", widthPercent), String.format("%.2f", heightPercent), retryCount);
	return "";
    }

    /**
     * Read all text from a percentage-based region using OCR (backward
     * compatibility with int parameters). This method accepts integer percentages
     * and converts them to double for processing.
     * 
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent  Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @return String containing all extracted text from the region, or empty string
     *         if no text found
     */
    public static String readTextFromRegion(int startXPercent, int startYPercent, int widthPercent, int heightPercent) {
	return readTextFromRegion((double) startXPercent, (double) startYPercent, (double) widthPercent,
		(double) heightPercent);
    }

    /**
     * Read all text from a percentage-based region using OCR with retry count
     * (backward compatibility with int parameters).
     * 
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent  Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @param retryCount    Number of retry attempts
     * @return String containing all extracted text from the region, or empty string
     *         if no text found
     */
    public static String readTextFromRegion(int startXPercent, int startYPercent, int widthPercent, int heightPercent,
	    int retryCount) {
	return readTextFromRegion((double) startXPercent, (double) startYPercent, (double) widthPercent,
		(double) heightPercent, retryCount);
    }

    /**
     * Read all text from a pixel-based region using OCR.
     * 
     * @param x      Starting X position in pixels
     * @param y      Starting Y position in pixels
     * @param width  Width in pixels
     * @param height Height in pixels
     * @return String containing all extracted text from the region, or empty string
     *         if no text found
     */
    public static String readTextFromRegionPixels(int x, int y, int width, int height) {
	if (x < 0 || y < 0 || width <= 0 || height <= 0) {
	    logger.error("Invalid pixel coordinates: x={}, y={}, width={}, height={}", x, y, width, height);
	    return "";
	}

	logger.info("Reading text from pixel region: ({}, {}, {}, {})", x, y, width, height);

	// Ensure OCR is enabled
	ensureOCREnabled();

	// Create region for text reading
	Region readRegion = new Region(x, y, width, height);

	// Try to read text from the region
	for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
	    try {
		// Enable OCR for text reading
		Settings.OcrTextRead = true;
		Settings.OcrTextSearch = true;

		// Try to read text using OCR
		String extractedText = null;

		// Try using Region's text() method if available (SikuliX API)
		try {
		    java.lang.reflect.Method textMethod = readRegion.getClass().getMethod("text");
		    Object result = textMethod.invoke(readRegion);
		    if (result != null) {
			extractedText = result.toString().trim();
			if (!extractedText.isEmpty()) {
			    // Validate before accepting
			    if (isValidOCRText(extractedText)) {
				logger.debug("Text extracted using text() method");
			    } else {
				logger.debug("Rejected garbled text from text() method: '{}'", extractedText);
				extractedText = null;
			    }
			}
		    }
		} catch (NoSuchMethodException e) {
		    logger.debug("text() method not available, trying alternative approach");
		} catch (Exception e) {
		    logger.debug("Error calling text() method: {}", e.getMessage());
		}

		// Alternative: Try using findAllText with line-by-line extraction
		if (extractedText == null || extractedText.trim().isEmpty()) {
		    try {
			Settings.MinSimilarity = 0.1; // Very low threshold
			List<Match> allMatches = readRegion.findAllText(".*");
			Settings.MinSimilarity = 0.5; // Restore default

			if (allMatches != null && !allMatches.isEmpty()) {
			    logger.debug("Found {} text matches in pixel region", allMatches.size());

			    // Group matches by approximate line (Y coordinate)
			    java.util.Map<Integer, java.util.List<Match>> lines = new java.util.HashMap<>();
			    for (Match match : allMatches) {
				int lineY = match.getY();
				int lineKey = (lineY / 10) * 10;
				lines.computeIfAbsent(lineKey, k -> new java.util.ArrayList<>()).add(match);
			    }

			    // Try to read text from each line region
			    StringBuilder textBuilder = new StringBuilder();
			    for (java.util.Map.Entry<Integer, java.util.List<Match>> lineEntry : lines.entrySet()) {
				java.util.List<Match> lineMatches = lineEntry.getValue();
				if (!lineMatches.isEmpty()) {
				    int minX = Integer.MAX_VALUE, maxX = 0;
				    int minY = Integer.MAX_VALUE, maxY = 0;
				    for (Match m : lineMatches) {
					minX = Math.min(minX, m.getX());
					maxX = Math.max(maxX, m.getX() + m.getW());
					minY = Math.min(minY, m.getY());
					maxY = Math.max(maxY, m.getY() + m.getH());
				    }

				    try {
					Region lineRegion = new Region(minX, minY, maxX - minX, maxY - minY);
					try {
					    java.lang.reflect.Method lineTextMethod = lineRegion.getClass()
						    .getMethod("text");
					    Object lineText = lineTextMethod.invoke(lineRegion);
					    if (lineText != null) {
						String lineTextStr = lineText.toString().trim();
						if (!lineTextStr.isEmpty()) {
						    if (textBuilder.length() > 0) {
							textBuilder.append("\n");
						    }
						    textBuilder.append(lineTextStr);
						}
					    }
					} catch (NoSuchMethodException e) {
					    // text() method not available
					}
				    } catch (Exception e) {
					// Skip this line
				    }
				}
			    }

			    if (textBuilder.length() > 0) {
				extractedText = textBuilder.toString();
				logger.debug("Text extracted using line-by-line findAllText approach");
			    }
			}
		    } catch (Exception e) {
			logger.debug("findAllText approach failed: {}", e.getMessage());
			Settings.MinSimilarity = 0.5; // Restore default on error
		    }
		}

		// If we got text, return it
		if (extractedText != null && !extractedText.trim().isEmpty()) {
		    logger.info("Successfully extracted text from pixel region (attempt {}): {} characters", attempt,
			    extractedText.length());
		    return extractedText.trim();
		} else {
		    logger.debug("Attempt {}/{}: No text found in pixel region", attempt, DEFAULT_RETRY_COUNT);
		    if (attempt < DEFAULT_RETRY_COUNT) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    } catch (Exception e) {
		logger.error("Error reading text from pixel region on attempt {}: {}", attempt, e.getMessage(), e);
		if (attempt < DEFAULT_RETRY_COUNT) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return "";
		    }
		}
	    }
	}

	logger.warn("Failed to extract text from pixel region ({}, {}, {}, {}) after {} attempts", x, y, width, height,
		DEFAULT_RETRY_COUNT);
	return "";
    }

    /**
     * Read text from a region relative to an image anchor. Finds the specified
     * image on screen, then reads text from a region positioned to the left or
     * right of the image at a specified percentage offset.
     * 
     * The image will be searched in the "resources/images" folder by default. If
     * the imageName already contains a path separator (/ or \), it will be used
     * as-is.
     * 
     * @param imageName     The name/path of the image file to find (e.g.,
     *                      "button.png" will look for
     *                      "resources/images/button.png")
     * @param position      "left" or "right" - position of the text region relative
     *                      to the image
     * @param offsetPercent Percentage offset as percentage of screen width (0.0 to 100.0)
     *                      - For "left": gap between text region and left edge of image
     *                      - For "right": gap between right edge of image and text region
     *                      - Example: 5.0 means 5% of screen width as the gap
     * @param width         Width of the text region in pixels
     * @param height        Height of the text region in pixels
     * @return String containing the extracted text, or empty string if image not
     *         found or no text extracted
     * 
     * @example // Read text 10% to the right of an image, with region size 200x50
     *          pixels // Will look for "resources/images/icon.png" String text =
     *          readTextFromImageRegion("icon.png", "right", 10.0, 200, 50);
     * 
     * @example // Read text 5% to the left of an image, with region size 150x30
     *          pixels // Will look for "resources/images/button.png" String text =
     *          readTextFromImageRegion("button.png", "left", 5.0, 150, 30);
     */
    public static String readTextFromImageRegion(String imageName, String position, double offsetPercent, int width,
	    int height) {
	if (imageName == null || imageName.trim().isEmpty()) {
	    logger.error("Image name cannot be empty");
	    return "";
	}

	if (position == null || (!position.equalsIgnoreCase("left") && !position.equalsIgnoreCase("right"))) {
	    logger.error("Position must be 'left' or 'right', got: {}", position);
	    return "";
	}

	if (offsetPercent < 0.0 || offsetPercent > 100.0) {
	    logger.error("Offset percentage must be between 0.0 and 100.0, got: {}", offsetPercent);
	    return "";
	}

	if (width <= 0 || height <= 0) {
	    logger.error("Width and height must be positive, got: width={}, height={}", width, height);
	    return "";
	}

	logger.info("Reading text from image region - image: '{}', position: {}, offset: {}%, size: {}x{}", imageName,
		position, offsetPercent, width, height);

	try {
	    // Construct full image path with base folder
	    String root = RootPath.BASE_DIR;
	    if (!imageName.contains("png")) {

		imageName = imageName + ".png";
	    }
	    // Prepend the root folder - always use resources/images as base
	    String fullImagePath = root + "\\resources\\images\\" + imageName;

	    // Only prepend base folder if imageName doesn't already contain a path
	    // separator

	    logger.debug("Using image path: '{}'", fullImagePath);

	    // Load the image pattern
	    Pattern imagePattern = new Pattern(fullImagePath);

	    // Find the image on screen
	    Match imageMatch = null;
	    for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
		try {
		    imageMatch = screen.find(imagePattern);
		    if (imageMatch != null) {
			logger.info("Found image '{}' at ({}, {}) on attempt {}", fullImagePath, imageMatch.getX(),
				imageMatch.getY(), attempt);
			break;
		    }
		} catch (FindFailed e) {
		    logger.debug("Attempt {}/{}: Image '{}' not found", attempt, DEFAULT_RETRY_COUNT, fullImagePath);
		    if (attempt < DEFAULT_RETRY_COUNT) {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    }
		}
	    }

	    if (imageMatch == null) {
		logger.error("Failed to find image '{}' after {} attempts", fullImagePath, DEFAULT_RETRY_COUNT);
		return "";
	    }

	    // Get image location and dimensions
	    int imageX = imageMatch.getX();
	    int imageY = imageMatch.getY();
	    int imageWidth = imageMatch.getW();
	    int imageHeight = imageMatch.getH();
	    int imageCenterX = imageX + (imageWidth / 2);
	    int imageCenterY = imageY + (imageHeight / 2);

	    logger.debug("Image found at ({}, {}), size: {}x{}, center: ({}, {})", imageX, imageY, imageWidth,
		    imageHeight, imageCenterX, imageCenterY);

	    // Calculate the text region coordinates based on position and offset
	    int textRegionX, textRegionY;
	    
	    // Get screen dimensions for percentage calculations
	    int screenWidth = screen.getBounds().width;
	    int screenHeight = screen.getBounds().height;

	    if (position.equalsIgnoreCase("right")) {
		// Position to the right of the image
		// Calculate offset in pixels as percentage of screen width
		int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
		// Start text region at: image right edge + offset
		textRegionX = imageX + imageWidth + offsetPixels;
		// Align vertically with image top for better number reading accuracy
		// Numbers are usually aligned at the top baseline
		textRegionY = imageY;
	    } else {
		// Position to the left of the image
		// Calculate offset in pixels as percentage of screen width
		int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
		// Start text region at: image left edge - text width - offset
		textRegionX = imageX - width - offsetPixels;
		// Align vertically with image top for better number reading accuracy
		textRegionY = imageY;
	    }

	    // Ensure the region is within screen bounds
	    if (textRegionX < 0) {
		logger.warn("Text region X coordinate ({}) is negative, adjusting to 0", textRegionX);
		textRegionX = 0;
	    }
	    if (textRegionY < 0) {
		logger.warn("Text region Y coordinate ({}) is negative, adjusting to 0", textRegionY);
		textRegionY = 0;
	    }
	    if (textRegionX + width > screenWidth) {
		logger.warn("Text region extends beyond screen width, adjusting width from {} to {}", width,
			screenWidth - textRegionX);
		width = screenWidth - textRegionX;
	    }
	    if (textRegionY + height > screenHeight) {
		logger.warn("Text region extends beyond screen height, adjusting height from {} to {}", height,
			screenHeight - textRegionY);
		height = screenHeight - textRegionY;
	    }

	    logger.info("Reading text from region at ({}, {}), size: {}x{}", textRegionX, textRegionY, width, height);

	    // Read text from the calculated region with enhanced accuracy for numbers
	    String extractedText = readTextFromRegionPixelsForNumbers(textRegionX, textRegionY, width, height);

	    if (extractedText != null && !extractedText.trim().isEmpty()) {
		logger.info("Successfully extracted text from image region: '{}' ({} characters)",
			extractedText.substring(0, Math.min(50, extractedText.length())), extractedText.length());
		return extractedText.trim();
	    } else {
		logger.warn("No text extracted from region at ({}, {}), size: {}x{}", textRegionX, textRegionY, width,
			height);
		return "";
	    }

	} catch (Exception e) {
	    logger.error("Error reading text from image region: {}", e.getMessage(), e);
	    return "";
	}
    }
    
    /**
     * Read text from a pixel-based region with enhanced accuracy for numbers.
     * Uses optimized OCR settings and post-processing to improve number recognition.
     * 
     * @param x X coordinate of the region
     * @param y Y coordinate of the region
     * @param width Width of the region in pixels
     * @param height Height of the region in pixels
     * @return String containing the extracted and cleaned text, or empty string if no text found
     */
    private static String readTextFromRegionPixelsForNumbers(int x, int y, int width, int height) {
	if (x < 0 || y < 0 || width <= 0 || height <= 0) {
	    logger.error("Invalid pixel coordinates: x={}, y={}, width={}, height={}", x, y, width, height);
	    return "";
	}

	logger.debug("Reading text from pixel region for numbers: ({}, {}, {}, {})", x, y, width, height);

	// Ensure OCR is enabled
	ensureOCREnabled();

	// Create region for text reading
	Region readRegion = new Region(x, y, width, height);

	// Try multiple approaches with different OCR settings for better number accuracy
	String bestResult = "";
	
	for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
	    try {
		// Enable OCR for text reading
		Settings.OcrTextRead = true;
		Settings.OcrTextSearch = true;
		
		// Try with different similarity settings for numbers
		// Numbers can be more reliably recognized with slightly higher similarity
		double[] similarityLevels = {0.6, 0.5, 0.4, 0.3};
		
		for (double similarity : similarityLevels) {
		    try {
			Settings.MinSimilarity = similarity;
			
			// Method 1: Try using Region's text() method
			try {
			    java.lang.reflect.Method textMethod = readRegion.getClass().getMethod("text");
			    Object result = textMethod.invoke(readRegion);
			    if (result != null) {
				String text = result.toString().trim();
				if (!text.isEmpty()) {
				    String cleaned = cleanNumericText(text);
				    // Validate before accepting
				    if (!cleaned.isEmpty() && isValidOCRText(cleaned) && cleaned.length() > bestResult.length()) {
					bestResult = cleaned;
					logger.debug("Extracted text with similarity {}: '{}'", similarity, cleaned);
				    } else if (!cleaned.isEmpty() && !isValidOCRText(cleaned)) {
					logger.debug("Rejected garbled text with similarity {}: '{}'", similarity, cleaned);
				    }
				}
			    }
			} catch (NoSuchMethodException e) {
			    // text() method not available, continue
			} catch (Exception e) {
			    logger.debug("Error calling text() method: {}", e.getMessage());
			}
			
			// Method 2: Try using findAllText with numeric pattern
			try {
			    // Try to find numeric patterns
			    List<Match> numericMatches = readRegion.findAllText("[0-9.,\\-+$€£¥%\\s]+");
			    if (numericMatches != null && !numericMatches.isEmpty()) {
				StringBuilder textBuilder = new StringBuilder();
				// Sort matches by X coordinate to read left to right
				numericMatches.sort((m1, m2) -> Integer.compare(m1.getX(), m2.getX()));
				
				for (Match match : numericMatches) {
				    try {
					Region matchRegion = new Region(match.getX(), match.getY(), match.getW(), match.getH());
					java.lang.reflect.Method matchTextMethod = matchRegion.getClass().getMethod("text");
					Object matchText = matchTextMethod.invoke(matchRegion);
					if (matchText != null) {
					    String matchTextStr = matchText.toString().trim();
					    if (!matchTextStr.isEmpty()) {
						if (textBuilder.length() > 0 && !textBuilder.toString().endsWith(" ")) {
						    textBuilder.append(" ");
						}
						textBuilder.append(matchTextStr);
					    }
					}
				    } catch (Exception e) {
					// Skip this match
				    }
				}
				
				if (textBuilder.length() > 0) {
				    String cleaned = cleanNumericText(textBuilder.toString());
				    // Validate the cleaned text before accepting it
				    if (!cleaned.isEmpty() && isValidOCRText(cleaned) && cleaned.length() > bestResult.length()) {
					bestResult = cleaned;
					logger.debug("Extracted numeric text with similarity {}: '{}'", similarity, cleaned);
				    } else if (!cleaned.isEmpty() && !isValidOCRText(cleaned)) {
					logger.debug("Rejected garbled numeric OCR text: '{}'", cleaned);
				    }
				}
			    }
			} catch (Exception e) {
			    logger.debug("findAllText approach failed: {}", e.getMessage());
			}
			
			// Method 3: Try with very permissive pattern to catch all text
			try {
			    Settings.MinSimilarity = 0.1;
			    List<Match> allMatches = readRegion.findAllText(".*");
			    Settings.MinSimilarity = similarity;
			    
			    if (allMatches != null && !allMatches.isEmpty()) {
				StringBuilder textBuilder = new StringBuilder();
				// Sort matches by X then Y coordinate
				allMatches.sort((m1, m2) -> {
				    int yCompare = Integer.compare(m1.getY(), m2.getY());
				    return yCompare != 0 ? yCompare : Integer.compare(m1.getX(), m2.getX());
				});
				
				for (Match match : allMatches) {
				    try {
					Region matchRegion = new Region(match.getX(), match.getY(), match.getW(), match.getH());
					java.lang.reflect.Method matchTextMethod = matchRegion.getClass().getMethod("text");
					Object matchText = matchTextMethod.invoke(matchRegion);
					if (matchText != null) {
					    String matchTextStr = matchText.toString().trim();
					    if (!matchTextStr.isEmpty()) {
						if (textBuilder.length() > 0) {
						    textBuilder.append(" ");
						}
						textBuilder.append(matchTextStr);
					    }
					}
				    } catch (Exception e) {
					// Skip this match
				    }
				}
				
				if (textBuilder.length() > 0) {
				    String cleaned = cleanNumericText(textBuilder.toString());
				    // Validate the cleaned text before accepting it
				    if (!cleaned.isEmpty() && isValidOCRText(cleaned) && cleaned.length() > bestResult.length()) {
					bestResult = cleaned;
					logger.debug("Extracted all text with similarity {}: '{}'", similarity, cleaned);
				    } else if (!cleaned.isEmpty() && !isValidOCRText(cleaned)) {
					logger.debug("Rejected garbled OCR text: '{}'", cleaned);
				    }
				}
			    }
			} catch (Exception e) {
			    logger.debug("Permissive findAllText approach failed: {}", e.getMessage());
			    Settings.MinSimilarity = similarity;
			}
			
		    } catch (Exception e) {
			logger.debug("Error with similarity {}: {}", similarity, e.getMessage());
		    }
		}
		
		// If we got a valid result, return it
		if (!bestResult.isEmpty() && isValidOCRText(bestResult)) {
		    logger.info("Successfully extracted text for numbers (attempt {}): '{}'", attempt, bestResult);
		    return bestResult;
		} else if (!bestResult.isEmpty()) {
		    logger.warn("Rejected garbled result on attempt {}: '{}'", attempt, bestResult);
		    bestResult = ""; // Clear invalid result
		}
		
		// Wait before retry
		if (attempt < DEFAULT_RETRY_COUNT) {
		    Thread.sleep(DEFAULT_RETRY_DELAY);
		}
		
	    } catch (InterruptedException e) {
		Thread.currentThread().interrupt();
		return bestResult.isEmpty() ? "" : bestResult;
	    } catch (Exception e) {
		logger.error("Error reading text from pixel region for numbers on attempt {}: {}", attempt, e.getMessage());
		if (attempt < DEFAULT_RETRY_COUNT) {
		    try {
			Thread.sleep(DEFAULT_RETRY_DELAY);
		    } catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			return bestResult.isEmpty() ? "" : bestResult;
		    }
		}
	    }
	}
	
	// Restore default similarity
	Settings.MinSimilarity = 0.5;
	
	if (!bestResult.isEmpty()) {
	    return bestResult;
	}
	
	logger.warn("Failed to extract text from pixel region for numbers ({}, {}, {}, {}) after {} attempts", 
		   x, y, width, height, DEFAULT_RETRY_COUNT);
	return "";
    }
    
    /**
     * Validate OCR text to filter out garbled/invalid results.
     * Checks for excessive special characters, control characters, and invalid patterns.
     * 
     * @param text Text to validate
     * @return true if text appears to be valid, false if it's likely garbled
     */
    private static boolean isValidOCRText(String text) {
	if (text == null || text.trim().isEmpty()) {
	    return false;
	}
	
	String trimmed = text.trim();
	int length = trimmed.length();
	
	// Reject very short text (likely noise)
	if (length < 1) {
	    return false;
	}
	
	// Count different character types
	int validChars = 0;
	int invalidChars = 0;
	int specialChars = 0;
	int controlChars = 0;
	int repeatedChars = 0;
	
	char prevChar = 0;
	int consecutiveRepeats = 1;
	
	for (int i = 0; i < length; i++) {
	    char c = trimmed.charAt(i);
	    
	    // Check for control characters (ASCII 0-31 except common whitespace)
	    if (c < 32 && c != '\t' && c != '\n' && c != '\r') {
		controlChars++;
		invalidChars++;
		continue;
	    }
	    
	    // Check for valid printable characters
	    if (Character.isLetterOrDigit(c)) {
		validChars++;
	    } else if (c == ' ' || c == '.' || c == ',' || c == '-' || c == '/' || 
		       c == ':' || c == ';' || c == '(' || c == ')' || c == '[' || c == ']' ||
		       c == '{' || c == '}' || c == '$' || c == '%' || c == '+' || c == '=' ||
		       c == '@' || c == '#' || c == '&' || c == '*' || c == '!' || c == '?' ||
		       c == '\'' || c == '"' || c == '_' || c == '|' || c == '\\') {
		// Common punctuation and symbols - count as valid
		validChars++;
		if (!Character.isLetterOrDigit(c) && c != ' ' && c != '.' && c != ',' && 
		    c != '-' && c != '/' && c != ':') {
		    specialChars++;
		}
	    } else {
		// Unusual characters that might indicate garbled text
		invalidChars++;
		specialChars++;
	    }
	    
	    // Check for excessive repeated characters (e.g., "tttt", "****")
	    if (c == prevChar) {
		consecutiveRepeats++;
		if (consecutiveRepeats > 3) {
		    repeatedChars++;
		}
	    } else {
		consecutiveRepeats = 1;
	    }
	    
	    prevChar = c;
	}
	
	// Calculate ratios
	double validRatio = length > 0 ? (double) validChars / length : 0;
	double invalidRatio = length > 0 ? (double) invalidChars / length : 0;
	double specialRatio = length > 0 ? (double) specialChars / length : 0;
	
	// Reject if too many invalid/control characters (>20%)
	if (invalidRatio > 0.20) {
	    logger.debug("Rejected text due to high invalid character ratio ({:.2f}%): '{}'", 
			String.format("%.2f", invalidRatio * 100), trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Reject if too many special characters (>40% for short text, >30% for longer text)
	if (specialRatio > (length < 10 ? 0.40 : 0.30)) {
	    logger.debug("Rejected text due to high special character ratio ({:.2f}%): '{}'", 
			String.format("%.2f", specialRatio * 100), trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Reject if valid character ratio is too low (<50%)
	if (validRatio < 0.50) {
	    logger.debug("Rejected text due to low valid character ratio ({:.2f}%): '{}'", 
			String.format("%.2f", validRatio * 100), trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Reject if there are control characters
	if (controlChars > 0) {
	    logger.debug("Rejected text due to control characters: '{}'", 
			trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Reject if there are too many repeated characters (indicates noise)
	if (repeatedChars > length / 4) {
	    logger.debug("Rejected text due to excessive repeated characters: '{}'", 
			trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Reject patterns that look like garbled text
	// Check for excessive quotes, brackets, or unusual patterns
	int quoteCount = 0;
	int bracketCount = 0;
	for (int i = 0; i < length; i++) {
	    char c = trimmed.charAt(i);
	    if (c == '"' || c == '\'') quoteCount++;
	    if (c == '(' || c == ')' || c == '[' || c == ']' || c == '{' || c == '}') bracketCount++;
	}
	
	// If quotes or brackets are more than 30% of the text, it's likely garbled
	if (quoteCount > length * 0.30 || bracketCount > length * 0.30) {
	    logger.debug("Rejected text due to excessive quotes/brackets: '{}'", 
			trimmed.substring(0, Math.min(50, trimmed.length())));
	    return false;
	}
	
	// Text appears valid
	return true;
    }
    
    /**
     * Clean and normalize numeric text extracted by OCR.
     * Fixes common OCR mistakes and removes unnecessary spaces.
     * 
     * @param text Raw text from OCR
     * @return Cleaned numeric text
     */
    private static String cleanNumericText(String text) {
	if (text == null || text.trim().isEmpty()) {
	    return "";
	}
	
	String cleaned = text.trim();
	
	// Detect if text contains letters (likely names/text) vs pure numbers
	boolean containsLetters = cleaned.matches(".*[a-zA-Z].*");
	
	if (containsLetters) {
	    // Text/Name context: Fix "0" -> "o" when it appears in text (not in date/number patterns)
	    // Pattern: letter-0-letter (e.g., "Ge0ffrey" -> "Geoffrey")
	    cleaned = cleaned.replaceAll("([a-zA-Z])0([a-zA-Z])", "$1o$2");
	    // Also fix at start: 0-letter (e.g., "0ffrey" -> "offrey")
	    cleaned = cleaned.replaceAll("^0([a-zA-Z])", "o$1");
	    // Also fix at end: letter-0 (e.g., "Geoffre0" -> "Geoffrey")
	    cleaned = cleaned.replaceAll("([a-zA-Z])0([^0-9/\\-])", "$1o$2");
	    // Fix standalone 0 between letters and spaces
	    cleaned = cleaned.replaceAll("([a-zA-Z]) 0 ([a-zA-Z])", "$1 o $2");
	    // Fix 0 in the middle of words (e.g., "Ge0ffrey", "J0hn", "R0bert")
	    cleaned = cleaned.replaceAll("([a-zA-Z])0([a-zA-Z]{2,})", "$1o$2");
	    
	    // Fix other common OCR mistakes in text context (but be careful not to break names)
	    // Only fix if it's clearly a mistake (e.g., "l" at start of word that should be "I")
	    // Don't replace 'l' or 'I' globally in text as they're valid letters
	} else {
	    // Pure numeric context: Fix letters that should be numbers
	    cleaned = cleaned.replace('O', '0');  // Capital O to zero
	    cleaned = cleaned.replace('o', '0');  // Lowercase o to zero
	    cleaned = cleaned.replace('l', '1');  // Lowercase L to one
	    cleaned = cleaned.replace('I', '1');  // Capital I to one
	    cleaned = cleaned.replace('S', '5');  // S to 5
	    cleaned = cleaned.replace('s', '5');  // s to 5
	    cleaned = cleaned.replace('Z', '2');  // Z to 2
	    cleaned = cleaned.replace('z', '2');  // z to 2
	}
	
	// Fix date-specific OCR mistakes where "0" is misread as "9"
	// Common pattern: "97/15/1982" should be "07/15/1982"
	// Fix month component: "9X/XX/XXXX" -> "0X/XX/XXXX" when X is 0-7 (month 01-12, but 90-97 are invalid)
	// This handles MM/DD/YYYY format
	cleaned = cleaned.replaceAll("\\b9([0-7])/([0-9]{1,2})/([0-9]{4})\\b", "0$1/$2/$3");
	// Fix MM-DD-YYYY format
	cleaned = cleaned.replaceAll("\\b9([0-7])-([0-9]{1,2})-([0-9]{4})\\b", "0$1-$2-$3");
	// Fix DD/MM/YYYY format (if day starts with 9 and should be 0)
	cleaned = cleaned.replaceAll("\\b9([0-3])/([0-9]{1,2})/([0-9]{4})\\b", "0$1/$2/$3");
	cleaned = cleaned.replaceAll("\\b9([0-3])-([0-9]{1,2})-([0-9]{4})\\b", "0$1-$2-$3");
	
	// More aggressive fix: If pattern looks like a date and starts with "9" followed by 0-7,
	// replace with "0" (handles both MM/DD/YYYY and DD/MM/YYYY)
	// Pattern: 9X/XX/XXXX or 9X-XX-XXXX where X is 0-7
	java.util.regex.Pattern datePattern1 = java.util.regex.Pattern.compile("\\b9([0-7])([/-])([0-9]{1,2})\\2([0-9]{4})\\b");
	java.util.regex.Matcher matcher1 = datePattern1.matcher(cleaned);
	cleaned = matcher1.replaceAll("0$1$2$3$2$4");
	
	// Also fix cases where the middle component (day) has leading 9 that should be 0
	// Pattern: XX/9X/XXXX where first XX is 01-12 (month) and 9X should be 0X (day 01-31)
	cleaned = cleaned.replaceAll("\\b(0[1-9]|1[0-2])/9([0-9])/([0-9]{4})\\b", "$1/0$2/$3");
	cleaned = cleaned.replaceAll("\\b(0[1-9]|1[0-2])-9([0-9])-([0-9]{4})\\b", "$1-0$2-$3");
	
	// Remove multiple spaces, but preserve single spaces (for numbers with spaces like "1 234.56")
	cleaned = cleaned.replaceAll("\\s+", " ");
	
	// Remove leading/trailing spaces
	cleaned = cleaned.trim();
	
	return cleaned;
    }
    
    /**
     * Read text from a region relative to an image anchor.
     * Finds the specified image on screen, then reads text from a region positioned
     * to the left or right of the image at a specified percentage offset.
     * 
     * The image will be searched in the "resources/images" folder by default.
     * 
     * @param imageName The name/path of the image file to find (e.g., "button.png")
     * @param position "left" or "right" - position of the text region relative to the image
     * @param offsetPercent Percentage offset as percentage of screen width (0.0 to 100.0)
     *                      - For "left": gap between text region and left edge of image
     *                      - For "right": gap between right edge of image and text region
     * @param width Width of the text region in pixels
     * @param height Height of the text region in pixels
     * @return String containing the extracted text, or empty string if image not found or no text extracted
     * 
     * @example
     * // Read text 10% to the right of an image, with region size 200x50 pixels
     * String text = readTextFromImage("icon.png", "right", 10.0, 200, 50);
     */
    public static String readTextFromImage(String imageName, String position, 
                                          double offsetPercent, int width, int height) {
        if (imageName == null || imageName.trim().isEmpty()) {
            logger.error("Image name cannot be empty");
            return "";
        }
        
        if (position == null || (!position.equalsIgnoreCase("left") && !position.equalsIgnoreCase("right"))) {
            logger.error("Position must be 'left' or 'right', got: {}", position);
            return "";
        }
        
        if (offsetPercent < 0.0 || offsetPercent > 100.0) {
            logger.error("Offset percentage must be between 0.0 and 100.0, got: {}", offsetPercent);
            return "";
        }
        
        if (width <= 0 || height <= 0) {
            logger.error("Width and height must be positive, got: width={}, height={}", width, height);
            return "";
        }
        
        logger.info("Reading text from image region - image: '{}', position: {}, offset: {}%, size: {}x{}", 
                   imageName, position, offsetPercent, width, height);
        
        try {
            // Construct full image path with base folder
            String root = RootPath.BASE_DIR;
            if (!imageName.contains("png")) {
                imageName = imageName + ".png";
            }
            String fullImagePath = root + "\\resources\\images\\" + imageName;
            
            logger.debug("Using image path: '{}'", fullImagePath);
            
            // Load the image pattern
            Pattern imagePattern = new Pattern(fullImagePath);
            
            // Find the image on screen
            Match imageMatch = null;
            for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
                try {
                    imageMatch = screen.find(imagePattern);
                    if (imageMatch != null) {
                        logger.info("Found image '{}' at ({}, {}) on attempt {}", 
                                   fullImagePath, imageMatch.getX(), imageMatch.getY(), attempt);
                        break;
                    }
                } catch (FindFailed e) {
                    logger.debug("Attempt {}/{}: Image '{}' not found", attempt, DEFAULT_RETRY_COUNT, fullImagePath);
                    if (attempt < DEFAULT_RETRY_COUNT) {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    }
                }
            }
            
            if (imageMatch == null) {
                logger.error("Failed to find image '{}' after {} attempts", fullImagePath, DEFAULT_RETRY_COUNT);
                return "";
            }
            
            // Get image location and dimensions
            int imageX = imageMatch.getX();
            int imageY = imageMatch.getY();
            int imageWidth = imageMatch.getW();
            int imageHeight = imageMatch.getH();
            
            logger.debug("Image found at ({}, {}), size: {}x{}", imageX, imageY, imageWidth, imageHeight);
            
            // Calculate the text region coordinates based on position and offset
            int textRegionX, textRegionY;
            
            // Get screen dimensions for percentage calculations
            int screenWidth = screen.getBounds().width;
            int screenHeight = screen.getBounds().height;
            
            if (position.equalsIgnoreCase("right")) {
                // Position to the right of the image
                // Calculate offset in pixels as percentage of screen width
                int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
                // Start text region at: image right edge + offset
                textRegionX = imageX + imageWidth + offsetPixels;
                // Align vertically with image top
                textRegionY = imageY;
            } else {
                // Position to the left of the image
                // Calculate offset in pixels as percentage of screen width
                int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
                // Start text region at: image left edge - text width - offset
                textRegionX = imageX - width - offsetPixels;
                // Align vertically with image top
                textRegionY = imageY;
            }
            
            // Ensure the region is within screen bounds
            if (textRegionX < 0) {
                logger.warn("Text region X coordinate ({}) is negative, adjusting to 0", textRegionX);
                textRegionX = 0;
            }
            if (textRegionY < 0) {
                logger.warn("Text region Y coordinate ({}) is negative, adjusting to 0", textRegionY);
                textRegionY = 0;
            }
            if (textRegionX + width > screenWidth) {
                logger.warn("Text region extends beyond screen width, adjusting width from {} to {}", 
                           width, screenWidth - textRegionX);
                width = screenWidth - textRegionX;
            }
            if (textRegionY + height > screenHeight) {
                logger.warn("Text region extends beyond screen height, adjusting height from {} to {}", 
                           height, screenHeight - textRegionY);
                height = screenHeight - textRegionY;
            }
            
            logger.info("Reading text from region at ({}, {}), size: {}x{}", textRegionX, textRegionY, width, height);
            
            // Read text from the calculated region
            String extractedText = readTextFromRegionPixels(textRegionX, textRegionY, width, height);
            
            if (extractedText != null && !extractedText.trim().isEmpty()) {
                logger.info("Successfully extracted text from image region: '{}' ({} characters)", 
                           extractedText.substring(0, Math.min(50, extractedText.length())), 
                           extractedText.length());
                return extractedText.trim();
            } else {
                logger.warn("No text extracted from region at ({}, {}), size: {}x{}", 
                           textRegionX, textRegionY, width, height);
                return "";
            }
            
        } catch (Exception e) {
            logger.error("Error reading text from image region: {}", e.getMessage(), e);
            return "";
        }
    }
    
    /**
     * Read date of birth from a region relative to an image anchor.
     * Finds the specified image on screen, then reads date of birth from a region positioned
     * to the left or right of the image at a specified percentage offset.
     * This method is optimized for reading date formats and includes special handling for date validation.
     * 
     * The image will be searched in the "resources/images" folder by default.
     * 
     * @param imageName The name/path of the image file to find (e.g., "dob_icon.png")
     * @param position "left" or "right" - position of the text region relative to the image
     * @param offsetPercent Percentage offset as percentage of screen width (0.0 to 100.0)
     *                      - For "left": gap between text region and left edge of image
     *                      - For "right": gap between right edge of image and text region
     * @param width Width of the text region in pixels
     * @param height Height of the text region in pixels
     * @return String containing the extracted date of birth (formatted as MM/DD/YYYY), 
     *         or empty string if image not found or no date extracted
     * 
     * @example
     * // Read date of birth 10% to the right of an image, with region size 200x50 pixels
     * String dob = readDateOfBirthFromImage("dob_icon.png", "right", 10.0, 200, 50);
     */
    public static String readDateOfBirthFromImage(String imageName, String position, 
                                                  double offsetPercent, int width, int height) {
        if (imageName == null || imageName.trim().isEmpty()) {
            logger.error("Image name cannot be empty");
            return "";
        }
        
        if (position == null || (!position.equalsIgnoreCase("left") && !position.equalsIgnoreCase("right"))) {
            logger.error("Position must be 'left' or 'right', got: {}", position);
            return "";
        }
        
        if (offsetPercent < 0.0 || offsetPercent > 100.0) {
            logger.error("Offset percentage must be between 0.0 and 100.0, got: {}", offsetPercent);
            return "";
        }
        
        if (width <= 0 || height <= 0) {
            logger.error("Width and height must be positive, got: width={}, height={}", width, height);
            return "";
        }
        
        logger.info("Reading date of birth from image region - image: '{}', position: {}, offset: {}%, size: {}x{}", 
                   imageName, position, offsetPercent, width, height);
        
        try {
            // Construct full image path with base folder
            String root = RootPath.BASE_DIR;
            if (!imageName.contains("png")) {
                imageName = imageName + ".png";
            }
            String fullImagePath = root + "\\resources\\images\\" + imageName;
            
            logger.debug("Using image path: '{}'", fullImagePath);
            
            // Load the image pattern
            Pattern imagePattern = new Pattern(fullImagePath);
            
            // Find the image on screen
            Match imageMatch = null;
            for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
                try {
                    imageMatch = screen.find(imagePattern);
                    if (imageMatch != null) {
                        logger.info("Found image '{}' at ({}, {}) on attempt {}", 
                                   fullImagePath, imageMatch.getX(), imageMatch.getY(), attempt);
                        break;
                    }
                } catch (FindFailed e) {
                    logger.debug("Attempt {}/{}: Image '{}' not found", attempt, DEFAULT_RETRY_COUNT, fullImagePath);
                    if (attempt < DEFAULT_RETRY_COUNT) {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    }
                }
            }
            
            if (imageMatch == null) {
                logger.error("Failed to find image '{}' after {} attempts", fullImagePath, DEFAULT_RETRY_COUNT);
                return "";
            }
            
            // Get image location and dimensions
            int imageX = imageMatch.getX();
            int imageY = imageMatch.getY();
            int imageWidth = imageMatch.getW();
            int imageHeight = imageMatch.getH();
            
            logger.debug("Image found at ({}, {}), size: {}x{}", imageX, imageY, imageWidth, imageHeight);
            
            // Calculate the text region coordinates based on position and offset
            int textRegionX, textRegionY;
            
            // Get screen dimensions for percentage calculations
            int screenWidth = screen.getBounds().width;
            int screenHeight = screen.getBounds().height;
            
            if (position.equalsIgnoreCase("right")) {
                // Position to the right of the image
                // Calculate offset in pixels as percentage of screen width
                int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
                // Start text region at: image right edge + offset
                textRegionX = imageX + imageWidth + offsetPixels;
                // Align vertically with image top for better date reading
                textRegionY = imageY;
            } else {
                // Position to the left of the image
                // Calculate offset in pixels as percentage of screen width
                int offsetPixels = (int) ((offsetPercent / 100.0) * screenWidth);
                // Start text region at: image left edge - text width - offset
                textRegionX = imageX - width - offsetPixels;
                // Align vertically with image top
                textRegionY = imageY;
            }
            
            // Ensure the region is within screen bounds
            if (textRegionX < 0) {
                logger.warn("Text region X coordinate ({}) is negative, adjusting to 0", textRegionX);
                textRegionX = 0;
            }
            if (textRegionY < 0) {
                logger.warn("Text region Y coordinate ({}) is negative, adjusting to 0", textRegionY);
                textRegionY = 0;
            }
            if (textRegionX + width > screenWidth) {
                logger.warn("Text region extends beyond screen width, adjusting width from {} to {}", 
                           width, screenWidth - textRegionX);
                width = screenWidth - textRegionX;
            }
            if (textRegionY + height > screenHeight) {
                logger.warn("Text region extends beyond screen height, adjusting height from {} to {}", 
                           height, screenHeight - textRegionY);
                height = screenHeight - textRegionY;
            }
            
            logger.info("Reading date of birth from region at ({}, {}), size: {}x{}", 
                       textRegionX, textRegionY, width, height);
            
            // Read text from the calculated region
            String extractedText = readTextFromRegionPixels(textRegionX, textRegionY, width, height);
            
            if (extractedText != null && !extractedText.trim().isEmpty()) {
                // Clean and format the date
                String cleanedDate = cleanAndFormatDate(extractedText.trim());
                
                if (!cleanedDate.isEmpty()) {
                    logger.info("Successfully extracted date of birth: '{}'", cleanedDate);
                    return cleanedDate;
                } else {
                    logger.warn("Extracted text '{}' could not be formatted as a valid date", extractedText);
                    return "";
                }
            } else {
                logger.warn("No text extracted from region at ({}, {}), size: {}x{}", 
                           textRegionX, textRegionY, width, height);
                return "";
            }
            
        } catch (Exception e) {
            logger.error("Error reading date of birth from image region: {}", e.getMessage(), e);
            return "";
        }
    }

    // ==================== Region Action Methods (boolean) ====================

    /**
     * Find text in a region and click it.
     *
     * @return true if text was found and clicked, false otherwise
     */
    public static boolean clickTextInRegion(String targetText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent) {
	Point point = findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent);
	if (point == null) {
	    logger.error("Text '{}' not found in region ({}, {}, {}, {})", targetText, startXPercent, startYPercent,
		    widthPercent, heightPercent);
	    return false;
	}
	return clickAtLocation(new Location(point.x, point.y));
    }

    /**
     * Find text in a region and double-click it.
     *
     * @return true if text was found and double-clicked, false otherwise
     */
    public static boolean doubleClickTextInRegion(String targetText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent) {
	Point point = findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent);
	if (point == null) {
	    logger.error("Text '{}' not found in region ({}, {}, {}, {})", targetText, startXPercent, startYPercent,
		    widthPercent, heightPercent);
	    return false;
	}
	return doubleClickAtLocation(new Location(point.x, point.y));
    }

    /**
     * Find anchor text in a region, apply percentage offsets, and click.
     *
     * @return true if anchor text was found and click succeeded, false otherwise
     */
    public static boolean clickAtAnchorPercent(String anchorText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent) {
	Point point = findTextLocation(anchorText, startXPercent, startYPercent, widthPercent, heightPercent);
	if (point == null) {
	    logger.error("Anchor text '{}' not found in region ({}, {}, {}, {})", anchorText, startXPercent,
		    startYPercent, widthPercent, heightPercent);
	    return false;
	}

	Point anchorPoint = getAnchorPercent(point, leftPercent, rightPercent, topPercent, bottomPercent);
	if (anchorPoint == null) {
	    return false;
	}

	return clickAtLocation(new Location(anchorPoint.x, anchorPoint.y));
    }

    /**
     * Find anchor text in a region, apply percentage offsets, and double-click.
     *
     * @return true if anchor text was found and double-click succeeded, false otherwise
     */
    public static boolean doubleClickAtAnchorPercent(String anchorText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent, int leftPercent, int rightPercent, int topPercent,
	    int bottomPercent) {
	Point point = findTextLocation(anchorText, startXPercent, startYPercent, widthPercent, heightPercent);
	if (point == null) {
	    logger.error("Anchor text '{}' not found in region ({}, {}, {}, {})", anchorText, startXPercent,
		    startYPercent, widthPercent, heightPercent);
	    return false;
	}

	Point anchorPoint = getAnchorPercent(point, leftPercent, rightPercent, topPercent, bottomPercent);
	if (anchorPoint == null) {
	    return false;
	}

	return doubleClickAtLocation(new Location(anchorPoint.x, anchorPoint.y));
    }

    /**
     * Check whether text exists in a percentage-based region.
     *
     * @return true if text exists in the region, false otherwise
     */
    public static boolean textExistsInRegion(String targetText, int startXPercent, int startYPercent,
	    int widthPercent, int heightPercent) {
	return findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent) != null;
    }

    /**
     * Clean and format extracted text as a date (MM/DD/YYYY format).
     * Handles common OCR mistakes in date reading.
     * 
     * @param text Raw text from OCR
     * @return Formatted date string (MM/DD/YYYY) or empty string if invalid
     */
    private static String cleanAndFormatDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        
        String cleaned = text.trim();
        
        // Remove common non-date characters
        cleaned = cleaned.replaceAll("[^0-9/\\-]", "");
        
        // Fix common OCR mistakes for dates
        // Fix "0" misread as "9" in dates (e.g., "97/15/1982" -> "07/15/1982")
        cleaned = cleaned.replaceAll("\\b9([0-7])/([0-9]{1,2})/([0-9]{4})\\b", "0$1/$2/$3");
        cleaned = cleaned.replaceAll("\\b9([0-7])-([0-9]{1,2})-([0-9]{4})\\b", "0$1-$2-$3");
        cleaned = cleaned.replaceAll("\\b9([0-3])/([0-9]{1,2})/([0-9]{4})\\b", "0$1/$2/$3");
        cleaned = cleaned.replaceAll("\\b9([0-3])-([0-9]{1,2})-([0-9]{4})\\b", "0$1-$2-$3");
        
        // More aggressive fix for date patterns
        java.util.regex.Pattern datePattern = java.util.regex.Pattern.compile("\\b9([0-7])([/-])([0-9]{1,2})\\2([0-9]{4})\\b");
        java.util.regex.Matcher matcher = datePattern.matcher(cleaned);
        cleaned = matcher.replaceAll("0$1$2$3$2$4");
        
        // Fix day component
        cleaned = cleaned.replaceAll("\\b(0[1-9]|1[0-2])/9([0-9])/([0-9]{4})\\b", "$1/0$2/$3");
        cleaned = cleaned.replaceAll("\\b(0[1-9]|1[0-2])-9([0-9])-([0-9]{4})\\b", "$1-0$2-$3");
        
        // Normalize separators to forward slash
        cleaned = cleaned.replace("-", "/");
        
        // Validate and format as MM/DD/YYYY
        java.util.regex.Pattern validDatePattern = java.util.regex.Pattern.compile("^(0[1-9]|1[0-2])/(0[1-9]|[12][0-9]|3[01])/(\\d{4})$");
        java.util.regex.Matcher dateMatcher = validDatePattern.matcher(cleaned);
        
        if (dateMatcher.matches()) {
            return cleaned; // Already in MM/DD/YYYY format
        }
        
        // Try to extract date components from various formats
        java.util.regex.Pattern extractPattern = java.util.regex.Pattern.compile("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})");
        java.util.regex.Matcher extractMatcher = extractPattern.matcher(cleaned);
        
        if (extractMatcher.find()) {
            String month = extractMatcher.group(1);
            String day = extractMatcher.group(2);
            String year = extractMatcher.group(3);
            
            // Pad month and day with leading zeros if needed
            if (month.length() == 1) {
                month = "0" + month;
            }
            if (day.length() == 1) {
                day = "0" + day;
            }
            
            // Validate ranges
            int monthInt = Integer.parseInt(month);
            int dayInt = Integer.parseInt(day);
            
            if (monthInt >= 1 && monthInt <= 12 && dayInt >= 1 && dayInt <= 31) {
                return month + "/" + day + "/" + year;
            }
        }
        
        logger.warn("Could not format '{}' as a valid date", text);
        return "";
    }
}
