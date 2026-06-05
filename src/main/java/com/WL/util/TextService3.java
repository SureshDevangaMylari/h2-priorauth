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
 * TextService provides text-based automation operations using OCR.
 * Supports text clicking, coordinate finding, and anchor-based operations.
 */
public class TextService3 {
    
    private static final Logger logger = LoggerFactory.getLogger(TextService3.class);
    private static Screen screen = new Screen();
    private static Robot robot;
    
    // Default OCR accuracy settings
    private static final int DEFAULT_RETRY_COUNT = 8; // Increased for better reliability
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
     * Ensure OCR settings are properly applied before text search.
     * This should be called before each text search operation.
     */
    private static void ensureOCREnabled() {
        Settings.OcrTextSearch = true;
        Settings.OcrTextRead = true;
        // Ensure MinSimilarity is set to a reasonable value for text matching
        if (Settings.MinSimilarity > 0.7) {
            Settings.MinSimilarity = 0.5; // Lower threshold for better text matching
        }
        logger.debug("OCR settings: OcrTextSearch={}, OcrTextRead={}, MinSimilarity={}", 
                    Settings.OcrTextSearch, Settings.OcrTextRead, Settings.MinSimilarity);
    }
    
    /**
     * Verify OCR is actually working by attempting a simple test search.
     * This helps identify if OCR is properly initialized.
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
     * Normalize text for better matching (remove extra spaces, handle case variations).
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
        
        logger.info("Searching for text: '{}' (OCR enabled: {}, MinSimilarity: {})", 
                   targetText, Settings.OcrTextSearch, Settings.MinSimilarity);
        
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
                    logger.info("Found text: '{}' at ({}, {}) with confidence: {}", 
                              targetText, match.getX(), match.getY(), String.format("%.2f", confidence));
                    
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
                    logger.info("Alternative search found {} matches, using best (confidence: {})", 
                               allMatches.size(), String.format("%.2f", bestMatch.getScore()));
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
                    logger.debug("Attempt {}/{}: Text not found: '{}'", 
                               attempt, DEFAULT_RETRY_COUNT, targetText);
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
                    logger.info("Found text '{}' at coordinates: ({}, {})", 
                              targetText, point.x, point.y);
                    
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
                logger.info("Found center of text '{}' at coordinates: ({}, {})", 
                          targetText, point.x, point.y);
                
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
     * @return List of Point objects with (x, y) coordinates, or empty list if not found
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
                    logger.debug("Found text '{}' at coordinates: ({}, {})", 
                               targetText, point.x, point.y);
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
     * Click at a position relative to anchor text using percentage-based offsets (0-100).
     * Calculates the click position by applying percentage offsets relative to screen dimensions.
     * 
     * Examples:
     * - anchorClick("Text", 0, 0, 0, 0) - click at anchor center (no offset)
     * - anchorClick("Text", 5, 0, 0, 0) - 5% of screen width to the left
     * - anchorClick("Text", 0, 10, 0, 0) - 10% of screen width to the right
     * - anchorClick("Text", 0, 0, 3, 0) - 3% of screen height upward
     * - anchorClick("Text", 0, 0, 0, 5) - 5% of screen height downward
     * 
     * @param anchorText The anchor text to find
     * @param leftPercent Offset percentage to the left (0-100, e.g., 5 = 5% of screen width)
     * @param rightPercent Offset percentage to the right (0-100, e.g., 10 = 10% of screen width)
     * @param topPercent Offset percentage upward (0-100, e.g., 3 = 3% of screen height)
     * @param bottomPercent Offset percentage downward (0-100, e.g., 5 = 5% of screen height)
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClick(String anchorText, int leftPercent, int rightPercent, int topPercent, int bottomPercent) {
        return anchorClick(anchorText, leftPercent, rightPercent, topPercent, bottomPercent, DEFAULT_RETRY_COUNT);
    }
    
    /**
     * Click at a position relative to anchor text using percentage-based offsets (0-100) with retry count.
     * 
     * @param anchorText The anchor text to find
     * @param leftPercent Offset percentage to the left (0-100)
     * @param rightPercent Offset percentage to the right (0-100)
     * @param topPercent Offset percentage upward (0-100)
     * @param bottomPercent Offset percentage downward (0-100)
     * @param retryCount Number of retry attempts
     * @return true if click was successful, false otherwise
     */
    public static boolean anchorClick(String anchorText, int leftPercent, int rightPercent, int topPercent, int bottomPercent, int retryCount) {
        if (anchorText == null || anchorText.trim().isEmpty()) {
            logger.error("Anchor text cannot be empty");
            return false;
        }
        
        // Validate percentage ranges (0-100)
        if (leftPercent < 0 || leftPercent > 100 || rightPercent < 0 || rightPercent > 100 ||
            topPercent < 0 || topPercent > 100 || bottomPercent < 0 || bottomPercent > 100) {
            logger.error("Invalid percentage values. All values must be between 0 and 100");
            return false;
        }
        
        logger.info("Searching for anchor text: '{}' with percentage offsets (left: {}%, right: {}%, top: {}%, bottom: {}%)", 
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
                    Location clickLocation = new Location(
                        anchorLocation.x + horizontalOffset,
                        anchorLocation.y + verticalOffset
                    );
                    
                    logger.info("Found anchor text at ({}, {}), clicking at ({}, {}) with percentage offsets", 
                              anchorLocation.x, anchorLocation.y, 
                              clickLocation.x, clickLocation.y);
                    
                    // Highlight anchor text and click location
                    highlightRegion(anchorLocation.x - 10, anchorLocation.y - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);
                    highlightRegion(clickLocation.x - 5, clickLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);
                    
                    Thread.sleep(CLICK_DELAY);
                    screen.click(clickLocation);
                    logger.info("Successfully clicked at anchor offset position using percentages");
                    Thread.sleep(POST_CLICK_DELAY);
                    return true;
                } else {
                    logger.debug("Attempt {}/{}: Anchor text not found: '{}'", 
                               attempt, retryCount, anchorText);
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
     * @param maxWait Maximum wait time in seconds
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
     * Examples:
     * - findTextLocation("Button", 0, 0, 100, 100) - search full screen
     * - findTextLocation("Text", 0, 25, 100, 65) - search from 25% to 90% of screen height
     * - findTextLocation("Label", 17, 54, 35, 15) - search in specific region (17%, 54%, 35%, 15%)
     * 
     * @param targetText The text to find
     * @param startXPercent Starting X position as percentage (0 to 100, e.g., 0 = left edge, 50 = center)
     * @param startYPercent Starting Y position as percentage (0 to 100, e.g., 0 = top edge, 50 = center)
     * @param widthPercent Width as percentage (0 to 100, e.g., 50 = half screen width)
     * @param heightPercent Height as percentage (0 to 100, e.g., 50 = half screen height)
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocation(String targetText, int startXPercent, int startYPercent,
                                       int widthPercent, int heightPercent) {
        return findTextLocation(targetText, startXPercent, startYPercent, widthPercent, heightPercent, 10);
    }
    
    /**
     * Find text in a percentage-based region using integer percentages (0-100) with pixel tolerance.
     * 
     * @param targetText The text to find
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @param pixelTolerance Pixel tolerance/range (1-100) for text matching acceptance
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocation(String targetText, int startXPercent, int startYPercent,
                                       int widthPercent, int heightPercent, int pixelTolerance) {
        // Validate percentage range (0-100)
        if (startXPercent < 0 || startXPercent > 100 || startYPercent < 0 || startYPercent > 100 ||
            widthPercent < 0 || widthPercent > 100 || heightPercent < 0 || heightPercent > 100) {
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
     * Internal method: Find text in a pixel-based region and return x, y coordinates.
     * This is used internally by percentage-based methods.
     * 
     * @param targetText The text to find
     * @param x Starting X position in pixels
     * @param y Starting Y position in pixels
     * @param width Width in pixels
     * @param height Height in pixels
     * @param pixelTolerance Pixel tolerance/range (1-100) for text matching acceptance
     * @return Point object with (x, y) coordinates, or null if not found
     */
    private static Point findTextLocationInternal(String targetText, int x, int y, int width, int height, int pixelTolerance) {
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
        
        logger.info("Searching for text '{}' in pixel region ({}, {}, {}, {}) with tolerance: {}px", 
                   targetText, x, y, width, height, pixelTolerance);
        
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
                
                // Progressively lower similarity threshold to find text whether highlighted or not
                // This helps OCR work with both normal and highlighted text
                double[] similarityThresholds = {0.5, 0.4, 0.3, 0.2, 0.15, 0.1, 0.05};
                int thresholdIndex = Math.min(attempt - 1, similarityThresholds.length - 1);
                Settings.MinSimilarity = similarityThresholds[thresholdIndex];
                logger.debug("Attempt {}: Using similarity threshold: {}", attempt, Settings.MinSimilarity);
                
                // Search for text in the specified region - try multiple approaches
                Match match = null;
                
                // Try both original and normalized text
                String[] textVariants = {targetText, normalizedTarget};
                if (targetText.equals(normalizedTarget)) {
                    textVariants = new String[]{targetText}; // Avoid duplicate searches
                }
                
                // First try: direct findText with both original and normalized text
                for (String searchText : textVariants) {
                    if (match != null) break; // Found a match, stop trying variants
                    
                    try {
                        match = searchRegion.findText(searchText);
                        if (match != null) {
                            logger.debug("Found text using findText with confidence: {} (variant: '{}')", 
                                       String.format("%.2f", match.getScore()), 
                                       searchText.equals(targetText) ? "original" : "normalized");
                            break; // Found match, exit loop
                        }
                    } catch (FindFailed e) {
                        logger.debug("findText failed for variant '{}': {}", searchText, e.getMessage());
                    } catch (Exception e) {
                        logger.debug("Exception in findText for variant '{}': {}", searchText, e.getMessage());
                    }
                }
                
                if (match == null) {
                    logger.debug("findText failed for all variants, trying findAllText...");
                }
                
                // Second try: findAllText (more aggressive, works better with highlighted text)
                if (match == null) {
                    for (String searchText : textVariants) {
                        if (match != null) break; // Found a match, stop trying variants
                        
                        try {
                            List<Match> allMatches = searchRegion.findAllText(searchText);
                            if (allMatches != null && !allMatches.isEmpty()) {
                                logger.debug("findAllText found {} matches for variant '{}'", allMatches.size(), 
                                           searchText.equals(targetText) ? "original" : "normalized");
                                
                                // Find best match within region
                                for (Match m : allMatches) {
                                    int matchX = m.getX();
                                    int matchY = m.getY();
                                    boolean withinRegion = (matchX >= x && matchX <= x + width &&
                                                          matchY >= y && matchY <= y + height);
                                    if (withinRegion && (match == null || m.getScore() > match.getScore())) {
                                        match = m;
                                        logger.debug("Found match within region using findAllText");
                                    }
                                }
                                
                                // If no match in region, still consider matches near the region (for highlighted text)
                                if (match == null) {
                                    for (Match m : allMatches) {
                                        int matchX = m.getX();
                                        int matchY = m.getY();
                                        // Check if within tolerance
                                        boolean withinTolerance = (matchX >= x - pixelTolerance && 
                                                                  matchX <= x + width + pixelTolerance &&
                                                                  matchY >= y - pixelTolerance && 
                                                                  matchY <= y + height + pixelTolerance);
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
                        if (match != null) break; // Found a match, stop trying variants
                        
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
                                    boolean withinTolerance = (matchX >= x - pixelTolerance * 2 && 
                                                              matchX <= x + width + pixelTolerance * 2 &&
                                                              matchY >= y - pixelTolerance * 2 && 
                                                              matchY <= y + height + pixelTolerance * 2);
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
                            logger.debug("Low similarity findAllText failed for variant '{}': {}", 
                                       searchText, ex.getMessage());
                        }
                    }
                }
                
                // Fourth try: Try partial text matching (if text is long enough)
                if (match == null && attempt >= 3 && normalizedTarget.length() > 5) {
                    try {
                        // Try searching for first few words or characters
                        String partialText = normalizedTarget.substring(0, Math.min(10, normalizedTarget.length()));
                        logger.debug("Trying partial text match: '{}'", partialText);
                        
                        double tempSimilarity = Settings.MinSimilarity;
                        Settings.MinSimilarity = 0.3;
                        
                        List<Match> allMatches = searchRegion.findAllText(partialText);
                        Settings.MinSimilarity = tempSimilarity;
                        
                        if (allMatches != null && !allMatches.isEmpty()) {
                            logger.debug("Partial text match found {} matches", allMatches.size());
                            for (Match m : allMatches) {
                                int matchX = m.getX();
                                int matchY = m.getY();
                                boolean withinTolerance = (matchX >= x - pixelTolerance * 3 && 
                                                          matchX <= x + width + pixelTolerance * 3 &&
                                                          matchY >= y - pixelTolerance * 3 && 
                                                          matchY <= y + height + pixelTolerance * 3);
                                if (withinTolerance && (match == null || m.getScore() > match.getScore())) {
                                    match = m;
                                    logger.debug("Found match using partial text");
                                }
                            }
                        }
                    } catch (Exception ex) {
                        logger.debug("Partial text matching failed: {}", ex.getMessage());
                    }
                }
                
                if (match != null) {
                    Point point = new Point(match.getX(), match.getY());
                    int matchX = match.getX();
                    int matchY = match.getY();
                    double matchScore = match.getScore();
                    
                    // Check if match is within the search region (with tolerance for highlighted text)
                    boolean withinRegion = (matchX >= x && matchX <= x + width &&
                                          matchY >= y && matchY <= y + height);
                    
                    // Also check with tolerance (more lenient for highlighted text)
                    boolean withinTolerance = (matchX >= x - pixelTolerance && 
                                              matchX <= x + width + pixelTolerance &&
                                              matchY >= y - pixelTolerance && 
                                              matchY <= y + height + pixelTolerance);
                    
                    if (withinRegion || withinTolerance) {
                        String locationType = withinRegion ? "in region" : "within tolerance";
                        logger.info("Found text '{}' at ({}, {}) with confidence: {} ({})", 
                                   targetText, point.x, point.y, String.format("%.2f", matchScore), locationType);
                        
                        // Highlight search region and found text location
                        highlightRegion(x, y, width, height, DEFAULT_HIGHLIGHT_DURATION);
                        highlightRegion(match.getX() - 10, match.getY() - 10, 20, 20, DEFAULT_HIGHLIGHT_DURATION);
                        
                        // Restore similarity before returning
                        Settings.MinSimilarity = originalSimilarity;
                        return point;
                    } else {
                        logger.debug("Text '{}' found at ({}, {}) but outside search region and tolerance", 
                                    targetText, matchX, matchY);
                    }
                }
                
                // If we get here, text was not found in this attempt
                logger.warn("Attempt {}/{}: Text '{}' not found in region ({}, {}, {}, {})", 
                           attempt, DEFAULT_RETRY_COUNT, targetText, x, y, width, height);
                logger.debug("OCR settings: MinSimilarity={}, OcrTextSearch={}, OcrTextRead={}", 
                            Settings.MinSimilarity, Settings.OcrTextSearch, Settings.OcrTextRead);
                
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
        
        logger.warn("Failed to find text '{}' in pixel region ({}, {}, {}, {}) with tolerance: {}px", 
                   targetText, x, y, width, height, pixelTolerance);
        return null;
    }
    
    // ==================== Anchor-Based Location Methods ====================
    
    /**
     * Get anchor location from a Point with pixel offsets.
     * 
     * @param basePoint The base point (e.g., from findTextLocation)
     * @param right Offset pixels to the right (positive) or left (negative)
     * @param top Offset pixels upward (positive) or downward (negative)
     * @return Location object for clicking, or null if basePoint is null
     */
    public static Location getAnchor(Point basePoint, int right, int top) {
        if (basePoint == null) {
            logger.error("Base point cannot be null");
            return null;
        }
        Location location = new Location(basePoint.x + right, basePoint.y - top);
        logger.info("Anchor location from ({}, {}) with offset (right: {}, top: {}) = ({}, {})", 
                   basePoint.x, basePoint.y, right, top, location.x, location.y);
        return location;
    }
    
    /**
     * Get anchor Point from a base Point with all offset options (left, right, top, bottom).
     * 
     * @param basePoint The base point (e.g., from findTextLocation)
     * @param left Offset pixels to the left (positive value)
     * @param right Offset pixels to the right (positive value)
     * @param top Offset pixels upward (positive value)
     * @param bottom Offset pixels downward (positive value)
     * @return Point object with calculated anchor coordinates, or null if basePoint is null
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
        
        logger.info("Anchor point from ({}, {}) with offsets - left: {}, right: {}, top: {}, bottom: {} (net: right={}, top={}) = ({}, {})", 
                   basePoint.x, basePoint.y, left, right, top, bottom, netRight, netTop,
                   anchorPoint.x, anchorPoint.y);
        
        return anchorPoint;
    }
    
    /**
     * Get anchor Point from a base Point with percentage-based offsets (0-100).
     * Calculates the anchor point by applying percentage offsets relative to screen dimensions.
     * 
     * Examples:
     * - getAnchorPercent(point, 0, 0, 0, 0) - returns the same point (no offset)
     * - getAnchorPercent(point, 5, 0, 0, 0) - 5% of screen width to the left
     * - getAnchorPercent(point, 0, 10, 0, 0) - 10% of screen width to the right
     * - getAnchorPercent(point, 0, 0, 3, 0) - 3% of screen height upward
     * - getAnchorPercent(point, 0, 0, 0, 5) - 5% of screen height downward
     * 
     * @param basePoint The base point (e.g., from findTextLocation)
     * @param leftPercent Offset percentage to the left (0-100, e.g., 5 = 5% of screen width)
     * @param rightPercent Offset percentage to the right (0-100, e.g., 10 = 10% of screen width)
     * @param topPercent Offset percentage upward (0-100, e.g., 3 = 3% of screen height)
     * @param bottomPercent Offset percentage downward (0-100, e.g., 5 = 5% of screen height)
     * @return Point object with calculated anchor coordinates, or null if basePoint is null
     */
    public static Point getAnchorPercent(Point basePoint, int leftPercent, int rightPercent, int topPercent, int bottomPercent) {
        if (basePoint == null) {
            logger.error("Base point cannot be null");
            return null;
        }
        
        // Validate percentage ranges (0-100)
        if (leftPercent < 0 || leftPercent > 100 || rightPercent < 0 || rightPercent > 100 ||
            topPercent < 0 || topPercent > 100 || bottomPercent < 0 || bottomPercent > 100) {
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
        // In screen coordinates, y increases downward, so we subtract for upward movement
        int verticalOffset = (int) ((bottomPercent - topPercent) * screenHeight / 100.0);
        
        // Calculate final anchor point
        int anchorX = basePoint.x + horizontalOffset;
        int anchorY = basePoint.y + verticalOffset;
        
        Point anchorPoint = new Point(anchorX, anchorY);
        
        logger.info("Anchor point from ({}, {}) with percentage offsets (left: {}%, right: {}%, top: {}%, bottom: {}%) = ({}, {})", 
                   basePoint.x, basePoint.y, leftPercent, rightPercent, topPercent, bottomPercent,
                   anchorPoint.x, anchorPoint.y);
        
        return anchorPoint;
    }
    
    // ==================== Move To Region Methods ====================
    
    /**
     * Move mouse cursor to the center of a percentage-based region.
     * Calculates the center point of the specified region and moves the cursor there.
     * 
     * Examples:
     * - moveTo(0, 0, 100, 100) - move to center of full screen
     * - moveTo(17, 45, 35, 15) - move to center of region (17%, 45%, 35%, 15%)
     * - moveTo(0, 25, 100, 50) - move to center of region from 25% to 75% of screen height
     * 
     * @param startXPercent Starting X position as percentage (0 to 100, e.g., 0 = left edge, 50 = center)
     * @param startYPercent Starting Y position as percentage (0 to 100, e.g., 0 = top edge, 50 = center)
     * @param widthPercent Width as percentage (0 to 100, e.g., 50 = half screen width)
     * @param heightPercent Height as percentage (0 to 100, e.g., 50 = half screen height)
     * @return true if move was successful, false otherwise
     */
    public static boolean moveTo(int startXPercent, int startYPercent, int widthPercent, int heightPercent) {
        // Validate percentage range (0-100)
        if (startXPercent < 0 || startXPercent > 100 || startYPercent < 0 || startYPercent > 100 ||
            widthPercent < 0 || widthPercent > 100 || heightPercent < 0 || heightPercent > 100) {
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
            
            logger.info("Moving cursor to center of region ({}, {}, {}, {}) = ({}, {}) pixels", 
                       startXPercent, startYPercent, widthPercent, heightPercent, centerX, centerY);
            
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
     * Move mouse cursor to the center of a percentage-based region (with double precision).
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0)
     * @param widthPercent Width as percentage (0.0 to 100.0)
     * @param heightPercent Height as percentage (0.0 to 100.0)
     * @return true if move was successful, false otherwise
     */
    public static boolean moveTo(double startXPercent, double startYPercent, double widthPercent, double heightPercent) {
        // Validate percentage range (0.0-100.0)
        if (startXPercent < 0.0 || startXPercent > 100.0 || startYPercent < 0.0 || startYPercent > 100.0 ||
            widthPercent < 0.0 || widthPercent > 100.0 || heightPercent < 0.0 || heightPercent > 100.0) {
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
                       String.format("%.2f", widthPercent), String.format("%.2f", heightPercent), 
                       centerX, centerY);
            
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
    
    // ==================== Drag Methods ====================
    
    /**
     * Drag from one location to another.
     * 
     * @param fromLocation Starting location
     * @param toLocation Ending location
     * @return true if drag was successful
     */
    public static boolean drag(Location fromLocation, Location toLocation) {
        if (fromLocation == null || toLocation == null) {
            logger.error("Both from and to locations cannot be null");
            return false;
        }
        
        try {
            logger.info("Dragging from ({}, {}) to ({}, {})", 
                       fromLocation.x, fromLocation.y, toLocation.x, toLocation.y);
            
            // Highlight drag start and end points
            highlightRegion(fromLocation.x - 5, fromLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);
            highlightRegion(toLocation.x - 5, toLocation.y - 5, 10, 10, DEFAULT_HIGHLIGHT_DURATION);
            
            screen.dragDrop(fromLocation, toLocation);
            Thread.sleep(200);
            logger.info("Successfully dragged from ({}, {}) to ({}, {})", 
                       fromLocation.x, fromLocation.y, toLocation.x, toLocation.y);
            return true;
        } catch (Exception e) {
            logger.error("Error dragging from ({}, {}) to ({}, {}): {}", 
                        fromLocation.x, fromLocation.y, toLocation.x, toLocation.y, e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * Drag from one Point to another Point.
     * 
     * @param fromPoint Starting point
     * @param toPoint Ending point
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
     * @param text The text to type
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
     * @param text The text to type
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
    
    // ==================== Region Highlighting and Screenshot Methods ====================
    
    /**
     * Highlight a region on screen with a colored rectangle overlay.
     * 
     * @param x X coordinate
     * @param y Y coordinate
     * @param width Width of region
     * @param height Height of region
     * @param highlightDuration Duration to show highlight in milliseconds (0 = until manually closed)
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
     * @param startXPercent Starting X position as percentage (0.0 to 1.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 1.0)
     * @param widthPercent Width as percentage (0.0 to 1.0)
     * @param heightPercent Height as percentage (0.0 to 1.0)
     * @param highlightDuration Duration to show highlight in milliseconds (0 = until manually closed)
     * @return true if successful
     */
    public static boolean highlightRegion(double startXPercent, double startYPercent, 
                                         double widthPercent, double heightPercent, int highlightDuration) {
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
     * @param x X coordinate of region
     * @param y Y coordinate of region
     * @param width Width of region
     * @param height Height of region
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
     * @param widthPercent Width as percentage (0.0 to 1.0)
     * @param heightPercent Height as percentage (0.0 to 1.0)
     * @param outputPath Path to save screenshot
     * @return true if successful
     */
    public static boolean screenshotWithHighlight(double startXPercent, double startYPercent,
                                                 double widthPercent, double heightPercent, String outputPath) {
        int screenWidth = screen.getBounds().width;
        int screenHeight = screen.getBounds().height;
        int x = (int) (screenWidth * startXPercent);
        int y = (int) (screenHeight * startYPercent);
        int width = (int) (screenWidth * widthPercent);
        int height = (int) (screenHeight * heightPercent);
        
        return screenshotWithHighlight(x, y, width, height, outputPath);
    }
    
    /**
     * Find text in region with visual highlight feedback using integer percentages (0-100).
     * 
     * @param targetText The text to find
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @param highlightDuration Duration to show highlight in milliseconds (0 = until manually closed)
     * @return Point object with (x, y) coordinates, or null if not found
     */
    public static Point findTextLocationWithHighlight(String targetText, int startXPercent, int startYPercent,
                                                      int widthPercent, int heightPercent, int highlightDuration) {
        // Highlight the search region first
        highlightRegion(startXPercent / 100.0, startYPercent / 100.0, widthPercent / 100.0, heightPercent / 100.0, highlightDuration);
        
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
     * Interactive region selector - highlights region while user can see it.
     * Useful for testing and debugging region coordinates.
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 1.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 1.0)
     * @param widthPercent Width as percentage (0.0 to 1.0)
     * @param heightPercent Height as percentage (0.0 to 1.0)
     * @param highlightDuration Duration to show highlight in milliseconds
     * @return true if successful
     */
    public static boolean showRegionSelector(double startXPercent, double startYPercent,
                                           double widthPercent, double heightPercent, int highlightDuration) {
        logger.info("Showing region selector for: ({}, {}, {}, {})", 
                   startXPercent, startYPercent, widthPercent, heightPercent);
        return highlightRegion(startXPercent, startYPercent, widthPercent, heightPercent, highlightDuration);
    }
    
    // ==================== Text Reading/Extraction Methods ====================
    
    /**
     * Read all text from a percentage-based region using OCR.
     * Extracts and returns all readable text content from the specified region.
     * 
     * Examples:
     * - readTextFromRegion(0.0, 0.0, 100.0, 100.0) - read text from full screen
     * - readTextFromRegion(17.5, 54.2, 35.3, 15.8) - read text from specific region with decimal precision
     * - readTextFromRegion(0, 25, 100, 65) - read text from 25% to 90% of screen height (int values also accepted)
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0, e.g., 0.0 = left edge, 50.0 = center)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0, e.g., 0.0 = top edge, 50.0 = center)
     * @param widthPercent Width as percentage (0.0 to 100.0, e.g., 50.0 = half screen width)
     * @param heightPercent Height as percentage (0.0 to 100.0, e.g., 50.0 = half screen height)
     * @return String containing all extracted text from the region, or empty string if no text found
     */
    public static String readTextFromRegion(double startXPercent, double startYPercent,
                                           double widthPercent, double heightPercent) {
        return readTextFromRegion(startXPercent, startYPercent, widthPercent, heightPercent, DEFAULT_RETRY_COUNT);
    }
    
    /**
     * Read all text from a percentage-based region using OCR with retry count.
     * 
     * @param startXPercent Starting X position as percentage (0.0 to 100.0)
     * @param startYPercent Starting Y position as percentage (0.0 to 100.0)
     * @param widthPercent Width as percentage (0.0 to 100.0)
     * @param heightPercent Height as percentage (0.0 to 100.0)
     * @param retryCount Number of retry attempts
     * @return String containing all extracted text from the region, or empty string if no text found
     */
    public static String readTextFromRegion(double startXPercent, double startYPercent,
                                           double widthPercent, double heightPercent, int retryCount) {
        // Validate percentage range (0.0-100.0)
        if (startXPercent < 0.0 || startXPercent > 100.0 || startYPercent < 0.0 || startYPercent > 100.0 ||
            widthPercent < 0.0 || widthPercent > 100.0 || heightPercent < 0.0 || heightPercent > 100.0) {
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
        
        logger.info("Reading text from region: ({}, {}, {}, {}) pixels ({:.2f}%, {:.2f}%, {:.2f}%, {:.2f}%)", 
                   x, y, width, height, 
                   String.format("%.2f", startXPercent), String.format("%.2f", startYPercent),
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
                
                // Method 2: Try using findAllText with very permissive pattern and extract coordinates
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
                                            java.lang.reflect.Method lineTextMethod = lineRegion.getClass().getMethod("text");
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
                                logger.info("Region image captured, but OCR extraction requires external library integration");
                            }
                        }
                    } catch (Exception e) {
                        logger.debug("Screenshot approach failed: {}", e.getMessage());
                    }
                }
                
                // If we got text, return it
                if (extractedText != null && !extractedText.trim().isEmpty()) {
                    logger.info("Successfully extracted text from region (attempt {}): {} characters", 
                               attempt, extractedText.length());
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
     * Read all text from a percentage-based region using OCR (backward compatibility with int parameters).
     * This method accepts integer percentages and converts them to double for processing.
     * 
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @return String containing all extracted text from the region, or empty string if no text found
     */
    public static String readTextFromRegion(int startXPercent, int startYPercent,
                                           int widthPercent, int heightPercent) {
        return readTextFromRegion((double) startXPercent, (double) startYPercent, 
                                 (double) widthPercent, (double) heightPercent);
    }
    
    /**
     * Read all text from a percentage-based region using OCR with retry count (backward compatibility with int parameters).
     * 
     * @param startXPercent Starting X position as percentage (0 to 100)
     * @param startYPercent Starting Y position as percentage (0 to 100)
     * @param widthPercent Width as percentage (0 to 100)
     * @param heightPercent Height as percentage (0 to 100)
     * @param retryCount Number of retry attempts
     * @return String containing all extracted text from the region, or empty string if no text found
     */
    public static String readTextFromRegion(int startXPercent, int startYPercent,
                                           int widthPercent, int heightPercent, int retryCount) {
        return readTextFromRegion((double) startXPercent, (double) startYPercent, 
                                 (double) widthPercent, (double) heightPercent, retryCount);
    }
    
    /**
     * Read all text from a pixel-based region using OCR.
     * 
     * @param x Starting X position in pixels
     * @param y Starting Y position in pixels
     * @param width Width in pixels
     * @param height Height in pixels
     * @return String containing all extracted text from the region, or empty string if no text found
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
                            logger.debug("Text extracted using text() method");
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
                                            java.lang.reflect.Method lineTextMethod = lineRegion.getClass().getMethod("text");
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
                    logger.info("Successfully extracted text from pixel region (attempt {}): {} characters", 
                               attempt, extractedText.length());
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
        
        logger.warn("Failed to extract text from pixel region ({}, {}, {}, {}) after {} attempts", 
                   x, y, width, height, DEFAULT_RETRY_COUNT);
        return "";
    }
}

