package com.WL;

import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Walks the Evolent clinical questionnaire, screenshots each question, and
 * reads the question, its radio options, and the Q/A History with local OCR. No model call.
 * Stops when {@code print.png} is visible.
 */
public class MakeQuestions {

    private static final Logger logger = LoggerFactory.getLogger(MakeQuestions.class);
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final ScreenshotService screenshotService;
    private final String doneImageName;
    private final String nextButtonImage;
    private final int maxQuestions;
    private final double startXPercent;
    private final double startYPercent;
    private final double widthPercent;
    private final double heightPercent;
    private final Path outputFile;
    private final String screenshotBaseName;

    public static void main(String[] args) throws Exception {
	System.out.println("Switch to the first Evolent question. Capture starts in 5 seconds.");
	Thread.sleep(5000);
	Map<String, Object> questions = new MakeQuestions().collect();
	System.out.println(JSON.writerWithDefaultPrettyPrinter().writeValueAsString(questions));
    }
    
    public MakeQuestions() {
	this(new ScreenshotService(), "print.png", "Next.png", 15, 5, 20, 80, 80.67,
		Path.of("resources", "jsonfolder", "questions.json"), "questions");
    }

    public MakeQuestions(ScreenshotService screenshotService, String doneImageName, String nextButtonImage,
	    int maxQuestions, double startXPercent, double startYPercent, double widthPercent, double heightPercent,
	    Path outputFile, String screenshotBaseName) {
	this.screenshotService = screenshotService;
	this.doneImageName = doneImageName;
	this.nextButtonImage = nextButtonImage;
	this.maxQuestions = maxQuestions;
	this.startXPercent = startXPercent;
	this.startYPercent = startYPercent;
	this.widthPercent = widthPercent;
	this.heightPercent = heightPercent;
	this.outputFile = outputFile;
	this.screenshotBaseName = screenshotBaseName;
    }

    /**
     * Screenshots each question, clicks Next, and writes the options plus one
     * {@code "Q/A History"} string taken from the latest screen that had history.
     */
    public Map<String, Object> collect() throws IOException, InterruptedException {
	Map<String, Object> questions = new LinkedHashMap<>();
	String history = "";
	int seen = 0;

	while (seen < maxQuestions && !isDoneScreen()) {
	    String imagePath = screenshotService.takeScreenshot(screenshotBaseName + "_" + (seen + 1), startXPercent,
		    startYPercent, widthPercent, heightPercent);
	    String ocr = SikuliService.doOCRForFile(new File(imagePath));
	    ParsedQuestion parsed = parse(ocr);
	    if (parsed != null) {
		questions.putIfAbsent(parsed.question(), parsed.options());
		if (!parsed.history().isBlank()) {
		    history = parsed.history();
		}
		logger.info("Question '{}' with {} options", parsed.question(), parsed.options().size());
	    } else {
		logger.warn("No question parsed from {}", imagePath);
	    }

	    seen++;
	    if (isDoneScreen()) {
		break;
	    }
	    SikuliService.click(nextButtonImage, 5);
	    SikuliService.pressEnter();
	    Thread.sleep(2000);
	}

	if (!history.isBlank()) {
	    questions.put("Q/A History", history);
	}

	if (outputFile.getParent() != null) {
	    Files.createDirectories(outputFile.getParent());
	}
	JSON.writeValue(outputFile.toFile(), questions);
	int questionCount = history.isBlank() ? questions.size() : questions.size() - 1;
	logger.info("Wrote {} questions to {}", questionCount, outputFile.toAbsolutePath());
	return questions;
    }

    private boolean isDoneScreen() {
	try {
	    return new SikuliService().isElementDisplayed(doneImageName);
	} catch (Exception e) {
	    logger.debug("Done screen check failed: {}", e.getMessage());
	    return false;
	}
    }

    /**
     * Turns OCR text into one question, lettered options, and the Q/A History
     * lines under that heading. Previous and Next are left out.
     */
    static ParsedQuestion parse(String ocr) {
	if (ocr == null || ocr.isBlank()) {
	    return null;
	}
	List<String> lines = new ArrayList<>();
	for (String raw : ocr.split("\\R")) {
	    String line = raw.trim().replaceAll("\\s+", " ");
	    if (line.isEmpty() || isButton(line)) {
		continue;
	    }
	    lines.add(line);
	}

	StringBuilder question = new StringBuilder();
	int index = 0;
	while (index < lines.size()) {
	    String line = lines.get(index);
	    if (isHistoryHeader(line)) {
		return null;
	    }
	    if (question.length() > 0) {
		question.append(' ');
	    }
	    question.append(line);
	    index++;
	    if (line.contains("?")) {
		break;
	    }
	}
	String questionText = question.toString().trim();
	if (questionText.isEmpty() || !questionText.contains("?")) {
	    return null;
	}

	Map<String, String> options = new LinkedHashMap<>();
	int optionIndex = 0;
	while (index < lines.size() && !isHistoryHeader(lines.get(index))) {
	    String option = stripRadioMarker(lines.get(index));
	    if (!option.isEmpty()) {
		options.put(letterKey(optionIndex), option);
		optionIndex++;
	    }
	    index++;
	}
	if (options.isEmpty()) {
	    return null;
	}

	String history = "";
	if (index < lines.size() && isHistoryHeader(lines.get(index))) {
	    List<String> historyLines = new ArrayList<>();
	    String remainder = historyRemainder(lines.get(index));
	    if (!remainder.isEmpty()) {
		historyLines.add(remainder);
	    }
	    index++;
	    while (index < lines.size()) {
		historyLines.add(lines.get(index));
		index++;
	    }
	    history = String.join("\n", historyLines).trim();
	}
	return new ParsedQuestion(questionText, options, history);
    }

    /** Text that follows {@code Q/A History:} on the same OCR line. */
    private static String historyRemainder(String line) {
	int colon = line.indexOf(':');
	if (colon < 0 || colon >= line.length() - 1) {
	    return "";
	}
	return line.substring(colon + 1).trim();
    }

    private static boolean isHistoryHeader(String line) {
	String letters = line.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
	return letters.startsWith("qahistory");
    }

    private static boolean isButton(String line) {
	String letters = line.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
	return letters.equals("previous") || letters.equals("next") || letters.equals("previousnext");
    }

    /** Drops a leading radio-button glyph that OCR often reads as o, 0, or a circle. */
    private static String stripRadioMarker(String line) {
	return line.replaceFirst("^(?:[oO0©°•●○◯|lI])\\s+", "").trim();
    }

    private static String letterKey(int index) {
	StringBuilder key = new StringBuilder();
	int n = index;
	do {
	    key.insert(0, (char) ('a' + (n % 26)));
	    n = (n / 26) - 1;
	} while (n >= 0);
	return key.toString();
    }

    record ParsedQuestion(String question, Map<String, String> options, String history) {
    }
}
