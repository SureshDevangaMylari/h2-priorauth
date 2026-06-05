package com.automation.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.github.cdimascio.dotenv.Dotenv;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;
import java.util.Base64;

/**
 * Eligibility Reader - Extracts eligibility information from insurance
 * eligibility verification screens This is a standalone class that does not
 * modify any existing files
 */
public class EligibilityReader {
    private static final Logger logger = LoggerFactory.getLogger(EligibilityReader.class);
    private final String apiKey;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String MODEL = "claude-sonnet-4-20250514";
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private final HttpClient httpClient;

    public EligibilityReader(String apiKey) {
	this.apiKey = apiKey != null ? apiKey : System.getenv("ANTHROPIC_API_KEY");
	if (this.apiKey == null || this.apiKey.isEmpty()) {
	    throw new IllegalArgumentException(
		    "API key not provided. Set ANTHROPIC_API_KEY environment variable " + "or pass apiKey parameter");
	}

	this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
    }

    /**
     * Get media type from file extension
     */
    private String getMediaType(String imagePath) {
	if (imagePath == null)
	    return "image/png";
	String lowerPath = imagePath.toLowerCase();
	if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg")) {
	    return "image/jpeg";
	} else if (lowerPath.endsWith(".gif")) {
	    return "image/gif";
	} else if (lowerPath.endsWith(".webp")) {
	    return "image/webp";
	}
	return "image/png";
    }

    /**
     * Read eligibility information from image
     * 
     * @param imagePath Path to the eligibility verification screen image
     * @return JsonNode containing extracted eligibility data
     */
    public JsonNode readEligibility(String imagePath) {
	try {
	    logger.info("Reading eligibility from image: {}", imagePath);

	    if (!Files.exists(Paths.get(imagePath))) {
		ObjectNode errorResult = objectMapper.createObjectNode();
		errorResult.put("error", "Image file not found: " + imagePath);
		errorResult.put("status", "error");
		return errorResult;
	    }

	    // Read image file and convert to base64
	    byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
	    String base64Image = Base64.getEncoder().encodeToString(imageBytes);
	    String mediaType = getMediaType(imagePath);

	    // Call Claude API with eligibility extraction prompt
	    String prompt = buildEligibilityPrompt();
	    String responseText = callClaudeAPI(prompt, base64Image, mediaType, 8192, 0.1f);

	    // Extract JSON from response
	    responseText = extractJsonFromResponse(responseText);

	    if (responseText != null && !responseText.isEmpty()) {
		return objectMapper.readTree(responseText);
	    }

	    return objectMapper.createObjectNode().put("status", "error").put("error", "Could not parse response");

	} catch (Exception e) {
	    logger.error("Error reading eligibility: {}", e.getMessage(), e);
	    return objectMapper.createObjectNode().put("status", "error").put("error", e.getMessage());
	}
    }

    /**
     * Build eligibility extraction prompt - only extracts eligibility status from
     * header
     */
    private String buildEligibilityPrompt() {
	return "Analyze this insurance eligibility verification screen and extract ONLY the complete header/title text exactly as it appears.\n\n"
		+ "Look for the main header or title at the top of the screen that indicates eligibility status.\n\n"
		+ "Return JSON with this EXACT structure:\n\n" + "{\n"
		+ "    \"header\": \"Complete header text exactly as shown in the image\"\n" + "}\n\n" + "EXTRACTION RULES:\n"
		+ "1. Focus ONLY on the header/title area at the top of the screen\n"
		+ "2. Extract the COMPLETE header text exactly as it appears - preserve all words, capitalization, and punctuation\n"
		+ "3. Examples of what to extract:\n"
		+ "   - If header shows \"Member is Eligible\" → return exactly \"Member is Eligible\"\n"
		+ "   - If header shows \"Member is Not Eligible\" → return exactly \"Member is Not Eligible\"\n"
		+ "   - If header shows \"Eligible\" → return exactly \"Eligible\"\n"
		+ "   - If header shows \"Not Eligible\" → return exactly \"Not Eligible\"\n"
		+ "   - Extract the complete header text with all words, don't abbreviate or modify it\n"
		+ "4. DO NOT extract any other information (search criteria, subscriber info, coverage details, etc.)\n"
		+ "5. ONLY extract the header/title text from the top of the screen\n"
		+ "6. Preserve the exact text as shown - same capitalization, same words, same punctuation\n\n" + "EXAMPLES:\n\n" + "Example 1:\n"
		+ "Input: Header shows \"Member is Eligible\"\n" + "Output:\n" + "{\n"
		+ "    \"header\": \"Member is Eligible\"\n" + "}\n\n" + "Example 2:\n"
		+ "Input: Header shows \"Member is Not Eligible\"\n" + "Output:\n" + "{\n"
		+ "    \"header\": \"Member is Not Eligible\"\n" + "}\n\n"
		+ "Return ONLY valid JSON, no markdown, no explanations. Start with { and end with }.";
    }

    /**
     * Call Claude API with the given prompt and image
     */
    private String callClaudeAPI(String prompt, String base64Image, String mediaType, int maxTokens,
	    float temperature) {
	try {
	    logger.info("Calling Claude API for eligibility extraction");

	    // Build the request body
	    ObjectNode requestBody = objectMapper.createObjectNode();
	    requestBody.put("model", MODEL);
	    requestBody.put("max_tokens", maxTokens);
	    requestBody.put("temperature", temperature);

	    // Build messages array
	    ObjectNode message = objectMapper.createObjectNode();
	    message.put("role", "user");

	    // Build content array with image and text
	    ArrayNode contentArray = objectMapper.createArrayNode();

	    // Add image
	    ObjectNode imageContent = objectMapper.createObjectNode();
	    imageContent.put("type", "image");
	    ObjectNode imageSource = objectMapper.createObjectNode();
	    imageSource.put("type", "base64");
	    imageSource.put("media_type", mediaType);
	    imageSource.put("data", base64Image);
	    imageContent.set("source", imageSource);
	    contentArray.add(imageContent);

	    // Add text prompt
	    ObjectNode textContent = objectMapper.createObjectNode();
	    textContent.put("type", "text");
	    textContent.put("text", prompt);
	    contentArray.add(textContent);

	    message.set("content", contentArray);
	    requestBody.set("messages", objectMapper.createArrayNode().add(message));

	    String requestBodyJson = objectMapper.writeValueAsString(requestBody);

	    // Create HTTP request
	    HttpRequest request = HttpRequest.newBuilder().uri(URI.create(API_URL))
		    .header("Content-Type", "application/json").header("x-api-key", apiKey)
		    .header("anthropic-version", "2023-06-01")
		    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson)).timeout(Duration.ofSeconds(120))
		    .build();

	    // Send request
	    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

	    if (response.statusCode() == 200) {
		JsonNode responseJson = objectMapper.readTree(response.body());
		JsonNode content = responseJson.get("content");
		if (content != null && content.isArray() && content.size() > 0) {
		    JsonNode firstContent = content.get(0);
		    JsonNode text = firstContent.get("text");
		    if (text != null) {
			return text.asText();
		    }
		}
		logger.warn("Unexpected response structure: {}", response.body());
		return response.body();
	    } else {
		logger.error("Claude API error: {} - {}", response.statusCode(), response.body());
		return "{\"error\": \"API error: " + response.statusCode() + "\"}";
	    }
	} catch (Exception e) {
	    logger.error("Error calling Claude API: {}", e.getMessage(), e);
	    return "{\"error\": \"" + e.getMessage() + "\"}";
	}
    }

    /**
     * Extract JSON from Claude's response text
     */
    private String extractJsonFromResponse(String responseText) {
	if (responseText == null)
	    return "";

	responseText = responseText.trim();

	// Try to extract JSON from markdown code blocks
	if (responseText.contains("```json")) {
	    int jsonStart = responseText.indexOf("```json") + 7;
	    int jsonEnd = responseText.indexOf("```", jsonStart);
	    if (jsonEnd > jsonStart) {
		return responseText.substring(jsonStart, jsonEnd).trim();
	    }
	} else if (responseText.contains("```")) {
	    int jsonStart = responseText.indexOf("```") + 3;
	    int jsonEnd = responseText.indexOf("```", jsonStart);
	    if (jsonEnd > jsonStart) {
		return responseText.substring(jsonStart, jsonEnd).trim();
	    }
	}

	// Try to find JSON object/array directly
	int jsonStart = responseText.indexOf("{");
	if (jsonStart == -1) {
	    jsonStart = responseText.indexOf("[");
	}

	if (jsonStart != -1) {
	    int jsonEnd = responseText.lastIndexOf("}") + 1;
	    if (jsonEnd <= jsonStart) {
		jsonEnd = responseText.lastIndexOf("]") + 1;
	    }
	    if (jsonEnd > jsonStart) {
		return responseText.substring(jsonStart, jsonEnd).trim();
	    }
	}

	return responseText;
    }

    /**
     * Read eligibility from image (static convenience method) Automatically loads
     * API key from environment
     * 
     * @param imagePath Path to the eligibility verification screen image
     * @return Map containing eligibility data
     */
    public static Map<String, Object> readEligibilityFromImage(String imagePath) {
	try {
	    Dotenv dotenv = Dotenv.load();
	    String apiKey = dotenv.get("ANTHROPIC_API_KEY");
	    if (apiKey == null || apiKey.isEmpty()) {
		Map<String, Object> error = new HashMap<>();
		error.put("status", "error");
		error.put("error", "ANTHROPIC_API_KEY environment variable not set");
		return error;
	    }

	    EligibilityReader reader = new EligibilityReader(apiKey);
	    JsonNode result = reader.readEligibility(imagePath);
	    @SuppressWarnings("unchecked")
	    Map<String, Object> resultMap = new ObjectMapper().convertValue(result, Map.class);
	    return resultMap;
	} catch (Exception e) {
	    logger.error("Error in static readEligibilityFromImage: {}", e.getMessage(), e);
	    Map<String, Object> error = new HashMap<>();
	    error.put("status", "error");
	    error.put("error", e.getMessage());
	    return error;
	}
    }

    /**
     * Read eligibility from image (static method with API key parameter)
     * 
     * @param imagePath Path to the eligibility verification screen image
     * @param apiKey    API key for Claude API
     * @return Map containing eligibility data
     */
    public static Map<String, Object> readEligibilityFromImage(String imagePath, String apiKey) {
	try {
	    EligibilityReader reader = new EligibilityReader(apiKey);
	    JsonNode result = reader.readEligibility(imagePath);
	    @SuppressWarnings("unchecked")
	    Map<String, Object> resultMap = new ObjectMapper().convertValue(result, Map.class);
	    return resultMap;
	} catch (Exception e) {
	    logger.error("Error in static readEligibility: {}", e.getMessage(), e);
	    Map<String, Object> error = new HashMap<>();
	    error.put("status", "error");
	    error.put("error", e.getMessage());
	    return error;
	}
    }
}
