package com.WL.util;

import com.WL.core.SikuliService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.event.KeyEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Service for typing text in notepad with timestamps. Provides functionality to
 * type text with formatted timestamps.
 */
public class NotepadService {
    public static void main(String[] args) {
	try {
	    Thread.sleep(3000);
	} catch (Exception e) {
	    // TODO: handle exception
	}

	System.out.println(getCurrentTimestampBracketFormat());
	NotepadService.storeMessage("Opening Claim");
	NotepadService.storeMessage("anaylizing billing notes");
	NotepadService.storeMessage("Opening Claim");
	// Stores: [10-20-2025:10:54PM] > Opening Claim

	NotepadService.updateTxtFileWithMessages("C:\\Users\\umeshk\\Desktop\\notes.txt");
	// Print all messages
	// Output:
    }

    private static final Logger logger = LoggerFactory.getLogger(NotepadService.class);

    /**
     * Message storage with text and timestamp
     */
    public static List<MessageEntry> messages = new ArrayList<>();

    /**
     * Message entry class to store text with timestamp
     */
    public static class MessageEntry {
	private String text;
	private String timestamp;
	private LocalDateTime dateTime;
	private boolean useBracketFormat; // Flag to use [timestamp] > text format

	public MessageEntry(String text, String timestamp, LocalDateTime dateTime) {
	    this.text = text;
	    this.timestamp = timestamp;
	    this.dateTime = dateTime;
	    this.useBracketFormat = false; // Default format
	}

	public MessageEntry(String text, String timestamp, LocalDateTime dateTime, boolean useBracketFormat) {
	    this.text = text;
	    this.timestamp = timestamp;
	    this.dateTime = dateTime;
	    this.useBracketFormat = useBracketFormat;
	}

	public String getText() {
	    return text;
	}

	public String getTimestamp() {
	    return timestamp;
	}

	public LocalDateTime getDateTime() {
	    return dateTime;
	}

	@Override
	public String toString() {
	    if (useBracketFormat) {
		return "[" + timestamp + "] > " + text;
	    }
	    return text + " " + timestamp;
	}
    }

    /**
     * Store a message with automatic timestamp in bracket format. Format:
     * [MM-dd-yyyy:hh:mma] > text Example: [10-20-2025:10:54PM] > Opening Claim
     * 
     * @param text The message text to store
     */
    public static void storeMessage(String text) {
	if (text == null || text.trim().isEmpty()) {
	    logger.warn("Cannot store empty message");
	    return;
	}

	String timestamp = getCurrentTimestampBracketFormat();
	LocalDateTime dateTime = LocalDateTime.now();
	MessageEntry entry = new MessageEntry(text, timestamp, dateTime, true);
	messages.add(entry);
	logger.info("Stored message: {} with timestamp: {}", text, timestamp);
    }

    /**
     * Store a message with timestamp in AM/PM format.
     * 
     * @param text The message text to store
     */
    public static void storeMessageWithAMPM(String text) {
	if (text == null || text.trim().isEmpty()) {
	    logger.warn("Cannot store empty message");
	    return;
	}

	String timestamp = getCurrentTimestampWithAMPM();
	LocalDateTime dateTime = LocalDateTime.now();
	MessageEntry entry = new MessageEntry(text, timestamp, dateTime, false);
	messages.add(entry);
	logger.info("Stored message: {} with timestamp (AM/PM): {}", text, timestamp);
    }

    /**
     * Store a message with bracket format timestamp. Format: [MM-dd-yyyy:hh:mma] >
     * text Example: [10-20-2025:10:54PM] > Opening Claim
     * 
     * @param text The message text to store
     */
    public static void storeMessageBracketFormat(String text) {
	if (text == null || text.trim().isEmpty()) {
	    logger.warn("Cannot store empty message");
	    return;
	}

	String timestamp = getCurrentTimestampBracketFormat();
	LocalDateTime dateTime = LocalDateTime.now();
	MessageEntry entry = new MessageEntry(text, timestamp, dateTime, true);
	messages.add(entry);
	logger.info("Stored message in bracket format: {} with timestamp: {}", text, timestamp);
    }

    /**
     * Store a message with custom text and timestamp.
     * 
     * @param text      The message text to store
     * @param timestamp Custom timestamp string
     */
    public static void storeMessage(String text, String timestamp) {
	if (text == null || text.trim().isEmpty()) {
	    logger.warn("Cannot store empty message");
	    return;
	}

	LocalDateTime dateTime = LocalDateTime.now();
	MessageEntry entry = new MessageEntry(text, timestamp, dateTime);
	messages.add(entry);
	logger.info("Stored message: {} with custom timestamp: {}", text, timestamp);
    }

    /**
     * Print all stored messages to console/log. Displays all messages with their
     * timestamps.
     */
    public static void printAllMessages() {
	try {

	    if (messages.isEmpty()) {
		logger.info("No messages stored");
		System.out.println("=== No messages stored ===");
		return;
	    }

	    System.out.println("\n=== All Stored actions ===");
	    System.out.println("Total actions: " + messages.size());
	    System.out.println("---------------------------");

	    RobotUtil.hotKey(KeyEvent.VK_WINDOWS, KeyEvent.VK_R);

	    Thread.sleep(2000);
//	    SikuliService.typeText("C:\\Users\\umeshk\\Desktop\\Notes.txt");
	    SikuliService.typeText("C:\\Users\\TMP00808\\Desktop\\Notes.txt");
	    Thread.sleep(2000);

	    SikuliService.pressEnter();
	    SikuliService.waitUntilLoad("notepad_file.png");
	    Thread.sleep(2000);
	    SikuliService.typeText("==================================");
	    SikuliService.pressEnter();
	    for (int i = 0; i < messages.size(); i++) {
		MessageEntry entry = messages.get(i);
		System.out.println(entry.toString());
		String message = "[" + entry.getTimestamp() + "] ===> " + entry.getText();

		logger.info("Typing text in notepad: {}", entry.getText());
		boolean success = SikuliService.typeText(message);
		SikuliService.pressEnter();
		Thread.sleep(1000);
	    }

	    System.out.println("---------------------------\n");
	    logger.info("Printed {} messages", messages.size());
	    RobotUtil.hotKey(KeyEvent.VK_ALT, KeyEvent.VK_F4);
	} catch (Exception e) {
	    // TODO: handle exception
	}
    }

    /**
     * Print all stored messages to console/log with detailed format. Shows index,
     * text, and timestamp separately.
     */
    public static void printAllMessagesDetailed() {
	if (messages.isEmpty()) {
	    logger.info("No messages stored");
	    System.out.println("=== No messages stored ===");
	    return;
	}

	System.out.println("\n=== All Stored Messages (Detailed) ===");
	System.out.println("Total messages: " + messages.size());
	System.out.println("=======================================");

	for (int i = 0; i < messages.size(); i++) {
	    MessageEntry entry = messages.get(i);
	    System.out.println(String.format("[%d]", (i + 1)));
	    System.out.println("  Text: " + entry.getText());
	    System.out.println("  Timestamp: " + entry.getTimestamp());
	    System.out.println("  DateTime: " + entry.getDateTime());
	    System.out.println();
	}

	System.out.println("=======================================\n");
	logger.info("Printed {} messages in detailed format", messages.size());
    }

    /**
     * Get all stored messages as a list of formatted strings.
     * 
     * @return List of formatted message strings
     */
    public static List<String> getAllMessages() {
	List<String> formattedMessages = new ArrayList<>();
	for (MessageEntry entry : messages) {
	    formattedMessages.add(entry.toString());
	}
	return formattedMessages;
    }

    /**
     * Get the count of stored messages.
     * 
     * @return Number of stored messages
     */
    public static int getMessageCount() {
	return messages.size();
    }

    /**
     * Clear all stored messages.
     */
    public static void clearAllMessages() {
	int count = messages.size();
	messages.clear();
	logger.info("Cleared {} messages", count);
	System.out.println("Cleared " + count + " messages");
    }

    /**
     * Update a text file with all stored messages. Writes messages to the specified
     * file path. If append is true, messages are appended to existing content;
     * otherwise, the file is overwritten.
     * 
     * @param filePath The path to the text file (e.g.,
     *                 "C:\\Users\\user\\Desktop\\Notes.txt")
     * @param append   If true, append messages to existing file; if false,
     *                 overwrite file
     * @return true if the file was successfully updated, false otherwise
     */
    public static boolean updateTxtFileWithMessages(String filePath, boolean append) {
	if (messages.isEmpty()) {
	    logger.warn("No messages to write to file");
	    System.out.println("No messages to write to file");
	    return false;
	}

	if (filePath == null || filePath.trim().isEmpty()) {
	    logger.error("File path is null or empty");
	    return false;
	}

	try {
	    Path path = Paths.get(filePath);

	    // Create parent directories if they don't exist
	    if (path.getParent() != null) {
		Files.createDirectories(path.getParent());
	    }

	    try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, append))) {
		// Write separator if appending to existing file
		if (append && Files.exists(path) && Files.size(path) > 0) {
		    writer.newLine();
		    writer.write("==================================");
		    writer.newLine();
		} else {
		    // Write header for new file
		    writer.write("==================================");
		    writer.newLine();
		}

		// Write all messages
		for (int i = 0; i < messages.size(); i++) {
		    MessageEntry entry = messages.get(i);
		    String message = "[" + entry.getTimestamp() + "] ===> " + entry.getText();
		    writer.write(message);
		    writer.newLine();
		}

		writer.flush();
		logger.info("Successfully updated file: {} with {} messages (append: {})", filePath, messages.size(),
			append);
		System.out.println("Successfully updated file: " + filePath + " with " + messages.size() + " messages");
		return true;
	    }
	} catch (IOException e) {
	    logger.error("Error updating file {}: {}", filePath, e.getMessage(), e);
	    System.out.println("Error updating file: " + e.getMessage());
	    return false;
	} catch (Exception e) {
	    logger.error("Unexpected error updating file {}: {}", filePath, e.getMessage(), e);
	    System.out.println("Unexpected error updating file: " + e.getMessage());
	    return false;
	}
    }

    /**
     * Update a text file with all stored messages (appends to existing file by
     * default).
     * 
     * @param filePath The path to the text file (e.g.,
     *                 "C:\\Users\\user\\Desktop\\Notes.txt")
     * @return true if the file was successfully updated, false otherwise
     */
    public static boolean updateTxtFileWithMessages(String filePath) {
	return updateTxtFileWithMessages(filePath, true);
    }

    /**
     * Show a Yes/No popup dialog and store the result. If user clicks Yes, stores
     * "yes" in messages. If user clicks No, stores "no" in messages.
     * 
     * @param message The message/question to display in the popup
     * @param title   The title of the popup dialog
     * @return true if user clicked Yes, false if user clicked No or closed the
     *         dialog
     */
    public static boolean showYesNoPopupAndStore(String message, String title) {
	if (message == null || message.trim().isEmpty()) {
	    message = "Do you want to continue?";
	}
	if (title == null || title.trim().isEmpty()) {
	    title = "Confirmation";
	}

	// Show Yes/No dialog
	int response = JOptionPane.showConfirmDialog(null, message, title, JOptionPane.YES_NO_OPTION,
		JOptionPane.QUESTION_MESSAGE);

	// Store result based on user choice
	if (response == JOptionPane.YES_OPTION) {
	    storeMessage("yes");
	    logger.info("User selected Yes, stored 'yes' in messages");
	    return true;
	} else {
	    storeMessage("no");
	    logger.info("User selected No, stored 'no' in messages");
	    return false;
	}
    }

    /**
     * Show a Yes/No popup dialog and store the result (with default title).
     * 
     * @param message The message/question to display in the popup
     * @return true if user clicked Yes, false if user clicked No or closed the
     *         dialog
     */
    public static boolean showYesNoPopupAndStore(String message) {
	return showYesNoPopupAndStore(message, "Confirmation");
    }

    /**
     * Show a Yes/No popup dialog, store the result, and print it immediately.
     * 
     * @param message The message/question to display in the popup
     * @param title   The title of the popup dialog
     * @return true if user clicked Yes, false if user clicked No or closed the
     *         dialog
     */
    public static boolean showYesNoPopupStoreAndPrint(String message, String title) {
	boolean result = showYesNoPopupAndStore(message, title);

	// Print the last message (which is the yes/no result)
	if (!messages.isEmpty()) {
	    MessageEntry lastEntry = messages.get(messages.size() - 1);
	    System.out.println("Stored result: " + lastEntry.toString());
	}

	return result;
    }

    /**
     * Show a Yes/No popup dialog, store the result, and print it immediately (with
     * default title).
     * 
     * @param message The message/question to display in the popup
     * @return true if user clicked Yes, false if user clicked No or closed the
     *         dialog
     */
    public static boolean showYesNoPopupStoreAndPrint(String message) {
	return showYesNoPopupStoreAndPrint(message, "Confirmation");
    }

    /**
     * Print all messages to notepad file (legacy method - improved). Types all
     * stored messages into the notepad file.
     */
    public static void printNotepad() {
	if (messages.isEmpty()) {
	    logger.warn("No messages to print to notepad");
	    System.out.println("No messages to print to notepad");
	    return;
	}

	try {
	    logger.info("Printing {} messages to notepad", messages.size());

	    for (int i = 0; i < messages.size(); i++) {
		MessageEntry entry = messages.get(i);
		String messageText = entry.toString();

		SikuliService.pressEnter();
		typeInNotepad(messageText);
		Thread.sleep(1000);
		SikuliService.pressEnter();

		logger.debug("Printed message {} of {} to notepad", (i + 1), messages.size());
	    }

	    logger.info("Successfully printed all messages to notepad");
	} catch (Exception e) {
	    logger.error("Error printing messages to notepad: {}", e.getMessage(), e);
	}
    }

    /**
     * Get current timestamp in MM/dd/yyyy HH:mm:ss format.
     * 
     * @return Formatted timestamp string (e.g., "12/05/2025 04:17:45")
     */
    public static String getCurrentTimestamp() {
	LocalDateTime now = LocalDateTime.now();
	DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss");
	String timestamp = now.format(formatter);
	logger.info("Generated timestamp: {}", timestamp);
	return timestamp;
    }

    /**
     * Get current timestamp in MM/dd/yyyy HH:mm:ss format with AM/PM.
     * 
     * @return Formatted timestamp string with AM/PM (e.g., "12/05/2025 04:17:45
     *         AM")
     */
    public static String getCurrentTimestampWithAMPM() {
	LocalDateTime now = LocalDateTime.now();
	DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm:ss a");
	String timestamp = now.format(formatter);
	logger.info("Generated timestamp with AM/PM: {}", timestamp);
	return timestamp;
    }

    /**
     * Get current timestamp in bracket format: [MM-dd-yyyy:hh:mma] Example:
     * [10-20-2025:10:54PM]
     * 
     * @return Formatted timestamp string in bracket format
     */
    public static String getCurrentTimestampBracketFormat() {
	LocalDateTime now = LocalDateTime.now();
	DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd-yyyy:hh:mm:ssa");

	String timestamp = now.format(formatter);
	logger.debug("Generated timestamp in bracket format: {}", timestamp);
	return timestamp;
    }

    /**
     * Type text in notepad at the current cursor position.
     * 
     * @param text The text to type
     * @return true if typing was successful, false otherwise
     */
    public static boolean typeInNotepad(String text) {
	if (text == null || text.isEmpty()) {
	    logger.warn("Text to type is null or empty");
	    return false;
	}

	try {
	    RobotUtil.hotKey(KeyEvent.VK_WINDOWS, KeyEvent.VK_R);
	    Thread.sleep(2000);

	    SikuliService.typeText("C:\\Users\\umeshk\\Desktop\\Notes.txt");
	    Thread.sleep(2000);
	    SikuliService.pressEnter();
	    Thread.sleep(2000);
	    logger.info("Typing text in notepad: {}", text);
	    SikuliService.pressEnter();
	    boolean success = SikuliService.typeText(text);
	    if (success) {
		logger.info("Successfully typed text in notepad");
	    } else {
		logger.error("Failed to type text in notepad");
	    }
	    return success;
	} catch (Exception e) {
	    logger.error("Error typing text in notepad: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Type text with current timestamp in notepad. Format: "text MM/dd/yyyy
     * HH:mm:ss"
     * 
     * @param text The text to type (before timestamp)
     * @return true if typing was successful, false otherwise
     */
    public static boolean typeTextWithTimestamp(String text) {
	String timestamp = getCurrentTimestamp();
	String textWithTimestamp = text + " " + timestamp;
	logger.info("Typing text with timestamp: {}", textWithTimestamp);
	return typeInNotepad(textWithTimestamp);
    }

    /**
     * Type text with current timestamp (with AM/PM) in notepad. Format: "text
     * MM/dd/yyyy hh:mm:ss AM/PM"
     * 
     * @param text The text to type (before timestamp)
     * @return true if typing was successful, false otherwise
     */
    public static boolean typeTextWithTimestampAMPM(String text) {
	String timestamp = getCurrentTimestampWithAMPM();
	String textWithTimestamp = text + " " + timestamp;
	logger.info("Typing text with timestamp (AM/PM): {}", textWithTimestamp);
	return typeInNotepad(textWithTimestamp);
    }

    /**
     * Type text in notepad with timestamp in a specific format. Format: "text >
     * MM/dd/yyyy HH:mm:ss"
     * 
     * @param text The text to type (before timestamp)
     * @return true if typing was successful, false otherwise
     */
    public static boolean typeTextWithTimestampArrow(String text) {
	String timestamp = getCurrentTimestamp();
	String textWithTimestamp = timestamp + " > " + text;
	logger.info("Typing text with timestamp (arrow format): {}", textWithTimestamp);
	return typeInNotepad(textWithTimestamp);
    }

    /**
     * Type text in notepad with timestamp in billing notes format. Format: "text
     * MM/dd/yyyy HH:mm:ss AM/PM >"
     * 
     * @param text The text to type (before timestamp)
     * @return true if typing was successful, false otherwise
     */
    public static boolean typeTextWithBillingNotesFormat(String text) {
	String timestamp = getCurrentTimestampWithAMPM();
	String textWithTimestamp = text + " " + timestamp + " >";
	logger.info("Typing text with billing notes format: {}", textWithTimestamp);
	return typeInNotepad(textWithTimestamp);
    }

    /**
     * Type text in notepad after clicking on a notepad image/area. First clicks on
     * the notepad area, then types the text.
     * 
     * @param notepadImageName Image name to identify the notepad area
     * @param text             The text to type
     * @param timeout          Timeout in seconds to wait for notepad to appear
     * @return true if typing was successful, false otherwise
     */
    public static boolean clickAndTypeInNotepad(String notepadImageName, String text, int timeout) {
	try {
	    logger.info("Clicking on notepad: {} and typing text", notepadImageName);
	    boolean clicked = SikuliService.click(notepadImageName, timeout);
	    if (!clicked) {
		logger.error("Failed to click on notepad: {}", notepadImageName);
		return false;
	    }

	    // Wait a bit for notepad to be ready
	    Thread.sleep(1000);

	    return typeInNotepad(text);
	} catch (InterruptedException e) {
	    Thread.currentThread().interrupt();
	    logger.error("Thread interrupted while typing in notepad", e);
	    return false;
	} catch (Exception e) {
	    logger.error("Error clicking and typing in notepad: {}", e.getMessage(), e);
	    return false;
	}
    }

    /**
     * Type text with timestamp in notepad after clicking on a notepad image/area.
     * 
     * @param notepadImageName Image name to identify the notepad area
     * @param text             The text to type (before timestamp)
     * @param timeout          Timeout in seconds to wait for notepad to appear
     * @return true if typing was successful, false otherwise
     */
    public static boolean clickAndTypeTextWithTimestamp(String notepadImageName, String text, int timeout) {
	String timestamp = getCurrentTimestampWithAMPM();
	String textWithTimestamp = text + " " + timestamp + " >";
	return clickAndTypeInNotepad(notepadImageName, textWithTimestamp, timeout);
    }

    /**
     * Type text in notepad after clicking on a notepad image/area (with default
     * timeout).
     * 
     * @param notepadImageName Image name to identify the notepad area
     * @param text             The text to type
     * @return true if typing was successful, false otherwise
     */
    public static boolean clickAndTypeInNotepad(String notepadImageName, String text) {
	return clickAndTypeInNotepad(notepadImageName, text, 30);
    }
}
