package com.automation.ai;

import com.WL.core.Point;
import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Automates the Evolent clinical Q/A wizard. Selects answers from the saved
 * document or configured lookup and advances until
 * {@code print.png} appears or {@code maxQuestions} is reached.
 */
public class ClinicalQAFlowService {

    private static final Logger logger = LoggerFactory.getLogger(ClinicalQAFlowService.class);
    private static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private final ScreenshotService screenshotService;
    private final LLMServiceImageToJson imageToJson;
    private final String lookupPath;
    private final String documentText;
    private final String requestContext;
    private final String doneImageName;
    private final int maxQuestions;
    private final String screenshotBaseName;
    private final double startXPercent;
    private final double startYPercent;
    private final double widthPercent;
    private final double heightPercent;
    private final long pauseAfterClickMs;
    private final long pauseAfterNextMs;
    private final long pauseAfterQuestionMs;
    private final boolean clickNextAfterAnswer;
    private final String nextButtonImage;
    private final boolean liveMode;
    private final int maxIdleRounds;

    private ClinicalQAFlowService(Builder builder) {
	this.screenshotService = builder.screenshotService;
	this.imageToJson = builder.imageToJson;
	this.lookupPath = builder.lookupPath;
	this.documentText = builder.documentText;
	this.requestContext = builder.requestContext;
	this.doneImageName = builder.doneImageName;
	this.maxQuestions = builder.maxQuestions;
	this.screenshotBaseName = builder.screenshotBaseName;
	this.startXPercent = builder.startXPercent;
	this.startYPercent = builder.startYPercent;
	this.widthPercent = builder.widthPercent;
	this.heightPercent = builder.heightPercent;
	this.pauseAfterClickMs = builder.pauseAfterClickMs;
	this.pauseAfterNextMs = builder.pauseAfterNextMs;
	this.pauseAfterQuestionMs = builder.pauseAfterQuestionMs;
	this.clickNextAfterAnswer = builder.clickNextAfterAnswer;
	this.nextButtonImage = builder.nextButtonImage;
	this.liveMode = builder.liveMode;
	this.maxIdleRounds = builder.maxIdleRounds;
    }

    public static Builder builder() {
	return new Builder();
    }

    /**
     * Runs the Q/A loop: screenshot → detect question screen → answer → click →
     * Next, until {@link #doneImageName} is visible or {@link #maxQuestions}
     * answered.
     */
    public ClinicalQAFlowResult run() throws IOException, InterruptedException {
        List<Map<String, Object>> answered = new ArrayList<>();
        int questionCount = 0;
        int idleRounds = 0;
        boolean doneByPrint = false;

        // CHANGED: read codes.json, detailsTab.json, and the full OCR file once
        Map<String, Object> caseUnderstanding = null;
        if (documentText != null) {
            caseUnderstanding = imageToJson.understandCase(documentText, requestContext);
        }

        while (questionCount < maxQuestions) {
            if (isDoneScreen()) {
                doneByPrint = true;
                logger.info("Done image '{}' found — stopping Q/A loop", doneImageName);
                break;
            }

            String imagePath = captureScreenshot(questionCount);
            Map<String, Object> detection = documentText == null
                    ? imageToJson.isClinicalQuestionScreen(imagePath)
                    // CHANGED: was selectClinicalAnswerFromDocument(imagePath, documentText, requestContext)
                    : imageToJson.selectClinicalAnswerFromCase(imagePath, caseUnderstanding, documentText);
            boolean isQuestion = Boolean.TRUE.equals(detection.get("is_question_screen"));

            if (!isQuestion) {
                logger.info("Screen is not a clinical Q/A question (screenshot: {})", imagePath);
                idleRounds++;
                if (isDoneScreen()) {
                    doneByPrint = true;
                    break;
                }
                if (idleRounds >= maxIdleRounds) {
                    logger.warn("Stopping after {} non-question screens without print image", maxIdleRounds);
                    break;
                }
                Thread.sleep(2000);
                continue;
            }

            idleRounds = 0;

            Map<String, Object> result = documentText == null
                    ? imageToJson.selectClinicalAnswer(imagePath, lookupPath)
                    : detection;
            answered.add(result);

            String imageAnswer = stringVal(result.get("image_answer"));
            if (imageAnswer.isBlank()) {
                imageAnswer = stringVal(result.get("selected_answer"));
            }

            logger.info("Q{} question='{}' source='{}' click='{}'", questionCount + 1, result.get("question"),
                    result.get("source"), imageAnswer);

            if (liveMode) {
                if (documentText != null) {
                    clickDocumentAnswer(imageAnswer);
                } else if (!imageAnswer.isBlank() && !SikuliService.clickText(imageAnswer)) {
                    logger.warn("Failed to click answer text: {}", imageAnswer);
                }
                clickNext();
            }

            Thread.sleep(pauseAfterQuestionMs);
            questionCount++;
        }

        if (!doneByPrint && liveMode) {
            doneByPrint = SikuliService.waitUntilLoad(doneImageName, 60, 0.8);
        } else if (!doneByPrint) {
            doneByPrint = isDoneScreen();
        }

        return new ClinicalQAFlowResult(questionCount, answered, doneByPrint);
    }

    private void clickDocumentAnswer(String answer) throws IOException {
	int left = (int) Math.floor(startXPercent);
	int top = (int) Math.floor(startYPercent);
	int right = (int) Math.ceil(startXPercent + widthPercent);
	int bottom = (int) Math.ceil(startYPercent + heightPercent);
	int[] region = {left, top, right - left, bottom - top};
	List<Point> matches = SikuliService.findTextCoordinates(answer, true, region, true);
	if (matches.size() != 1) {
	    throw new IOException("Could not locate a unique matching answer in the questionnaire region");
	}
	Point target = matches.get(0);
	if (!TextService.clickAtLocation(new java.awt.Point(target.getX(), target.getY()))) {
	    throw new IOException("Could not click the matching answer in the questionnaire region");
	}
    }

    private void clickNext() throws InterruptedException {
	if (!clickNextAfterAnswer) {
	    return;
	}
	Thread.sleep(2000);
//
//	boolean nextClicked = TextService.clickText("Next");
//	if (!nextClicked && nextButtonImage != null && !nextButtonImage.isBlank()) {
//	    nextClicked = SikuliService.click(nextButtonImage, 5);
//	}
//	if (nextClicked) {
//	    logger.info("Clicked Next");
//	} else {
//	    logger.warn("Failed to click Next — tried text 'Next' and image '{}'", nextButtonImage);
//	}
	SikuliService.click(nextButtonImage, 5);
	SikuliService.pressEnter();
	Thread.sleep(pauseAfterNextMs);
    }

    private String captureScreenshot(int index) throws IOException {
	String name = screenshotBaseName + "_" + (index + 1);
	return screenshotService.takeScreenshot(name, startXPercent, startYPercent, widthPercent, heightPercent);
    }

    private boolean isDoneScreen() {
	if (!liveMode) {
	    return false;
	}
	try {
	    return new SikuliService().isElementDisplayed(doneImageName);
	} catch (Exception e) {
	    logger.debug("Done screen check failed: {}", e.getMessage());
	    return false;
	}
    }

    private static String stringVal(Object o) {
	return o == null ? "" : String.valueOf(o).trim();
    }

    public record ClinicalQAFlowResult(int questionsAnswered, List<Map<String, Object>> answers,
	    boolean completedByPrintImage) {
    }

    public static final class Builder {
	private ScreenshotService screenshotService = new ScreenshotService();
	private LLMServiceImageToJson imageToJson = new LLMServiceImageToJson(new LLMService());
	private String lookupPath = "resources/clinical_qa.csv";
	private String documentText;
	private String requestContext = "";
	private String doneImageName = "print.png";
	private int maxQuestions = 5;
	private String screenshotBaseName = "clinical_qa";
	private double startXPercent = 5;
	private double startYPercent = 40;
	private double widthPercent = 80;
	private double heightPercent = 50.67;
	private long pauseAfterClickMs = 1000;
	private long pauseAfterNextMs = 500;
	private long pauseAfterQuestionMs = 3000;
	private boolean clickNextAfterAnswer = true;
	private String nextButtonImage = "next.png";
	private boolean liveMode = true;
	private int maxIdleRounds = 3;

	public Builder screenshotService(ScreenshotService screenshotService) {
	    this.screenshotService = screenshotService;
	    return this;
	}

	public Builder imageToJson(LLMServiceImageToJson imageToJson) {
	    this.imageToJson = imageToJson;
	    return this;
	}

	public Builder lookupPath(String lookupPath) {
	    this.lookupPath = lookupPath;
	    return this;
	}

	/** Loads the case's UTF-8 OCR file from resources/ragFiles for the vision prompt. */
	public Builder dataFile(String fileName) throws IOException {
	    if (fileName == null || fileName.isBlank()) {
		throw new IllegalArgumentException("dataFile must be the saved OCR filename for this case");
	    }
	    Path directory = Path.of("resources", "ragFiles");
	    Path file = directory.resolve(fileName).normalize();
	    if (!directory.equals(file.getParent())) {
		throw new IllegalArgumentException("dataFile must name a file directly in resources/ragFiles");
	    }
	    String text = Files.readString(file);
	    if (text.isBlank()) {
		throw new IOException("The saved OCR file contains no text");
	    }
	    this.documentText = text;
	    return this;
	}

	/** Loads the current request metadata used to locate matching evidence in the OCR file. */
	public Builder requestContextFiles(Path codesFile, Path detailsFile) throws IOException {
	    JsonNode codes = readRequestContext(codesFile);
	    JsonNode details = readRequestContext(detailsFile);
	    this.requestContext = JSON.writeValueAsString(Map.of("codes", codes, "detailsTab", details));
	    return this;
	}

	private static JsonNode readRequestContext(Path path) throws IOException {
	    JsonNode context = JSON.readTree(Files.readString(path));
	    if (context == null || !context.isObject() || context.isEmpty() || context.has("error") || context.has("raw")) {
		throw new IOException("Expected a current request JSON object in " + path);
	    }
	    return context;
	}

	public Builder doneImageName(String doneImageName) {
	    this.doneImageName = doneImageName;
	    return this;
	}

	public Builder maxQuestions(int maxQuestions) {
	    this.maxQuestions = maxQuestions;
	    return this;
	}

	public Builder screenshotBaseName(String screenshotBaseName) {
	    this.screenshotBaseName = screenshotBaseName;
	    return this;
	}

	public Builder screenshotRegion(double startX, double startY, double width, double height) {
	    this.startXPercent = startX;
	    this.startYPercent = startY;
	    this.widthPercent = width;
	    this.heightPercent = height;
	    return this;
	}

	public Builder pauseAfterClickMs(long ms) {
	    this.pauseAfterClickMs = ms;
	    return this;
	}

	public Builder pauseAfterNextMs(long ms) {
	    this.pauseAfterNextMs = ms;
	    return this;
	}

	public Builder pauseAfterQuestionMs(long ms) {
	    this.pauseAfterQuestionMs = ms;
	    return this;
	}

	public Builder clickNextAfterAnswer(boolean clickNext) {
	    this.clickNextAfterAnswer = clickNext;
	    return this;
	}

	/** Optional Sikuli image fallback when text click on "Next" fails. */
	public Builder nextButtonImage(String nextButtonImage) {
	    this.nextButtonImage = nextButtonImage;
	    return this;
	}

	/**
	 * When false, only screenshots + AI (no Sikuli clicks). Useful for dry runs.
	 */
	public Builder liveMode(boolean liveMode) {
	    this.liveMode = liveMode;
	    return this;
	}

	public Builder maxIdleRounds(int maxIdleRounds) {
	    this.maxIdleRounds = maxIdleRounds;
	    return this;
	}

	public ClinicalQAFlowService build() {
	    if (!requestContext.isEmpty() && documentText == null) {
		throw new IllegalStateException("A dataFile is required with requestContextFiles");
	    }
	    return new ClinicalQAFlowService(this);
	}
    }
}
