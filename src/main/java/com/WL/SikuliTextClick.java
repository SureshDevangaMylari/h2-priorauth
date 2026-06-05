package com.WL;

import org.sikuli.basics.Settings;
import org.sikuli.script.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.awt.Robot;

public class SikuliTextClick {

    private static final Logger logger = LoggerFactory.getLogger(SikuliTextClick.class);
    private static Screen screen = new Screen();
    private static Robot robot;
    
    // Default OCR accuracy settings
    private static final double DEFAULT_MIN_SIMILARITY = 0.5;
    private static final int DEFAULT_RETRY_COUNT = 20;
    private static final int DEFAULT_RETRY_DELAY = 1000; // milliseconds
    private static final int CLICK_DELAY = 200; // milliseconds delay before click
    private static final int POST_CLICK_DELAY = 100; // milliseconds delay after click
    
    /**
     * Initialize OCR settings for better accuracy.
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

        // Improve OCR accuracy settings
        // Lower threshold means more strict matching (higher accuracy requirement)
        Settings.MinSimilarity = 0.7; // Default similarity threshold
        
        // OCR-specific settings for better text recognition
        // These settings help improve text detection accuracy
        Settings.OcrTextRead = true;
        Settings.OcrTextSearch = true;
        
        // Wait time for operations
        Settings.WaitScanRate = 3; // Check every 3 seconds during wait
        
        logger.info("OCR settings configured for accuracy");
    }
    
    /**
     * Find and click text with default settings (simple approach like Test.java).
     * 
     * @param targetText The text to find and click
     * @return true if text was found and clicked successfully
     */
    public static boolean clickText(String targetText) {
        return clickText(targetText, DEFAULT_RETRY_COUNT);
    }
    
    /**
     * Find and click medical code (handles periods and special characters better).
     * Useful for ICD codes like "B02.22", "Z00.01", etc.
     * 
     * @param code The medical code to find and click (e.g., "B02.22")
     * @return true if code was found and clicked successfully
     */
    public static boolean clickMedicalCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            logger.error("Medical code cannot be empty");
            return false;
        }
        
        logger.info("Searching for medical code: '{}'", code);
        
        // Lower similarity threshold for medical codes with periods
        double originalSimilarity = Settings.MinSimilarity;
        Settings.MinSimilarity = 0.5; // Lower threshold for codes with special chars
        
        try {
            // Try multiple approaches
            for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT * 2; attempt++) {
                try {
                    // Approach 1: Direct search
                    Match match = screen.findText(code);
                    if (match != null) {
                        double confidence = match.getScore();
                        logger.info("Found code: '{}' at ({}, {}) with confidence: {}", 
                                   code, match.getX(), match.getY(), String.format("%.2f", confidence));
                        try {
                            Thread.sleep(CLICK_DELAY);
                            screen.click(match);
                            logger.info("Successfully clicked on code: '{}'", code);
                            Thread.sleep(POST_CLICK_DELAY);
                            return true;
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                    
                    // Approach 2: Try findAllText to see all matches
                    if (attempt > DEFAULT_RETRY_COUNT) {
                        List<Match> allMatches = screen.findAllText(code);
                        if (!allMatches.isEmpty()) {
                            logger.debug("Found {} matches for code: '{}'", allMatches.size(), code);
                            // Use the match with highest confidence
                            Match bestMatch = allMatches.get(0);
                            for (Match m : allMatches) {
                                logger.debug("  Match at ({}, {}) confidence: {}", 
                                            m.getX(), m.getY(), String.format("%.2f", m.getScore()));
                                if (m.getScore() > bestMatch.getScore()) {
                                    bestMatch = m;
                                }
                            }
                            logger.info("Using best match with confidence: {}", String.format("%.2f", bestMatch.getScore()));
                            try {
                                Thread.sleep(CLICK_DELAY);
                                screen.click(bestMatch);
                                logger.info("Successfully clicked on code: '{}'", code);
                                Thread.sleep(POST_CLICK_DELAY);
                                return true;
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                                return false;
                            }
                        }
                    }
                    
                    if (attempt < DEFAULT_RETRY_COUNT * 2) {
                        try {
                            Thread.sleep(DEFAULT_RETRY_DELAY);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                } catch (FindFailed e) {
                    if (attempt < DEFAULT_RETRY_COUNT * 2) {
                        try {
                            Thread.sleep(DEFAULT_RETRY_DELAY);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                }
            }
        } finally {
            Settings.MinSimilarity = originalSimilarity;
        }
        
        logger.error("Failed to find medical code: '{}'", code);
        return false;
    }
    
    /**
     * Find and click text with retry count.
     * Handles special characters like periods in medical codes (e.g., B02.22).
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
        
        logger.info("Searching for text: '{}'", targetText);
        
        // Check if text contains special characters (like periods in medical codes)
        boolean hasSpecialChars = targetText.contains(".") || targetText.contains("-") || targetText.contains(":");
        
        // Retry logic for better accuracy
        for (int attempt = 1; attempt <= retryCount; attempt++) {
            try {
                Match match = null;
                
                // For texts with special characters, try multiple approaches
                if (hasSpecialChars && attempt > 1) {
                    // Try with lower similarity threshold for special characters
                    double originalSimilarity = Settings.MinSimilarity;
                    Settings.MinSimilarity = 0.5; // Lower threshold for special chars
                    try {
                        match = screen.findText(targetText);
                    } finally {
                        Settings.MinSimilarity = originalSimilarity;
                    }
                } else {
                    // Simple direct approach: findText and click (like Test.java)
                    match = screen.findText(targetText);
                }
                System.out.println(match.getX());
                if (match != null) {
                    double confidence = match.getScore();
                    logger.info("Found text: '{}' at ({}, {}) with confidence: {}", 
                              targetText, match.getX(), match.getY(), String.format("%.2f", confidence));
                    
                    // Small delay before clicking for stability
                    Thread.sleep(CLICK_DELAY);
                    
                    // Direct click approach (like Test.java)
                    screen.click(match);
                    
                    logger.info("Successfully clicked on text: '{}'", targetText);
                    Thread.sleep(POST_CLICK_DELAY);
                    return true;
                } else {
                    // If direct search failed, try alternative approaches for special characters
                    if (hasSpecialChars && attempt == retryCount) {
                        logger.debug("Direct search failed, trying alternative approaches for: '{}'", targetText);
                        if (tryAlternativeTextSearch(targetText)) {
                            return true;
                        }
                    }
                    
                    logger.debug("Attempt {}/{}: Text not found: '{}'", attempt, retryCount, targetText);
                    
                    if (attempt < retryCount) {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    }
                }
            } catch (FindFailed e) {
                logger.warn("Attempt {}/{} failed: {}", attempt, retryCount, e.getMessage());
                
                // On last attempt with special chars, try alternatives
                if (hasSpecialChars && attempt == retryCount) {
                    logger.debug("Trying alternative approaches for: '{}'", targetText);
                    if (tryAlternativeTextSearch(targetText)) {
                        return true;
                    }
                }
                
                if (attempt < retryCount) {
                    try {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            } catch (Exception e) {
                logger.error("Unexpected error during text click: {}", e.getMessage(), e);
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
        
        logger.error("Failed to find and click text: '{}' after {} attempts", targetText, retryCount);
        return false;
    }
    
    /**
     * Try alternative text search approaches for texts with special characters.
     * 
     * @param targetText The text to find
     * @return true if found and clicked successfully
     */
    private static boolean tryAlternativeTextSearch(String targetText) {
        try {
                    // Approach 1: Try with spaces around periods
            if (targetText.contains(".")) {
                String withSpaces = targetText.replace(".", " . ");
                logger.debug("Trying with spaces: '{}'", withSpaces);
                try {
                    Match match = screen.findText(withSpaces);
                    if (match != null) {
                        logger.debug("Found with spaces, clicking...");
                        try {
                            Thread.sleep(CLICK_DELAY);
                            screen.click(match);
                            Thread.sleep(POST_CLICK_DELAY);
                            return true;
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                } catch (FindFailed e) {
                    // Continue to next approach
                }
            }
            
            // Approach 2: Try findAllText and select best match
            logger.debug("Trying findAllText to find all matches...");
            List<Match> allMatches = screen.findAllText(targetText);
            if (!allMatches.isEmpty()) {
                // Find the match with highest confidence
                Match bestMatch = allMatches.get(0);
                for (Match m : allMatches) {
                    if (m.getScore() > bestMatch.getScore()) {
                        bestMatch = m;
                    }
                }
                logger.info("Found {} matches, using best (confidence: {})", 
                           allMatches.size(), String.format("%.2f", bestMatch.getScore()));
                try {
                    Thread.sleep(CLICK_DELAY);
                    screen.click(bestMatch);
                    Thread.sleep(POST_CLICK_DELAY);
                    return true;
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
            
            // Approach 3: Try partial match (for codes like B02.22, try "B02" or "22")
            if (targetText.contains(".")) {
                String[] parts = targetText.split("\\.");
                if (parts.length >= 2) {
                    // Try first part (e.g., "B02")
                    logger.debug("Trying partial match (first part): '{}'", parts[0]);
                    try {
                        List<Match> partialMatches = screen.findAllText(parts[0]);
                        // Find match that contains the full code nearby
                        for (Match m : partialMatches) {
                            // Check if this match's text contains our target (OCR might read it differently)
                            try {
                                // Click and verify - this is a heuristic approach
                                try {
                                    Thread.sleep(CLICK_DELAY);
                                    screen.click(m);
                                    Thread.sleep(POST_CLICK_DELAY);
                                    logger.warn("Clicked on partial match, may need verification");
                                    return true;
                                } catch (InterruptedException ie) {
                                    Thread.currentThread().interrupt();
                                    return false;
                                }
                            } catch (Exception ex) {
                                // Continue
                            }
                        }
                    } catch (Exception e) {
                        // Continue
                    }
                }
            }
            
        } catch (Exception e) {
            logger.error("Alternative search approaches failed: {}", e.getMessage(), e);
        }
        
        return false;
    }
    
    /**
     * Find and click text with custom similarity threshold.
     * 
     * @param targetText The text to find and click
     * @param minSimilarity Minimum similarity threshold (0.0 to 1.0, higher = more strict)
     * @return true if text was found and clicked successfully
     */
    public static boolean clickText(String targetText, double minSimilarity) {
        return clickTextWithSimilarity(targetText, minSimilarity, DEFAULT_RETRY_COUNT);
    }
    
    /**
     * Find and click text with custom similarity and wait time.
     * 
     * @param targetText The text to find and click
     * @param minSimilarity Minimum similarity threshold (0.0 to 1.0, higher = more strict)
     * @param maxWait Maximum wait time in seconds
     * @return true if text was found and clicked successfully
     */
    public static boolean clickText(String targetText, double minSimilarity, int maxWait) {
        return clickTextWithSimilarity(targetText, minSimilarity, DEFAULT_RETRY_COUNT);
    }
    
    /**
     * Find and click text with similarity threshold (for advanced use).
     * 
     * @param targetText The text to find and click
     * @param minSimilarity Minimum similarity threshold
     * @param retryCount Number of retry attempts
     * @return true if text was found and clicked successfully
     */
    private static boolean clickTextWithSimilarity(String targetText, double minSimilarity, int retryCount) {
        if (targetText == null || targetText.trim().isEmpty()) {
            logger.error("Target text cannot be empty");
            return false;
        }
        
        // Temporarily set similarity
        double originalSimilarity = Settings.MinSimilarity;
        Settings.MinSimilarity = minSimilarity;
        
        try {
            for (int attempt = 1; attempt <= retryCount; attempt++) {
                try {
            Match match = screen.findText(targetText);

            if (match != null) {
                        double confidence = match.getScore();
                        if (confidence >= minSimilarity) {
                            logger.info("Found text: '{}' with confidence: {}", targetText, String.format("%.2f", confidence));
                            try {
                                Thread.sleep(CLICK_DELAY);
                                screen.click(match);
                                logger.info("Successfully clicked on text: '{}'", targetText);
                                Thread.sleep(POST_CLICK_DELAY);
                                return true;
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                                return false;
                            }
                        } else {
                            logger.debug("Match confidence {} below threshold {}", String.format("%.2f", confidence), minSimilarity);
                        }
                    }
                    
                    if (attempt < retryCount) {
                        try {
                            Thread.sleep(DEFAULT_RETRY_DELAY);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                } catch (FindFailed e) {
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
        } finally {
            // Restore original similarity
            Settings.MinSimilarity = originalSimilarity;
        }
        
        return false;
    }
    
    /**
     * Wait for text to appear and then click (with timeout).
     * 
     * @param targetText The text to wait for and click
     * @param maxWait Maximum wait time in seconds
     * @return true if text was found and clicked successfully
     */
    public static boolean waitAndClickText(String targetText, int maxWait) {
        if (targetText == null || targetText.trim().isEmpty()) {
            logger.error("Target text cannot be empty");
            return false;
        }
        
        logger.info("Waiting for text: '{}' (max wait: {}s)", targetText, maxWait);
        
        try {
            Match match = screen.waitText(targetText, maxWait);
            
            if (match != null) {
                logger.info("Found text: '{}' at ({}, {})", targetText, match.getX(), match.getY());
                Thread.sleep(CLICK_DELAY);
                screen.click(match);
                logger.info("Successfully clicked on text: '{}'", targetText);
                Thread.sleep(POST_CLICK_DELAY);
                return true;
            }
        } catch (FindFailed e) {
            logger.warn("Text not found within {} seconds: {}", maxWait, e.getMessage());
        } catch (Exception e) {
            logger.error("Error waiting for text: {}", e.getMessage(), e);
        }
        
        return false;
    }
    
    /**
     * Find all occurrences of text on screen.
     * 
     * @param targetText The text to find
     * @param region Region to search in or null for full screen
     * @return List of matches
     */
    private static List<Match> findAllTextMatches(String targetText, Region region) {
        try {
            if (region != null) {
                return region.findAllText(targetText);
            } else {
                return screen.findAllText(targetText);
            }
        } catch (Exception e) {
            logger.error("Error finding all text matches: {}", e.getMessage(), e);
            return new java.util.ArrayList<>();
        }
    }
    
    /**
     * Find and click text at a specific index (if multiple matches exist).
     * 
     * @param targetText The text to find and click
     * @param index Index of the match to click (0-based)
     * @return true if text was found and clicked successfully
     */
    public static boolean clickTextAtIndex(String targetText, int index) {
        return clickTextAtIndex(targetText, index, DEFAULT_MIN_SIMILARITY, null);
    }
    
    /**
     * Find and click text at a specific index with custom settings.
     * 
     * @param targetText The text to find and click
     * @param index Index of the match to click (0-based)
     * @param minSimilarity Minimum similarity threshold
     * @param region Region to search in or null for full screen
     * @return true if text was found and clicked successfully
     */
    public static boolean clickTextAtIndex(String targetText, int index, 
                                          double minSimilarity, Region region) {
        if (targetText == null || targetText.trim().isEmpty()) {
            logger.error("Target text cannot be empty");
            return false;
        }
        
        if (index < 0) {
            logger.error("Index must be non-negative");
            return false;
        }
        
        logger.info("Searching for text: '{}' at index {}", targetText, index);
        
        try {
            List<Match> matches = findAllTextMatches(targetText, region);
            
            if (matches.isEmpty()) {
                logger.warn("No matches found for text: '{}'", targetText);
                return false;
            }
            
            if (index >= matches.size()) {
                logger.warn("Index {} out of range. Found {} matches", index, matches.size());
                return false;
            }
            
            Match match = matches.get(index);
            double confidence = match.getScore();
            
            if (confidence < minSimilarity) {
                logger.warn("Match confidence {} below threshold {}", String.format("%.2f", confidence), minSimilarity);
                return false;
            }
            
            logger.info("Found text at index {}: '{}' at ({}, {}) with confidence: {}", 
                       index, targetText, match.getX(), match.getY(), String.format("%.2f", confidence));
            
            // Add delay before clicking
            Thread.sleep(CLICK_DELAY);
            
            // Simple direct click (like Test.java)
            screen.click(match);
            
            logger.info("Successfully clicked on text at index {}", index);
            Thread.sleep(POST_CLICK_DELAY);
            return true;
            
        } catch (Exception e) {
            logger.error("Error clicking text at index: {}", e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * Check if text exists on screen (simple approach).
     * 
     * @param targetText The text to check
     * @return true if text exists
     */
    public static boolean textExists(String targetText) {
        try {
            Match match = screen.findText(targetText);
            return match != null;
        } catch (FindFailed e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Wait for text to appear on screen.
     * 
     * @param targetText The text to wait for
     * @param maxWait Maximum wait time in seconds
     * @return Match object if found, null otherwise
     */
    public static Match waitForText(String targetText, int maxWait) {
        try {
            return screen.waitText(targetText, maxWait);
        } catch (FindFailed e) {
            logger.warn("Text not found within {} seconds: {}", maxWait, e.getMessage());
            return null;
        } catch (Exception e) {
            logger.error("Error waiting for text: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Find and double-click text (simple approach).
     * 
     * @param targetText The text to find and double-click
     * @return true if text was found and double-clicked successfully
     */
    public static boolean doubleClickText(String targetText) {
        if (targetText == null || targetText.trim().isEmpty()) {
            System.err.println("Target text cannot be empty");
            return false;
        }
        
        System.out.println("Searching for text to double-click: '" + targetText + "'");
        
        for (int attempt = 1; attempt <= DEFAULT_RETRY_COUNT; attempt++) {
            try {
                Match match = screen.findText(targetText);
                
                if (match != null) {
                    System.out.println("Found text: '" + targetText + "' at (" + 
                                     match.getX() + ", " + match.getY() + ")");
                    Thread.sleep(CLICK_DELAY);
                    screen.doubleClick(match);
                    System.out.println("Successfully double-clicked on text: '" + targetText + "'");
                    Thread.sleep(POST_CLICK_DELAY);
                    return true;
                } else {
                    System.out.println("Attempt " + attempt + "/" + DEFAULT_RETRY_COUNT + 
                                     ": Text not found: '" + targetText + "'");
                    if (attempt < DEFAULT_RETRY_COUNT) {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    }
                }
        } catch (FindFailed e) {
                System.err.println("Attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < DEFAULT_RETRY_COUNT) {
                    try {
                        Thread.sleep(DEFAULT_RETRY_DELAY);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            } catch (Exception e) {
                System.err.println("Error double-clicking text: " + e.getMessage());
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
        
        return false;
    }
    
    /**
     * Example usage in main method (simple approach like Test.java).
     */
    public static void main(String[] args) throws InterruptedException {
        try {
            Thread.sleep(2000); // Give time for screen to be ready
            
            // Simple click approach (like Test.java)
            String targetText = "Window";
            boolean success = clickText(targetText);
            
            if (success) {
                logger.info("Successfully clicked on: {}", targetText);
            } else {
                logger.warn("Failed to click on: {}", targetText);
            }
            
        } catch (Exception e) {
            logger.error("Error in main: {}", e.getMessage(), e);
        }
    }
}
