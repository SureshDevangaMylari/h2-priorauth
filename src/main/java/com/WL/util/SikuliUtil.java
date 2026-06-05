
package com.WL.util;

import org.sikuli.script.FindFailed;
import org.sikuli.script.Key;
import org.sikuli.script.Location;
import org.sikuli.script.Match;
import org.sikuli.script.Pattern;
import org.sikuli.script.Region;
import org.sikuli.script.Screen;

/**
 * Utility class for Sikuli operations including click, double click, type, clickType, and hot keys.
 * This class provides a comprehensive set of methods for image-based automation.
 * 
 * <p><b>Image Path Resolution:</b>
 * All image paths are automatically resolved relative to "resources/images" folder.
 * You can use simple filenames like "ecw_login.png" instead of "resources/images/ecw_login.png".
 * 
 * <p>Examples:
 * <ul>
 *   <li>click("ecw_login.png") → looks for "resources/images/ecw_login.png"</li>
 *   <li>click("remoteDesktop.png") → looks for "resources/images/remoteDesktop.png"</li>
 *   <li>click("C:/full/path/image.png") → uses absolute path as-is</li>
 * </ul>
 * 
 * <p>Default image root folder: "resources/images"
 */
public class SikuliUtil {
    
    private Screen screen;
    private static final double DEFAULT_SIMILARITY = 0.7;
    private static final int DEFAULT_WAIT_TIME = 5;
    private static final int MAX_LOCATE_TIME = 60; // Maximum 1 minute to locate image
    private static final String DEFAULT_IMAGE_ROOT = "resources/images";
    private String imageRootFolder;
    
    /**
     * Default constructor that initializes with a new Screen instance.
     * Uses default image root folder: resources/images
     */
    public SikuliUtil() {
        this.screen = new Screen();
        this.imageRootFolder = DEFAULT_IMAGE_ROOT;
    }
    
    /**
     * Constructor that accepts a custom Screen instance.
     * Uses default image root folder: resources/images
     * 
     * @param screen The Screen instance to use for operations
     */
    public SikuliUtil(Screen screen) {
        this.screen = screen;
        this.imageRootFolder = DEFAULT_IMAGE_ROOT;
    }
    
    /**
     * Constructor that accepts a custom image root folder.
     * 
     * @param imageRootFolder The root folder for image paths
     */
    public SikuliUtil(String imageRootFolder) {
        this.screen = new Screen();
        this.imageRootFolder = imageRootFolder;
    }
    
    /**
     * Constructor that accepts both Screen and image root folder.
     * 
     * @param screen The Screen instance to use for operations
     * @param imageRootFolder The root folder for image paths
     */
    public SikuliUtil(Screen screen, String imageRootFolder) {
        this.screen = screen;
        this.imageRootFolder = imageRootFolder;
    }
    
    /**
     * Resolves the image path by prepending the root folder if the path is relative.
     * All image paths are automatically resolved relative to "resources/images" folder.
     * If the path is already absolute, it's returned as-is.
     * 
     * @param imagePath The image path (relative or absolute)
     * @return The resolved image path
     */
    private String resolveImagePath(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return imagePath;
        }
        
        // If path is already absolute, return as-is
       String root =RootPath.BASE_DIR;
        // Prepend the root folder - always use resources/images as base
        String resolvedPath = root +"\\resources\\images\\"+imagePath;
        
        // Return the resolved path, ensuring it's a valid file path
        return resolvedPath;
    }
    
    /**
     * Locates an image on screen with a maximum wait time of 1 minute.
     * This method is called before performing any action to ensure the image is visible.
     * 
     * @param imagePath Path to the image file
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @param waitTime Requested wait time in seconds (will be capped at MAX_LOCATE_TIME)
     * @return Match object if found, null otherwise
     */
    private Match locateImage(String imagePath, double similarity, int waitTime) {
        try {
            String resolvedPath = resolveImagePath(imagePath);
            Pattern pattern = new Pattern(resolvedPath).similar(similarity);
            
            // Cap the wait time at MAX_LOCATE_TIME (60 seconds)
            int actualWaitTime = Math.min(waitTime, MAX_LOCATE_TIME);
            
            if (actualWaitTime < waitTime) {
                System.out.println("Wait time capped at " + MAX_LOCATE_TIME + " seconds (requested: " + waitTime + " seconds)");
            }
            
            System.out.println("Locating image: " + imagePath + " (max wait: " + actualWaitTime + " seconds)");
            Match match = screen.wait(pattern, actualWaitTime);
            System.out.println("Image located successfully: " + imagePath);
            return match;
        } catch (FindFailed e) {
            System.err.println("Failed to locate image within " + Math.min(waitTime, MAX_LOCATE_TIME) + " seconds: " + imagePath);
            return null;
        } catch (Exception e) {
            System.err.println("Error while locating image: " + imagePath);
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Locates an image on screen with default similarity and maximum wait time of 1 minute.
     * 
     * @param imagePath Path to the image file
     * @param waitTime Requested wait time in seconds (will be capped at MAX_LOCATE_TIME)
     * @return Match object if found, null otherwise
     */
    private Match locateImage(String imagePath, int waitTime) {
        return locateImage(imagePath, DEFAULT_SIMILARITY, waitTime);
    }
    
    /**
     * Locates an image on screen with default similarity and default wait time.
     * 
     * @param imagePath Path to the image file
     * @return Match object if found, null otherwise
     */
    private Match locateImage(String imagePath) {
        return locateImage(imagePath, DEFAULT_SIMILARITY, DEFAULT_WAIT_TIME);
    }
    
    /**
     * Clicks on an image pattern.
     * 
     * @param imagePath Path to the image file
     * @return true if click was successful, false otherwise
     */
    public boolean click(String imagePath) {
        return click(imagePath, DEFAULT_SIMILARITY, DEFAULT_WAIT_TIME);
    }
    
    /**
     * Clicks on an image pattern with specified similarity.
     * First locates the image (max 1 minute), then performs the click.
     * 
     * @param imagePath Path to the image file
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @return true if click was successful, false otherwise
     */
    public boolean click(String imagePath, double similarity) {
        Match match = locateImage(imagePath, similarity, DEFAULT_WAIT_TIME);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Clicks on an image pattern with wait time.
     * First locates the image (max 1 minute), then performs the click.
     * 
     * @param imagePath Path to the image file
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if click was successful, false otherwise
     */
    public boolean click(String imagePath, int waitTime) {
        Match match = locateImage(imagePath, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Clicks on an image pattern with similarity and wait time.
     * First locates the image (max 1 minute), then performs the click.
     * 
     * @param imagePath Path to the image file
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if click was successful, false otherwise
     */
    public boolean click(String imagePath, double similarity, int waitTime) {
        Match match = locateImage(imagePath, similarity, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Clicks at a specific location (x, y coordinates).
     * 
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if click was successful
     */
    public boolean click(int x, int y) {
        try {
            screen.click(new Location(x, y));
            return true;
        } catch (Exception e) {
            System.err.println("Failed to click at location (" + x + ", " + y + ")");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Clicks on a Match object.
     * 
     * @param match The Match object to click
     * @return true if click was successful, false otherwise
     */
    public boolean click(Match match) {
        try {
            screen.click(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to click on match");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Double clicks on an image pattern.
     * 
     * @param imagePath Path to the image file
     * @return true if double click was successful, false otherwise
     */
    public boolean doubleClick(String imagePath) {
        return doubleClick(imagePath, DEFAULT_SIMILARITY, DEFAULT_WAIT_TIME);
    }
    
    /**
     * Double clicks on an image pattern with specified similarity.
     * First locates the image (max 1 minute), then performs the double click.
     * 
     * @param imagePath Path to the image file
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @return true if double click was successful, false otherwise
     */
    public boolean doubleClick(String imagePath, double similarity) {
        Match match = locateImage(imagePath, similarity, DEFAULT_WAIT_TIME);
        if (match == null) {
            return false;
        }
        try {
            screen.doubleClick(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to double click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Double clicks on an image pattern with wait time.
     * First locates the image (max 1 minute), then performs the double click.
     * 
     * @param imagePath Path to the image file
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if double click was successful, false otherwise
     */
    public boolean doubleClick(String imagePath, int waitTime) {
        Match match = locateImage(imagePath, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.doubleClick(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to double click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Double clicks on an image pattern with similarity and wait time.
     * First locates the image (max 1 minute), then performs the double click.
     * 
     * @param imagePath Path to the image file
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if double click was successful, false otherwise
     */
    public boolean doubleClick(String imagePath, double similarity, int waitTime) {
        Match match = locateImage(imagePath, similarity, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.doubleClick(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to double click on located image: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Double clicks at a specific location (x, y coordinates).
     * 
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if double click was successful
     */
    public boolean doubleClick(int x, int y) {
        try {
            screen.doubleClick(new Location(x, y));
            return true;
        } catch (Exception e) {
            System.err.println("Failed to double click at location (" + x + ", " + y + ")");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Double clicks on a Match object.
     * 
     * @param match The Match object to double click
     * @return true if double click was successful, false otherwise
     */
    public boolean doubleClick(Match match) {
        try {
            screen.doubleClick(match);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to double click on match");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text at the current focus location.
     * 
     * @param text The text to type
     * @return true if typing was successful
     */
    public boolean type(String text) {
        try {
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text with a delay between keystrokes.
     * 
     * @param text The text to type
     * @param delay Delay in milliseconds between keystrokes
     * @return true if typing was successful
     */
    public boolean type(String text, int delay) {
        try {
            screen.type(text, delay);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text at a specific location (x, y coordinates).
     * 
     * @param text The text to type
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if typing was successful
     */
    public boolean type(String text, int x, int y) {
        try {
            screen.click(new Location(x, y));
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text at location (" + x + ", " + y + ")");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text after clicking on an image pattern (clickType operation).
     * First locates the image (max 1 minute), then clicks and types.
     * 
     * @param imagePath Path to the image file
     * @param text The text to type
     * @return true if clickType was successful, false otherwise
     */
    public boolean clickType(String imagePath, String text) {
        Match match = locateImage(imagePath);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            Thread.sleep(2000);
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text after click: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text after clicking on an image pattern with specified similarity.
     * First locates the image (max 1 minute), then clicks and types.
     * 
     * @param imagePath Path to the image file
     * @param text The text to type
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @return true if clickType was successful, false otherwise
     */
    public boolean clickType(String imagePath, String text, double similarity) {
        Match match = locateImage(imagePath, similarity, DEFAULT_WAIT_TIME);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text after click: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text after clicking on an image pattern with wait time.
     * First locates the image (max 1 minute), then clicks and types.
     * 
     * @param imagePath Path to the image file
     * @param text The text to type
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if clickType was successful, false otherwise
     */
    public boolean clickType(String imagePath, String text, int waitTime) {
        Match match = locateImage(imagePath, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text after click: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text after clicking on an image pattern with similarity and wait time.
     * First locates the image (max 1 minute), then clicks and types.
     * 
     * @param imagePath Path to the image file
     * @param text The text to type
     * @param similarity Similarity threshold (0.0 to 1.0)
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if clickType was successful, false otherwise
     */
    public boolean clickType(String imagePath, String text, double similarity, int waitTime) {
        Match match = locateImage(imagePath, similarity, waitTime);
        if (match == null) {
            return false;
        }
        try {
            screen.click(match);
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to type text after click: " + text);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Types text after clicking on a Match object.
     * 
     * @param match The Match object to click
     * @param text The text to type
     * @return true if clickType was successful, false otherwise
     */
    public boolean clickType(Match match, String text) {
        try {
            screen.click(match);
            screen.type(text);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to clickType on match");
            e.printStackTrace();
            return false;
        }
    }
    
   
    
    /**
     * Presses a hot key combination with multiple modifier keys dynamically using varargs.
     * Accepts multiple modifier keys followed by a final key character.
     * 
     * Examples:
     * - hotKey(Key.CTRL, "c") - Presses Ctrl+C
     * - hotKey(Key.CTRL, Key.SHIFT, "s") - Presses Ctrl+Shift+S
     * - hotKey(Key.CTRL, Key.ALT, Key.SHIFT, "t") - Presses Ctrl+Alt+Shift+T
     * - hotKey(Key.CTRL, Key.ALT, Key.DELETE) - Presses Ctrl+Alt+Delete
     * 
     * @param keys Variable number of keys where the last key is the final key to press,
     *             and all preceding keys are modifier keys (e.g., Key.CTRL, Key.ALT, Key.SHIFT)
     * @return true if hot key combination was successful, false otherwise
     */
    public boolean hotKey(String... keys) {
        if (keys == null || keys.length == 0) {
            System.err.println("No keys provided for hot key combination");
            return false;
        }
        
        if (keys.length == 1) {
            // If only one key, just press it
            return pressKey(keys[0]);
        }
        
        try {
            // Separate modifiers from final key
            String[] modifiers = new String[keys.length - 1];
            String finalKey = keys[keys.length - 1];
            
            System.arraycopy(keys, 0, modifiers, 0, keys.length - 1);
            
            // Press down all modifier keys
            for (String modifier : modifiers) {
                screen.keyDown(modifier);
            }
            
            // Press the final key
            screen.type(finalKey);
            
            // Release all modifier keys in reverse order
            for (int i = modifiers.length - 1; i >= 0; i--) {
                screen.keyUp(modifiers[i]);
            }
            
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press hot key combination: " + java.util.Arrays.toString(keys));
            e.printStackTrace();
            
            // Try to release any keys that might still be pressed
            try {
                if (keys.length > 1) {
                    for (int i = keys.length - 2; i >= 0; i--) {
                        screen.keyUp(keys[i]);
                    }
                }
            } catch (Exception ex) {
                // Ignore cleanup errors
            }
            
            return false;
        }
    }
    
    /**
     * Presses a hot key combination with multiple modifier keys dynamically.
     * This method explicitly separates modifiers from the final key for clarity.
     * 
     * Examples:
     * - hotKeyMulti(new String[]{Key.CTRL, Key.SHIFT}, "s") - Presses Ctrl+Shift+S
     * - hotKeyMulti(new String[]{Key.CTRL, Key.ALT, Key.SHIFT}, "t") - Presses Ctrl+Alt+Shift+T
     * 
     * @param modifiers Array of modifier keys (e.g., Key.CTRL, Key.ALT, Key.SHIFT)
     * @param finalKey The final key character to press with all modifiers
     * @return true if hot key combination was successful, false otherwise
     */
    public boolean hotKeyMulti(String[] modifiers, String finalKey) {
        if (modifiers == null || modifiers.length == 0) {
            return pressKey(finalKey);
        }
        
        try {
            // Press down all modifier keys
            for (String modifier : modifiers) {
                screen.keyDown(modifier);
            }
            
            // Press the final key
            screen.type(finalKey);
            
            // Release all modifier keys in reverse order
            for (int i = modifiers.length - 1; i >= 0; i--) {
                screen.keyUp(modifiers[i]);
            }
            
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press hot key combination with modifiers: " + 
                             java.util.Arrays.toString(modifiers) + " and key: " + finalKey);
            e.printStackTrace();
            
            // Try to release any keys that might still be pressed
            try {
                for (int i = modifiers.length - 1; i >= 0; i--) {
                    screen.keyUp(modifiers[i]);
                }
            } catch (Exception ex) {
                // Ignore cleanup errors
            }
            
            return false;
        }
    }
    
    /**
     * Presses Ctrl + key combination.
     * 
     * @param keyChar The character key to press with Ctrl
     * @return true if hot key was successful
     */
    public boolean ctrlKey(String keyChar) {
        return hotKey(Key.CTRL, keyChar);
    }
    
    /**
     * Presses Alt + key combination.
     * 
     * @param keyChar The character key to press with Alt
     * @return true if hot key was successful
     */
    public boolean altKey(String keyChar) {
        return hotKey(Key.ALT, keyChar);
    }
    
    /**
     * Presses Shift + key combination.
     * 
     * @param keyChar The character key to press with Shift
     * @return true if hot key was successful
     */
    public boolean shiftKey(String keyChar) {
        return hotKey(Key.SHIFT, keyChar);
    }
    
    /**
     * Presses Ctrl + Shift + key combination.
     * 
     * @param keyChar The character key to press with Ctrl+Shift
     * @return true if hot key was successful
     */
    public boolean ctrlShiftKey(String keyChar) {
        try {
            screen.keyDown(Key.CTRL);
            screen.keyDown(Key.SHIFT);
            screen.type(keyChar);
            screen.keyUp(Key.SHIFT);
            screen.keyUp(Key.CTRL);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press Ctrl+Shift+" + keyChar);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Presses Alt + Shift + key combination.
     * 
     * @param keyChar The character key to press with Alt+Shift
     * @return true if hot key was successful
     */
    public boolean altShiftKey(String keyChar) {
        try {
            screen.keyDown(Key.ALT);
            screen.keyDown(Key.SHIFT);
            screen.type(keyChar);
            screen.keyUp(Key.SHIFT);
            screen.keyUp(Key.ALT);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press Alt+Shift+" + keyChar);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Presses Ctrl + Alt + key combination.
     * 
     * @param keyChar The character key to press with Ctrl+Alt
     * @return true if hot key was successful
     */
    public boolean ctrlAltKey(String keyChar) {
        try {
            screen.keyDown(Key.CTRL);
            screen.keyDown(Key.ALT);
            screen.type(keyChar);
            screen.keyUp(Key.ALT);
            screen.keyUp(Key.CTRL);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press Ctrl+Alt+" + keyChar);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Presses a single key.
     * 
     * @param key The key to press (e.g., Key.ENTER, Key.TAB, Key.ESC)
     * @return true if key press was successful
     */
    public boolean pressKey(String key) {
        try {
            screen.type(key);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to press key: " + key);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Presses Enter key.
     * 
     * @return true if Enter was pressed successfully
     */
    public boolean pressEnter() {
        return pressKey(Key.ENTER);
    }
    
    /**
     * Presses Tab key.
     * 
     * @return true if Tab was pressed successfully
     */
    public boolean pressTab() {
        return pressKey(Key.TAB);
    }
    
    /**
     * Presses Escape key.
     * 
     * @return true if Escape was pressed successfully
     */
    public boolean pressEscape() {
        return pressKey(Key.ESC);
    }
    
    /**
     * Presses Backspace key.
     * 
     * @return true if Backspace was pressed successfully
     */
    public boolean pressBackspace() {
        return pressKey(Key.BACKSPACE);
    }
    
    /**
     * Presses Delete key.
     * 
     * @return true if Delete was pressed successfully
     */
    public boolean pressDelete() {
        return pressKey(Key.DELETE);
    }
    
    /**
     * Waits for an image pattern to appear.
     * 
     * @param imagePath Path to the image file
     * @param waitTime Wait time in seconds
     * @return Match object if found, null otherwise
     */
    public Match waitForImage(String imagePath, int waitTime) {
        try {
            String resolvedPath = resolveImagePath(imagePath);
            Pattern pattern = new Pattern(resolvedPath);
            return screen.wait(pattern, waitTime);
        } catch (FindFailed e) {
            System.err.println("Image not found within wait time: " + imagePath);
            return null;
        }
    }
    
    /**
     * Checks if an image exists on screen.
     * 
     * @param imagePath Path to the image file
     * @return true if image exists, false otherwise
     */
    public boolean exists(String imagePath) {
        try {
            String resolvedPath = resolveImagePath(imagePath);
            Pattern pattern = new Pattern(resolvedPath);
            return screen.exists(pattern) != null;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Clicks at a position relative to an image (anchor click).
     * First locates the image (max 1 minute), then clicks at an offset position.
     * 
     * @param imagePath Path to the anchor image file
     * @param right Offset pixels to the right (positive) or left (negative)
     * @param top Offset pixels upward (positive) or downward (negative)
     * @return true if click was successful, false otherwise
     */
    public boolean anchorClick(String imagePath, int right, int top) {
        return anchorClick(imagePath, right, top, DEFAULT_WAIT_TIME);
    }
    
    /**
     * Clicks at a position relative to an image (anchor click) with wait time.
     * First locates the image (max 1 minute), then clicks at an offset position.
     * 
     * @param imagePath Path to the anchor image file
     * @param right Offset pixels to the right (positive) or left (negative)
     * @param top Offset pixels upward (positive) or downward (negative)
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if click was successful, false otherwise
     */
    public boolean anchorClick(String imagePath, int right, int top, int waitTime) {
        Match match = locateImage(imagePath, waitTime);
        if (match == null) {
            return false;
        }
        try {
            // Calculate the offset position
            Location anchorLocation = match.getCenter();
            Location clickLocation = new Location(
                anchorLocation.x + right,
                anchorLocation.y - top  // In Sikuli, y increases downward, so subtract for upward
            );
            
            screen.click(clickLocation);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to perform anchor click: " + imagePath);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Clicks at a position relative to an image (anchor click) using percentage-based offsets.
     * First locates the image (max 1 minute), then clicks at an offset position calculated as
     * a percentage of the image's width and height.
     * 
     * <p>Examples:
     * <ul>
     *   <li>anchorClickPercentage("button.png", 50, 0) - Clicks 50% of image width to the right</li>
     *   <li>anchorClickPercentage("button.png", -50, 0) - Clicks 50% of image width to the left</li>
     *   <li>anchorClickPercentage("button.png", 0, 50) - Clicks 50% of image height upward</li>
     *   <li>anchorClickPercentage("button.png", 50, 50) - Clicks 50% width right and 50% height up</li>
     * </ul>
     * 
     * @param imagePath Path to the anchor image file
     * @param rightPercent Offset as percentage of image width to the right (positive) or left (negative)
     *                     Range: 1-100 (e.g., 50 = 50% of image width, -30 = 30% of image width to the left)
     * @param topPercent Offset as percentage of image height upward (positive) or downward (negative)
     *                   Range: 1-100 (e.g., 50 = 50% of image height upward, -30 = 30% of image height downward)
     * @return true if click was successful, false otherwise
     */
    public boolean anchorClickPercentage(String imagePath, double rightPercent, double topPercent) {
        return anchorClickPercentage(imagePath, rightPercent, topPercent, DEFAULT_WAIT_TIME);
    }
    
    /**
     * Clicks at a position relative to an image (anchor click) using percentage-based offsets with wait time.
     * First locates the image (max 1 minute), then clicks at an offset position calculated as
     * a percentage of the image's width and height.
     * 
     * <p>Examples:
     * <ul>
     *   <li>anchorClickPercentage("button.png", 50, 0, 10) - Clicks 50% of image width to the right, waits up to 10 seconds</li>
     *   <li>anchorClickPercentage("button.png", -50, 0, 5) - Clicks 50% of image width to the left, waits up to 5 seconds</li>
     *   <li>anchorClickPercentage("button.png", 0, 50, 15) - Clicks 50% of image height upward, waits up to 15 seconds</li>
     * </ul>
     * 
     * @param imagePath Path to the anchor image file
     * @param rightPercent Offset as percentage of image width to the right (positive) or left (negative)
     *                     Range: 1-100 (e.g., 50 = 50% of image width, -30 = 30% of image width to the left)
     * @param topPercent Offset as percentage of image height upward (positive) or downward (negative)
     *                   Range: 1-100 (e.g., 50 = 50% of image height upward, -30 = 30% of image height downward)
     * @param waitTime Wait time in seconds (capped at 60 seconds)
     * @return true if click was successful, false otherwise
     */
    public boolean anchorClickPercentage(String imagePath, double rightPercent, double topPercent, int waitTime) {
        Match match = locateImage(imagePath, waitTime);
        if (match == null) {
            return false;
        }
        try {
            // Get the image dimensions from the match
            int imageWidth = match.w;
            int imageHeight = match.h;
            
            // Calculate pixel offsets based on percentages (convert from 1-100 scale to 0.0-1.0 scale)
            int rightPixels = (int) Math.round(imageWidth * rightPercent / 100.0);
            int topPixels = (int) Math.round(imageHeight * topPercent / 100.0);
            
            // Calculate the offset position
            Location anchorLocation = match.getCenter();
            Location clickLocation = new Location(
                anchorLocation.x + rightPixels,
                anchorLocation.y - topPixels  // In Sikuli, y increases downward, so subtract for upward
            );
            
            screen.click(clickLocation);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to perform anchor click percentage: " + imagePath);
            e.printStackTrace();
            return false;
        }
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
    
    /**
     * Gets a Region instance for the entire screen.
     * 
     * @return Region instance for the entire screen
     */
    public Region getRegion() {
        return screen;
    }
    
    /**
     * Gets the current image root folder.
     * 
     * @return The image root folder path
     */
    public String getImageRootFolder() {
        return imageRootFolder;
    }
    
    /**
     * Sets the image root folder.
     * 
     * @param imageRootFolder The root folder for image paths
     */
    public void setImageRootFolder(String imageRootFolder) {
        this.imageRootFolder = imageRootFolder;
    }
}

