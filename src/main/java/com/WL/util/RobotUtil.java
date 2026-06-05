package com.WL.util;

import org.sikuli.script.Key;
import java.awt.Robot;
import java.awt.AWTException;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for keyboard operations using Java Robot class. Provides
 * reliable hot key combinations and key press functionality.
 */
public class RobotUtil {

    private static Robot robot;
    private static final int KEY_PRESS_DELAY = 10; // milliseconds

    static {
	try {
	    robot = new Robot();
	    robot.setAutoDelay(0); // Disable automatic delays
	} catch (AWTException e) {
	    System.err.println("Failed to initialize Robot: " + e.getMessage());
	    e.printStackTrace();
	}
    }

    /**
     * Press a hot key combination using Robot class. Supports SikuliX Key objects,
     * strings, and KeyEvent constants.
     * 
     * Examples: - hotKey(Key.CTRL, Key.ALT, "v", "c") - Presses Ctrl+Alt+V+C -
     * hotKey(Key.CTRL, "a") - Presses Ctrl+A - hotKey("ctrl", "alt", "delete") -
     * Presses Ctrl+Alt+Delete
     * 
     * @param keys Variable number of keys (Key objects, strings, or KeyEvent
     *             constants)
     * @return true if successful, false otherwise
     */
    public static boolean hotKey(Object... keys) {
	if (keys == null || keys.length == 0) {
	    System.err.println("No keys provided for hot key combination");
	    return false;
	}

	if (robot == null) {
	    System.err.println("Robot not initialized");
	    return false;
	}

	try {
	    // Convert all keys to Robot key codes
	    List<Integer> keyCodes = new ArrayList<>();

	    for (Object key : keys) {
		System.out.println(key);
		int keyCode = convertToKeyCode(key);
		if (keyCode == -1) {
		    System.err.println("Unknown key: " + key + " (type: " + key.getClass().getSimpleName() + ")");
		    if (key instanceof Key) {
			System.err.println("  Key.toString() = " + key.toString());
		    }
		    return false;
		}
		keyCodes.add(keyCode);
	    }

	    // Special handling for Ctrl+Alt+Delete (Windows security combination)
	    if (keyCodes.size() == 3 && keyCodes.contains(KeyEvent.VK_CONTROL) && keyCodes.contains(KeyEvent.VK_ALT)
		    && keyCodes.contains(KeyEvent.VK_DELETE)) {
		System.out.println("Detected Ctrl+Alt+Delete - using special handling");
		return executeCtrlAltDelete();
	    }

	    // Execute hotkey using Robot class
	    return executeHotkey(keyCodes);

	} catch (Exception e) {
	    System.err.println("Failed to press hot key combination: " + e.getMessage());
	    e.printStackTrace();
	    return false;
	}
    }

    public static void pressHotKey( int... keys) throws Exception {
	 
	// Press keys
	for (int key : keys) {
	    robot.keyPress(key);
	}
	Thread.sleep(100);

	// Release keys
	for (int key : keys) {
	    robot.keyRelease(key);
	}
	Thread.sleep(100);
    }

    /**
     * Press a single key using Robot class.
     * 
     * @param key The key to press (Key object, string, or KeyEvent constant)
     * @return true if successful, false otherwise
     */
    public static boolean pressKey(Object key) {
	return hotKey(key);
    }

    /**
     * Press Enter key.
     * 
     * @return true if successful
     */
    public static boolean pressEnter() {
	return pressKey(KeyEvent.VK_ENTER);
    }

    /**
     * Press Escape key.
     * 
     * @return true if successful
     */
    public static boolean pressEscape() {
	return pressKey(KeyEvent.VK_ESCAPE);
    }

    /**
     * Press Tab key.
     * 
     * @return true if successful
     */
    public static boolean pressTab() {
	return pressKey(KeyEvent.VK_TAB);
    }

    /**
     * Press Backspace key.
     * 
     * @return true if successful
     */
    public static boolean pressBackspace() {
	return pressKey(KeyEvent.VK_BACK_SPACE);
    }

    /**
     * Press Delete key.
     * 
     * @return true if successful
     */
    public static boolean pressDelete() {
	return pressKey(KeyEvent.VK_DELETE);
    }

    /**
     * Press Ctrl+A (Select All).
     * 
     * @return true if successful
     */
    public static boolean selectAll() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
    }

    /**
     * Press Ctrl+C (Copy).
     * 
     * @return true if successful
     */
    public static boolean copy() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C);
    }

    /**
     * Press Ctrl+V (Paste).
     * 
     * @return true if successful
     */
    public static boolean paste() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_V);
    }

    /**
     * Press Ctrl+X (Cut).
     * 
     * @return true if successful
     */
    public static boolean cut() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_X);
    }

    /**
     * Press Ctrl+Z (Undo).
     * 
     * @return true if successful
     */
    public static boolean undo() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_Z);
    }

    /**
     * Press Ctrl+Y (Redo).
     * 
     * @return true if successful
     */
    public static boolean redo() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_Y);
    }

    /**
     * Press Ctrl+S (Save).
     * 
     * @return true if successful
     */
    public static boolean save() {
	return hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_S);
    }

    /**
     * Type text character by character using Robot class.
     * 
     * @param text The text to type
     * @return true if successful
     */
    public static boolean typeText(String text) {
	if (text == null || text.isEmpty()) {
	    return true;
	}

	if (robot == null) {
	    System.err.println("Robot not initialized");
	    return false;
	}

	try {
	    for (char c : text.toCharArray()) {
		int keyCode = getKeyCodeForChar(c);
		if (keyCode != -1) {
		    // Check if shift is needed for uppercase or special characters
		    boolean needsShift = Character.isUpperCase(c) || isSpecialCharNeedingShift(c);

		    if (needsShift) {
			robot.keyPress(KeyEvent.VK_SHIFT);
		    }

		    robot.keyPress(keyCode);
		    robot.keyRelease(keyCode);

		    if (needsShift) {
			robot.keyRelease(KeyEvent.VK_SHIFT);
		    }

		    Thread.sleep(KEY_PRESS_DELAY);
		} else {
		    // For characters that can't be typed directly, use clipboard
		    typeCharViaClipboard(c);
		}
	    }
	    return true;
	} catch (Exception e) {
	    System.err.println("Failed to type text: " + e.getMessage());
	    e.printStackTrace();
	    return false;
	}
    }

    /**
     * Special handling for Ctrl+Alt+Delete (Windows security combination). This
     * combination is often intercepted by Windows for security reasons.
     * 
     * @return true if successful
     */
    private static boolean executeCtrlAltDelete() {
	try {
	    System.out.println("Executing Ctrl+Alt+Delete using Robot class");

	    // Press Ctrl+Alt+Delete in sequence
	    robot.keyPress(KeyEvent.VK_CONTROL);
	    Thread.sleep(KEY_PRESS_DELAY);

	    robot.keyPress(KeyEvent.VK_ALT);
	    Thread.sleep(KEY_PRESS_DELAY);

	    robot.keyPress(KeyEvent.VK_DELETE);
	    Thread.sleep(KEY_PRESS_DELAY);

	    // Release in reverse order
	    robot.keyRelease(KeyEvent.VK_DELETE);
	    Thread.sleep(KEY_PRESS_DELAY);

	    robot.keyRelease(KeyEvent.VK_ALT);
	    Thread.sleep(KEY_PRESS_DELAY);

	    robot.keyRelease(KeyEvent.VK_CONTROL);
	    Thread.sleep(KEY_PRESS_DELAY);

	    System.out.println("Ctrl+Alt+Delete executed");

	    // Note: Windows may intercept this combination for security reasons
	    // If it doesn't work, it's likely due to OS security restrictions
	    return true;

	} catch (Exception e) {
	    System.err.println("Failed to execute Ctrl+Alt+Delete: " + e.getMessage());
	    e.printStackTrace();
	    // Try to release any pressed keys
	    try {
		robot.keyRelease(KeyEvent.VK_CONTROL);
		robot.keyRelease(KeyEvent.VK_ALT);
		robot.keyRelease(KeyEvent.VK_DELETE);
	    } catch (Exception ex) {
		// Ignore cleanup errors
	    }
	    return false;
	}
    }

    /**
     * Execute hotkey combination using Robot class. Properly handles modifier keys
     * and regular keys.
     * 
     * @param keyCodes List of key codes to press
     * @return true if successful
     */
    private static boolean executeHotkey(List<Integer> keyCodes) {
	if (keyCodes == null || keyCodes.isEmpty()) {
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

	    // Step 1: Press all modifier keys first
	    for (Integer keyCode : modifierKeys) {
		robot.keyPress(keyCode);
		Thread.sleep(KEY_PRESS_DELAY);
	    }

	    // Step 2: Press all regular keys while modifiers are held
	    for (Integer keyCode : regularKeys) {
		robot.keyPress(keyCode);
		Thread.sleep(KEY_PRESS_DELAY);
	    }

	    // Step 3: Release regular keys first (reverse order)
	    for (int i = regularKeys.size() - 1; i >= 0; i--) {
		robot.keyRelease(regularKeys.get(i));
		Thread.sleep(KEY_PRESS_DELAY);
	    }

	    // Step 4: Release modifier keys last (reverse order)
	    for (int i = modifierKeys.size() - 1; i >= 0; i--) {
		robot.keyRelease(modifierKeys.get(i));
		Thread.sleep(KEY_PRESS_DELAY);
	    }

	    return true;

	} catch (InterruptedException e) {
	    Thread.currentThread().interrupt();
	    System.err.println("Hotkey execution interrupted: " + e.getMessage());
	    // Try to release any pressed keys
	    releaseAllKeys(keyCodes);
	    return false;
	} catch (Exception e) {
	    System.err.println("Error executing hotkey: " + e.getMessage());
	    e.printStackTrace();
	    // Try to release any pressed keys
	    releaseAllKeys(keyCodes);
	    return false;
	}
    }

    /**
     * Release all keys in case of error.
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
     * Convert various key representations to Robot key code.
     * 
     * @param key Key object (Key, String, Integer/KeyEvent constant)
     * @return Robot key code (KeyEvent constant) or -1 if unknown
     */
    private static int convertToKeyCode(Object key) {
	if (key == null) {
	    return -1;
	}

	// If already a KeyEvent constant (Integer)
	if (key instanceof Integer) {
	    return (Integer) key;
	}

	// If SikuliX Key object
	if (key instanceof Key) {
	    return convertSikuliKeyToKeyCode((Key) key);
	}

	// If String
	if (key instanceof String) {
	    System.out.println("key " + key);
	    return getKeyCodeFromString((String) key);
	}

	return -1;
    }

    /**
     * Convert SikuliX Key object to Robot key code.
     */
    private static int convertSikuliKeyToKeyCode(Key sikuliKey) {
	if (sikuliKey == null) {
	    return -1;
	}

	// Try direct comparison first (more reliable)
	try {
	    // Use equals() method for Key objects if available
	    if (sikuliKey.equals(Key.CTRL) || sikuliKey.equals(Key.CMD)) {
		return KeyEvent.VK_CONTROL;
	    } else if (sikuliKey.equals(Key.ALT)) {
		return KeyEvent.VK_ALT;
	    } else if (sikuliKey.equals(Key.SHIFT)) {
		return KeyEvent.VK_SHIFT;
	    } else if (sikuliKey.equals(Key.WIN) || sikuliKey.equals(Key.META)) {
		return KeyEvent.VK_WINDOWS;
	    } else if (sikuliKey.equals(Key.ENTER)) {
		return KeyEvent.VK_ENTER;
	    } else if (sikuliKey.equals(Key.ESC)) {
		return KeyEvent.VK_ESCAPE;
	    } else if (sikuliKey.equals(Key.BACKSPACE)) {
		return KeyEvent.VK_BACK_SPACE;
	    } else if (sikuliKey.equals(Key.DELETE)) {
		return KeyEvent.VK_DELETE;
	    } else if (sikuliKey.equals(Key.TAB)) {
		return KeyEvent.VK_TAB;
	    } else if (sikuliKey.equals(Key.SPACE)) {
		return KeyEvent.VK_SPACE;
	    }
	} catch (Exception e) {
	    // Fall through to string-based matching
	}

	// Fallback: string-based matching
	String keyName = sikuliKey.toString().toLowerCase().trim();
	System.out.println("Converting SikuliX Key: " + sikuliKey + " (string: '" + keyName + "')");

	// Map SikuliX Key constants to Robot KeyEvent constants
	if (keyName.contains("ctrl") || keyName.contains("cmd") || keyName.equals("ctrl") || keyName.equals("cmd")) {
	    return KeyEvent.VK_CONTROL;
	} else if (keyName.contains("alt") || keyName.equals("alt")) {
	    return KeyEvent.VK_ALT;
	} else if (keyName.contains("shift") || keyName.equals("shift")) {
	    return KeyEvent.VK_SHIFT;
	} else if (keyName.contains("win") || keyName.contains("meta") || keyName.equals("win")
		|| keyName.equals("meta")) {
	    return KeyEvent.VK_WINDOWS;
	} else if (keyName.contains("enter") || keyName.equals("enter")) {
	    return KeyEvent.VK_ENTER;
	} else if (keyName.contains("esc") || keyName.equals("esc") || keyName.equals("escape")) {
	    return KeyEvent.VK_ESCAPE;
	} else if (keyName.contains("backspace") || keyName.equals("backspace")) {
	    return KeyEvent.VK_BACK_SPACE;
	} else if (keyName.contains("delete") || keyName.equals("delete") || keyName.equals("del")) {
	    return KeyEvent.VK_DELETE;
	} else if (keyName.contains("tab") || keyName.equals("tab")) {
	    return KeyEvent.VK_TAB;
	} else if (keyName.contains("space") || keyName.equals("space") || keyName.equals(" ")) {
	    return KeyEvent.VK_SPACE;
	} else {
	    // Try to extract character for letter/number keys
	    if (keyName.length() == 1) {
		char keyChar = keyName.charAt(0);
		if (keyChar >= 'a' && keyChar <= 'z') {
		    return KeyEvent.VK_A + (keyChar - 'a');
		} else if (keyChar >= '0' && keyChar <= '9') {
		    return KeyEvent.VK_0 + (keyChar - '0');
		}
	    }
	    // Final fallback
	    return getKeyCodeFromString(keyName);
	}
    }

    /**
     * Get Robot key code from string representation.
     */
    private static int getKeyCodeFromString(String key) {
	if (key == null || key.isEmpty()) {
	    return -1;
	}

	switch (key.toLowerCase().trim()) {
	case "ctrl":
	case "control":
	    return KeyEvent.VK_CONTROL;
	case "alt":
	    return KeyEvent.VK_ALT;
	case "shift":
	    return KeyEvent.VK_SHIFT;
	case "win":
	case "windows":
	case "cmd":
	case "meta":
	    return KeyEvent.VK_WINDOWS;
	case "enter":
	    return KeyEvent.VK_ENTER;
	case "esc":
	case "escape":
	    return KeyEvent.VK_ESCAPE;
	case "backspace":
	    return KeyEvent.VK_BACK_SPACE;
	case "delete":
	case "del":
	    return KeyEvent.VK_DELETE;
	case "tab":
	    return KeyEvent.VK_TAB;
	case "space":
	    return KeyEvent.VK_SPACE;
	case "a":
	    return KeyEvent.VK_A;
	case "b":
	    return KeyEvent.VK_B;
	case "c":
	    return KeyEvent.VK_C;
	case "d":
	    return KeyEvent.VK_D;
	case "e":
	    return KeyEvent.VK_E;
	case "f":
	    return KeyEvent.VK_F;
	case "g":
	    return KeyEvent.VK_G;
	case "h":
	    return KeyEvent.VK_H;
	case "i":
	    return KeyEvent.VK_I;
	case "j":
	    return KeyEvent.VK_J;
	case "k":
	    return KeyEvent.VK_K;
	case "l":
	    return KeyEvent.VK_L;
	case "m":
	    return KeyEvent.VK_M;
	case "n":
	    return KeyEvent.VK_N;
	case "o":
	    return KeyEvent.VK_O;
	case "p":
	    return KeyEvent.VK_P;
	case "q":
	    return KeyEvent.VK_Q;
	case "r":
	    return KeyEvent.VK_R;
	case "s":
	    return KeyEvent.VK_S;
	case "t":
	    return KeyEvent.VK_T;
	case "u":
	    return KeyEvent.VK_U;
	case "v":
	    return KeyEvent.VK_V;
	case "w":
	    return KeyEvent.VK_W;
	case "x":
	    return KeyEvent.VK_X;
	case "y":
	    return KeyEvent.VK_Y;
	case "z":
	    return KeyEvent.VK_Z;
	case "0":
	    return KeyEvent.VK_0;
	case "1":
	    return KeyEvent.VK_1;
	case "2":
	    return KeyEvent.VK_2;
	case "3":
	    return KeyEvent.VK_3;
	case "4":
	    return KeyEvent.VK_4;
	case "5":
	    return KeyEvent.VK_5;
	case "6":
	    return KeyEvent.VK_6;
	case "7":
	    return KeyEvent.VK_7;
	case "8":
	    return KeyEvent.VK_8;
	case "9":
	    return KeyEvent.VK_9;
	default:
	    return -1;
	}
    }

    /**
     * Check if a key code is a modifier key.
     */
    private static boolean isModifierKey(int keyCode) {
	return keyCode == KeyEvent.VK_CONTROL || keyCode == KeyEvent.VK_ALT || keyCode == KeyEvent.VK_SHIFT
		|| keyCode == KeyEvent.VK_WINDOWS || keyCode == KeyEvent.VK_META;
    }

    /**
     * Get key code for a character.
     */
    private static int getKeyCodeForChar(char c) {
	if (c >= 'a' && c <= 'z') {
	    return KeyEvent.VK_A + (c - 'a');
	} else if (c >= 'A' && c <= 'Z') {
	    return KeyEvent.VK_A + (c - 'A');
	} else if (c >= '0' && c <= '9') {
	    return KeyEvent.VK_0 + (c - '0');
	} else if (c == ' ') {
	    return KeyEvent.VK_SPACE;
	}
	return -1;
    }

    /**
     * Check if a character needs Shift key.
     */
    private static boolean isSpecialCharNeedingShift(char c) {
	// Add special characters that need shift
	return false; // Simplified - can be extended
    }

    /**
     * Type a character using clipboard (for special characters).
     */
    private static void typeCharViaClipboard(char c) {
	try {
	    String charString = String.valueOf(c);
	    java.awt.datatransfer.Clipboard clipboard = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard();
	    java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(charString);
	    clipboard.setContents(selection, null);

	    robot.keyPress(KeyEvent.VK_CONTROL);
	    robot.keyPress(KeyEvent.VK_V);
	    robot.keyRelease(KeyEvent.VK_V);
	    robot.keyRelease(KeyEvent.VK_CONTROL);

	    Thread.sleep(KEY_PRESS_DELAY);
	} catch (Exception e) {
	    System.err.println("Failed to type character via clipboard: " + c);
	}
    }

    /**
     * Get the Robot instance (for advanced usage).
     * 
     * @return The Robot instance
     */
    public static Robot getRobot() {
	return robot;
    }
}
