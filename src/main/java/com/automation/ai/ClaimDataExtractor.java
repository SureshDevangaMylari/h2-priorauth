package com.automation.ai;

import com.WL.util.JsonFileUtil;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Claim Data Extractor - Extracts medical claim data from images as nested JSON
 * structure. This is an independent class that does not modify existing code.
 */
public class ClaimDataExtractor {
    private static final Logger logger = LoggerFactory.getLogger(ClaimDataExtractor.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-3-5-sonnet-20241022";
    private final String apiKey;

    public ClaimDataExtractor(String apiKey) {
	this.apiKey = apiKey;
    }

    /**
     * Extract claim data from image and return as nested JSON structure with
     * key-value pairs.
     * 
     * @param imagePath Path to the claim image
     * @return Nested JSON structure with all claim data
     */
    public Map<String, Object> extractClaimData(String imagePath) {
	try {
	    logger.info("Extracting claim data from image: {}", imagePath);

	    if (!Files.exists(Paths.get(imagePath))) {
		Map<String, Object> error = new HashMap<>();
		error.put("error", "Image file not found: " + imagePath);
		return error;
	    }

	    // Read image file and convert to base64
	    byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
	    String base64Image = Base64.getEncoder().encodeToString(imageBytes);
	    String mediaType = getMediaType(imagePath);

	    // Call Claude API with claim extraction prompt
	    String prompt = buildClaimExtractionPrompt();
	    String responseText = callClaudeAPI(prompt, base64Image, mediaType, 8192, 0.1f);

	    // Extract JSON from response
	    responseText = extractJsonFromResponse(responseText);

	    if (responseText != null && !responseText.isEmpty()) {
		JsonNode result = objectMapper.readTree(responseText);
		return objectMapper.convertValue(result, Map.class);
	    }

	    Map<String, Object> error = new HashMap<>();
	    error.put("error", "Could not parse response");
	    return error;

	} catch (Exception e) {
	    logger.error("Error extracting claim data: {}", e.getMessage(), e);
	    Map<String, Object> error = new HashMap<>();
	    error.put("error", e.getMessage());
	    return error;
	}
    }

    /**
     * Build prompt for extracting claim data as nested JSON structure.
     */
    private String buildClaimExtractionPrompt() {
	return "Analyze this medical claim image and extract ALL data as a NESTED JSON structure with KEY-VALUE PAIRS.\n\n"
		+ "Extract the following sections and structure them hierarchically:\n\n"
		+ "Return JSON with this EXACT structure:\n\n" + "{\n" + "    \"patient_info\": {\n"
		+ "        \"patient_name\": \"Full Name\",\n" + "        \"date_of_birth\": \"MM/dd/yyyy\",\n"
		+ "        \"age\": \"XX yo\",\n" + "        \"gender\": \"M/F\",\n"
		+ "        \"phone\": \"phone number\",\n" + "        \"account_number\": \"account number\"\n"
		+ "    },\n" + "    \"claim_details\": {\n" + "        \"claim_number\": \"claim number\",\n"
		+ "        \"service_date\": \"MM/dd/yyyy\",\n" + "        \"claim_date\": \"MM/dd/yyyy\",\n"
		+ "        \"appt_facility\": \"facility name\",\n" + "        \"pos\": \"POS code\",\n"
		+ "        \"servicing_provider\": \"provider name\",\n" + "        \"resource\": \"resource name\",\n"
		+ "        \"copay\": \"amount\",\n" + "        \"patient_uncovered_amt\": \"amount\",\n"
		+ "        \"billing\": \"billing provider\",\n" + "        \"rendering\": \"rendering provider\",\n"
		+ "        \"supervisor\": \"supervisor name\",\n" + "        \"claim_status\": \"status\"\n"
		+ "    },\n" + "    \"insurance\": {\n" + "        \"bill_to_patient\": true/false,\n"
		+ "        \"insurance_list\": [\n" + "            {\n" + "                \"primary\": true/false,\n"
		+ "                \"bill_to\": true/false,\n" + "                \"ins_id\": \"insurance ID\",\n"
		+ "                \"name\": \"insurance company name\",\n"
		+ "                \"state\": \"state code\",\n"
		+ "                \"subscriber_no\": \"subscriber number\",\n"
		+ "                \"relationship\": \"relationship code\",\n"
		+ "                \"insured_name\": \"insured person name\",\n"
		+ "                \"group_no\": \"group number\"\n" + "            }\n" + "        ]\n" + "    },\n"
		+ "    \"payments\": {\n" + "        \"payments_list\": [\n" + "            {\n"
		+ "                \"id\": \"payment ID\",\n" + "                \"date\": \"MM/dd/yyyy\",\n"
		+ "                \"from\": \"from source\",\n" + "                \"allowed\": \"amount\",\n"
		+ "                \"deduct\": \"amount\",\n" + "                \"coins\": \"amount\",\n"
		+ "                \"copay\": \"amount\",\n" + "                \"paid\": \"amount\",\n"
		+ "                \"adjust\": \"amount\",\n" + "                \"withheld\": \"amount\",\n"
		+ "                \"code\": \"code\"\n" + "            }\n" + "        ]\n" + "    },\n"
		+ "    \"billing_notes\": {\n" + "        \"notes\": [\n" + "            {\n"
		+ "                \"author\": \"author name\",\n" + "                \"date\": \"MM/dd/yyyy\",\n"
		+ "                \"time\": \"HH:mm:ss AM/PM\",\n"
		+ "                \"instructions\": \"note text\"\n" + "            }\n" + "        ]\n" + "    },\n"
		+ "    \"patient_portion\": {\n" + "        \"patient_responsibility\": \"amount\",\n"
		+ "        \"payments\": \"amount\",\n" + "        \"balance\": \"amount\"\n" + "    },\n"
		+ "    \"totals\": {\n" + "        \"charges\": \"amount\",\n"
		+ "        \"payments_adj\": \"amount\",\n" + "        \"balance\": \"amount\"\n" + "    },\n"
		+ "    \"raw_text\": \"complete extracted text for reference\"\n" + "}\n\n" + "EXTRACTION RULES:\n"
		+ "1. Extract ALL visible data from the claim interface\n"
		+ "2. Normalize keys: lowercase, replace spaces with underscores\n"
		+ "3. For insurance table: Extract each row as an object in the insurance_list array\n"
		+ "4. For payments table: Extract each row as an object in the payments_list array\n"
		+ "5. For billing notes: Parse format \"Author Date Time > Instructions\" into structured objects\n"
		+ "6. Extract all amounts as strings (preserve decimal format)\n"
		+ "7. Extract dates in MM/dd/yyyy format\n" + "8. Extract times in HH:mm:ss AM/PM format\n"
		+ "9. For checkboxes: Extract as true/false boolean values\n"
		+ "10. If a field is empty or not visible, use empty string \"\" or null\n"
		+ "11. Always include \"raw_text\" field with complete extracted text\n\n" + "EXAMPLES:\n\n"
		+ "Example - Billing Notes:\n" + "Input: \"Sharma,Prashant 12/09/2025 08:39:05 AM > delete N95.9\"\n"
		+ "Output:\n" + "{\n" + "    \"billing_notes\": {\n" + "        \"notes\": [\n" + "            {\n"
		+ "                \"author\": \"Sharma,Prashant\",\n" + "                \"date\": \"12/09/2025\",\n"
		+ "                \"time\": \"08:39:05 AM\",\n"
		+ "                \"instructions\": \"delete N95.9\"\n" + "            }\n" + "        ]\n" + "    }\n"
		+ "}\n\n" + "Example - Insurance:\n"
		+ "Input: Table row with checked Primary, checked Bill To, Ins Id: 57, Name: Aetna Life Insurance Company, State: tx, Subscriber No: W231572252, Rel: 2, Insured: YATTEAU, ERIC, Group No: 03086170150\n"
		+ "Output:\n" + "{\n" + "    \"insurance\": {\n" + "        \"insurance_list\": [\n" + "            {\n"
		+ "                \"primary\": true,\n" + "                \"bill_to\": true,\n"
		+ "                \"ins_id\": \"57\",\n"
		+ "                \"name\": \"Aetna Life Insurance Company\",\n"
		+ "                \"state\": \"tx\",\n" + "                \"subscriber_no\": \"W231572252\",\n"
		+ "                \"relationship\": \"2\",\n"
		+ "                \"insured_name\": \"YATTEAU, ERIC\",\n"
		+ "                \"group_no\": \"03086170150\"\n" + "            }\n" + "        ]\n" + "    }\n"
		+ "}\n\n" + "Return ONLY valid JSON, no markdown, no explanations. Start with { and end with }.";
    }

    /**
     * Call Claude API with the given prompt and image.
     */
    private String callClaudeAPI(String prompt, String base64Image, String mediaType, int maxTokens,
	    float temperature) {
	try {
	    logger.info("Calling Claude API (image base64 length: {}, media type: {})", base64Image.length(),
		    mediaType);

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
	    logger.debug("Request body size: {} bytes", requestBodyJson.length());

	    // Create HTTP request
	    HttpRequest request = HttpRequest.newBuilder().uri(URI.create(API_URL))
		    .header("Content-Type", "application/json").header("x-api-key", apiKey)
		    .header("anthropic-version", "2023-06-01")
		    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson)).timeout(Duration.ofSeconds(120))
		    .build();

	    // Send request
	    HttpClient client = HttpClient.newHttpClient();
	    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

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
     * Get media type from file extension.
     */
    private String getMediaType(String imagePath) {
	String lowerPath = imagePath.toLowerCase();
	if (lowerPath.endsWith(".png")) {
	    return "image/png";
	} else if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg")) {
	    return "image/jpeg";
	} else if (lowerPath.endsWith(".gif")) {
	    return "image/gif";
	} else if (lowerPath.endsWith(".webp")) {
	    return "image/webp";
	}
	return "image/png"; // default
    }

    /**
     * Extract JSON from Claude's response text.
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
     * Normalize date format to mm/dd/yyyy.
     * If date is already in mm/dd/yyyy format, return as is (normalized with leading zeros).
     * If date is in "Jul 26, 1979" or similar month name format, convert to mm/dd/yyyy.
     * 
     * @param dateStr The date string in various formats
     * @return Date string in mm/dd/yyyy format, or original string if conversion fails
     */
    private static String normalizeDateToMMDDYYYY(String dateStr) {
	if (dateStr == null || dateStr.trim().isEmpty()) {
	    return dateStr;
	}

	String trimmed = dateStr.trim();

	// Check if already in mm/dd/yyyy format (e.g., "03/01/1975", "12/05/2025")
	if (trimmed.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
	    // Validate and normalize to ensure two-digit month and day
	    try {
		String[] parts = trimmed.split("/");
		if (parts.length == 3) {
		    int month = Integer.parseInt(parts[0]);
		    int day = Integer.parseInt(parts[1]);
		    int year = Integer.parseInt(parts[2]);

		    // Validate month and day ranges
		    if (month >= 1 && month <= 12 && day >= 1 && day <= 31) {
			// Format with leading zeros
			return String.format("%02d/%02d/%04d", month, day, year);
		    }
		}
	    } catch (NumberFormatException e) {
		// If parsing fails, try other formats
		logger.debug("Could not parse mm/dd/yyyy format: {}", trimmed);
	    }
	}

	// Try to parse month name format (e.g., "Jul 26, 1979", "Mar 1, 1975", "July 26, 1979")
	try {
	    // Try various month name formats
	    DateTimeFormatter[] formatters = {
		    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH), // "Jul 26, 1979"
		    DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH), // "July 26, 1979"
		    DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH), // "Jul 26, 1979" (with leading zero)
		    DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH), // "July 26, 1979" (with leading zero)
		    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH), // "26 Jul 1979"
		    DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH), // "26 Jul 1979"
		    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH), // "26 July 1979"
		    DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH) // "26 July 1979"
	    };

	    for (DateTimeFormatter formatter : formatters) {
		try {
		    LocalDate date = LocalDate.parse(trimmed, formatter);
		    // Convert to mm/dd/yyyy format
		    return String.format("%02d/%02d/%04d", date.getMonthValue(), date.getDayOfMonth(),
			    date.getYear());
		} catch (DateTimeParseException e) {
		    // Try next formatter
		    continue;
		}
	    }
	} catch (Exception e) {
	    logger.debug("Could not parse date format: {}", trimmed);
	}

	// If all parsing fails, return original string
	logger.warn("Could not normalize date format, returning original: {}", trimmed);
	return trimmed;
    }

    /**
     * Clean patient name by removing age, gender, and other demographic information.
     * Examples:
     * - "Hunt, Douglas 23Y 9M, Male" -> "Hunt, Douglas"
     * - "KIRBY, FAYE G" -> "KIRBY, FAYE G"
     * - "Lyall, Kathryn 43Y 1M, Female" -> "Lyall, Kathryn"
     * 
     * @param nameStr The name string that may contain age/gender info
     * @return Cleaned name with only the patient name
     */
    private static String cleanPatientName(String nameStr) {
	if (nameStr == null || nameStr.trim().isEmpty()) {
	    return nameStr;
	}

	String trimmed = nameStr.trim();

	// Remove patterns like "23Y 9M, Male" or "43Y 1M, Female" or "50Y 9M, Female"
	// Pattern: digits followed by Y, optional digits M, comma, and gender
	trimmed = trimmed.replaceAll("\\s+\\d+Y\\s+\\d+M\\s*,\\s*(Male|Female|M|F)\\s*$", "");
	trimmed = trimmed.replaceAll("\\s+\\d+Y\\s*,\\s*(Male|Female|M|F)\\s*$", "");
	trimmed = trimmed.replaceAll("\\s*,\\s*(Male|Female|M|F)\\s*$", "");

	// Remove any trailing age patterns like "23Y 9M" or "43Y 1M"
	trimmed = trimmed.replaceAll("\\s+\\d+Y\\s+\\d+M\\s*$", "");
	trimmed = trimmed.replaceAll("\\s+\\d+Y\\s*$", "");

	// Clean up any extra whitespace
	trimmed = trimmed.trim();

	return trimmed;
    }

    /**
     * Extract Claim No, DOB, Subscriber No, and Name from the JSON result. Searches
     * through the fields array to find matching labels.
     * 
     * @param result The JSON result from extractClaimData or readImageToJson
     * @return Map containing "claimNo", "dob", "subscriberNo", and "name" (values
     *         may be null if not found)
     */
    public static HashMap<String, String> extractClaimDOBAndSubscriberNo(Map<String, Object> result) {
	HashMap<String, String> extracted = new HashMap<>();
	extracted.put("claimNo", null);
	extracted.put("dob", null);
	extracted.put("subscriberNo", null);
	 
	extracted.put("insuranceName", null);
	try {
	    // Check if result has table format with rows (from SmartImageReader table format)
	    if (result.containsKey("content_type") && "table".equals(result.get("content_type")) 
		    && result.containsKey("rows")) {
		@SuppressWarnings("unchecked")
		java.util.List<Map<String, Object>> rows = (java.util.List<Map<String, Object>>) result.get("rows");
		
		if (rows != null) {
		    // Find the row with checked=true
		    Map<String, Object> checkedRow = null;
		    for (Map<String, Object> row : rows) {
			Object checkedObj = row.get("checked");
			if (checkedObj instanceof Boolean && (Boolean) checkedObj) {
			    checkedRow = row;
			    break;
			} else if (checkedObj instanceof String && "true".equalsIgnoreCase((String) checkedObj)) {
			    checkedRow = row;
			    break;
			}
		    }
		    
		    // Extract data from the checked row
		    if (checkedRow != null) {
			// Extract Subscriber No
			if (checkedRow.containsKey("Subscriber No")) {
			    Object subNoObj = checkedRow.get("Subscriber No");
			    if (subNoObj != null) {
				String subNo = String.valueOf(subNoObj).trim();
				if (!subNo.isEmpty() && !subNo.equals("null")) {
				    extracted.put("subscriberNo", subNo);
				    logger.debug("Found Subscriber No from checked table row: {}", subNo);
				}
			    }
			}
			
			// Extract Name (from "Insured" column - this is the patient name)
			if (checkedRow.containsKey("Insured")) {
			    Object insuredObj = checkedRow.get("Insured");
			    if (insuredObj != null) {
				String insured = String.valueOf(insuredObj).trim();
				if (!insured.isEmpty() && !insured.equals("null")) {
				    String cleanedName = cleanPatientName(insured);
				    extracted.put("name", cleanedName);
				    logger.debug("Found Name (Insured) from checked table row: {} (cleaned to: {})", 
					    insured, cleanedName);
				}
			    }
			}
			
			// Extract Insurance Name (from "Name" column - this is the insurance company name)
			if (checkedRow.containsKey("Name")) {
			    Object nameObj = checkedRow.get("Name");
			    if (nameObj != null) {
				String insuranceName = String.valueOf(nameObj).trim();
				if (!insuranceName.isEmpty() && !insuranceName.equals("null")) {
				    extracted.put("insuranceName", insuranceName);
				    logger.debug("Found Insurance Name from checked table row: {}", insuranceName);
				}
			    }
			}
			
			// Extract DOB if present in the row
			if (checkedRow.containsKey("DOB") || checkedRow.containsKey("Date of Birth")) {
			    Object dobObj = checkedRow.get("DOB");
			    if (dobObj == null) {
				dobObj = checkedRow.get("Date of Birth");
			    }
			    if (dobObj != null) {
				String dobValue = normalizeDateToMMDDYYYY(String.valueOf(dobObj).trim());
				if (!dobValue.isEmpty() && !dobValue.equals("null")) {
				    extracted.put("dob", dobValue);
				    logger.debug("Found DOB from checked table row: {} (normalized to: {})", 
					    dobObj, dobValue);
				}
			    }
			}
			
			// Extract Claim No if present in the row
			if (checkedRow.containsKey("Claim No") || checkedRow.containsKey("Claim Number") 
				|| checkedRow.containsKey("Claim#")) {
			    Object claimNoObj = checkedRow.get("Claim No");
			    if (claimNoObj == null) {
				claimNoObj = checkedRow.get("Claim Number");
			    }
			    if (claimNoObj == null) {
				claimNoObj = checkedRow.get("Claim#");
			    }
			    if (claimNoObj != null) {
				String claimNo = String.valueOf(claimNoObj).trim();
				if (!claimNo.isEmpty() && !claimNo.equals("null")) {
				    extracted.put("claimNo", claimNo);
				    logger.debug("Found Claim No from checked table row: {}", claimNo);
				}
			    }
			}
		    }
		}
	    }
	    
	    // Check if result has "fields" array (from SmartImageReader format)
	    if (result.containsKey("fields")) {
		@SuppressWarnings("unchecked")
		java.util.List<Map<String, Object>> fields = (java.util.List<Map<String, Object>>) result.get("fields");

		if (fields != null) {
		    for (Map<String, Object> field : fields) {
			Object labelObj = field.get("label");
			Object valueObj = field.get("value");

			// Safely convert label to String
			String label = null;
			if (labelObj != null) {
			    label = String.valueOf(labelObj);
			}

			// Safely convert value to String (handle Boolean, Integer, etc.)
			String value = null;
			if (valueObj != null) {
			    if (valueObj instanceof Boolean) {
				// Skip boolean values (checkboxes) - we only want text values
				continue;
			    }
			    value = String.valueOf(valueObj);
			}

			if (label != null && value != null && !value.trim().isEmpty() && !value.equals("null")) {
			    String labelLower = label.toLowerCase().trim();
			    String labelKey=label.trim();
			    // Match Claim No - be specific to avoid matching other "Claim" fields
			    if (extracted.get("claimNo") == null) {
				if (labelLower.equals("claim no") || labelLower.equals("claim number")
					|| labelLower.equals("claimno") || labelLower.equals("claimnumber")
					|| labelLower.equals("claim #") || labelLower.equals("claim#")
					|| labelLower.equals("claim num") || labelLower.equals("claimnum")
					|| (labelLower.startsWith("claim no")
						|| labelLower.startsWith("claim number"))) {
				    extracted.put("claimNo", value.trim());
				    logger.debug("Found Claim No from label '{}': {}", label, value.trim());
				}
			    }

			    // Match DOB
			    if (extracted.get("dob") == null) {
				if (labelLower.equals("dob") || labelLower.equals("date of birth")
					|| labelLower.equals("birth date") || labelLower.equals("dateofbirth")
					|| labelLower.equals("d.o.b") || labelLower.equals("d.o.b.")) {
				    String dobValue = normalizeDateToMMDDYYYY(value.trim());
				    extracted.put("dob", dobValue);
				    logger.debug("Found DOB from label '{}': {} (normalized to: {})", label, value.trim(), dobValue);
				}
			    }
			    // Match Claim field as name (patient name)
			    if (extracted.get("name") == null) {
				if (labelLower.equals("claim")) {
				    String cleanedName = cleanPatientName(value.trim());
				    extracted.put("name", cleanedName);
				    logger.debug("Found Name from label '{}': {} (cleaned to: {})", label, value.trim(), cleanedName);
				}
			    }

			    // Match Insurance label as insuranceName
			    if (extracted.get("insuranceName") == null) {
				if (labelLower.equals("insurance") || labelLower.equals("insurance company")
					|| labelLower.equals("insurance")||labelKey.equals("Insurance Name")) {
				    extracted.put("insuranceName", value.trim());
				    logger.debug("Found Insurance Name from label '{}': {}", label, value.trim());
				}
			    }

			    // Match Subscriber No - with more variations
			    if (extracted.get("subscriberNo") == null) {
				if (labelLower.equals("subscriber no") || labelLower.equals("subscriber number")
					|| labelLower.equals("subscriberno") || labelLower.equals("subscribernumber")
					|| labelLower.equals("subscriber id") || labelLower.equals("subscriberid")
					|| labelLower.equals("subscriber") || labelLower.equals("sub no")
					|| labelLower.equals("sub number") || labelLower.equals("sub#")
					|| labelLower.equals("subscriber #") || labelLower.equals("subscriber#")
					|| labelLower.startsWith("subscriber") || labelLower.contains("subscriber")) {
				    extracted.put("subscriberNo", value.trim());
				    logger.debug("Found Subscriber No from label '{}': {}", label, value.trim());
				}
			    }
			}
		    }
		}

		// Fallback: Look for DOB in date patterns within patient-related fields
		if (extracted.get("dob") == null) {
		    @SuppressWarnings("unchecked")
		    java.util.List<Map<String, Object>> dobFields = (java.util.List<Map<String, Object>>) result.get("fields");
		    if (dobFields != null) {
			for (Map<String, Object> dobField : dobFields) {
			    Object valueObj = dobField.get("value");
			    Object labelObj = dobField.get("label");
			    if (valueObj != null && labelObj != null) {
				String value = String.valueOf(valueObj).trim();
				String label = String.valueOf(labelObj).toLowerCase().trim();
				
				// Look for mm/dd/yyyy date pattern in patient-related fields
				if (value.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
				    // Check if it's a reasonable DOB year (1900-2100)
				    String[] parts = value.split("/");
				    if (parts.length == 3) {
					try {
					    int year = Integer.parseInt(parts[2]);
					    int month = Integer.parseInt(parts[0]);
					    int day = Integer.parseInt(parts[1]);
					    
					    // Check if it's a reasonable DOB (not a service date or claim date)
					    if (year >= 1900 && year <= 2100 && month >= 1 && month <= 12 && day >= 1 && day <= 31) {
						// If label is patient-related and not a service/claim date, it's likely DOB
						if (label.contains("patient") || label.contains("demographic") || 
						    label.contains("birth") || label.contains("dob") ||
						    (!label.contains("service") && !label.contains("claim") && 
						     !label.contains("date") && year < 2020)) {
						    String dobValue = normalizeDateToMMDDYYYY(value);
						    extracted.put("dob", dobValue);
						    logger.debug("Found DOB from date pattern in field '{}': {} (normalized to: {})", 
							    labelObj, value, dobValue);
						    break;
						}
					    }
					} catch (NumberFormatException e) {
					    // Skip invalid dates
					}
				    }
				}
			    }
			}
		    }
		}
	    }

	    // Also check nested structure (from ClaimDataExtractor format)
	    if (extracted.get("claimNo") == null && result.containsKey("claim_details")) {
		@SuppressWarnings("unchecked")
		Map<String, Object> claimDetails = (Map<String, Object>) result.get("claim_details");
		if (claimDetails != null && claimDetails.containsKey("claim_number")) {
		    extracted.put("claimNo", String.valueOf(claimDetails.get("claim_number")));
		}
	    }

	    if (extracted.get("dob") == null && result.containsKey("patient_info")) {
		@SuppressWarnings("unchecked")
		Map<String, Object> patientInfo = (Map<String, Object>) result.get("patient_info");
		if (patientInfo != null && patientInfo.containsKey("date_of_birth")) {
		    String dobValue = normalizeDateToMMDDYYYY(String.valueOf(patientInfo.get("date_of_birth")));
		    extracted.put("dob", dobValue);
		    logger.debug("Found DOB from patient_info: {} (normalized to: {})", patientInfo.get("date_of_birth"), dobValue);
		}
	    }

	    // Fallback: Extract name from patient_info if not found in fields
	    if (extracted.get("name") == null && result.containsKey("patient_info")) {
		@SuppressWarnings("unchecked")
		Map<String, Object> patientInfo = (Map<String, Object>) result.get("patient_info");
		if (patientInfo != null && patientInfo.containsKey("patient_name")) {
		    String nameValue = String.valueOf(patientInfo.get("patient_name"));
		    String cleanedName = cleanPatientName(nameValue);
		    extracted.put("name", cleanedName);
		    logger.debug("Found Name from patient_info: {} (cleaned to: {})", nameValue, cleanedName);
		}
	    }

	    if (extracted.get("subscriberNo") == null && result.containsKey("insurance")) {
		@SuppressWarnings("unchecked")
		Map<String, Object> insurance = (Map<String, Object>) result.get("insurance");
		if (insurance != null && insurance.containsKey("insurance_list")) {
		    @SuppressWarnings("unchecked")
		    java.util.List<Map<String, Object>> insuranceList = (java.util.List<Map<String, Object>>) insurance
			    .get("insurance_list");
		    if (insuranceList != null && !insuranceList.isEmpty()) {
			// Check all insurance entries, not just the first one
			for (Map<String, Object> insuranceEntry : insuranceList) {
			    if (insuranceEntry.containsKey("subscriber_no")) {
				String subNo = String.valueOf(insuranceEntry.get("subscriber_no"));
				if (subNo != null && !subNo.trim().isEmpty() && !subNo.equals("null")) {
				    extracted.put("subscriberNo", subNo.trim());
				    logger.debug("Found Subscriber No from insurance_list: {}", subNo.trim());
				    break;
				}
			    }
			}
		    }
		}
	    }

	    // Fallback: Try to extract from raw text field using regex patterns
	    if (extracted.get("claimNo") == null && result.containsKey("text")) {
		String text = String.valueOf(result.get("text"));
		if (text != null && !text.isEmpty()) {
		    // Pattern: "Claim No 63571" or "Claim Number: 63571" or "Claim# 63571"
		    java.util.regex.Pattern claimPattern = java.util.regex.Pattern.compile(
			    "(?i)(?:claim\\s*(?:no|number|#)?\\s*:?\\s*)(\\d+)",
			    java.util.regex.Pattern.CASE_INSENSITIVE);
		    java.util.regex.Matcher claimMatcher = claimPattern.matcher(text);
		    if (claimMatcher.find()) {
			extracted.put("claimNo", claimMatcher.group(1).trim());
			logger.debug("Found Claim No from text field: {}", claimMatcher.group(1).trim());
		    }
		}
	    }

	    if (extracted.get("subscriberNo") == null && result.containsKey("text")) {
		String text = String.valueOf(result.get("text"));
		if (text != null && !text.isEmpty()) {
		    // Pattern: "Subscriber No W231572252" or "Subscriber ID: W231572252" or "Sub#
		    // W231572252"
		    // Also match alphanumeric subscriber numbers
		    java.util.regex.Pattern subPattern = java.util.regex.Pattern.compile(
			    "(?i)(?:subscriber\\s*(?:no|number|id|#)?\\s*:?\\s*)([A-Z0-9]+)",
			    java.util.regex.Pattern.CASE_INSENSITIVE);
		    java.util.regex.Matcher subMatcher = subPattern.matcher(text);
		    if (subMatcher.find()) {
			extracted.put("subscriberNo", subMatcher.group(1).trim());
			logger.debug("Found Subscriber No from text field: {}", subMatcher.group(1).trim());
		    }
		}
	    }

	    logger.info("Extracted - Claim No: {}, DOB: {}, Subscriber No: {}, Name: {}, Insurance Name: {}",
		    extracted.get("claimNo"), extracted.get("dob"), extracted.get("subscriberNo"),
		    extracted.get("name"), extracted.get("insuranceName"));

	} catch (Exception e) {
	    logger.error("Error extracting Claim No, DOB, and Subscriber No: {}", e.getMessage(), e);
	}

	return extracted;
    }

    /**
     * Extract Claim No, DOB, Subscriber No, and Name from the JSON result
     * (convenience method). Returns a simple array: [claimNo, dob, subscriberNo,
     * name]
     * 
     * @param result The JSON result from extractClaimData or readImageToJson
     * @return String array with [claimNo, dob, subscriberNo, name] (values may be
     *         null if not found)
     */
    public static String[] extractClaimDOBAndSubscriberNoArray(Map<String, Object> result) {
	Map<String, String> extracted = extractClaimDOBAndSubscriberNo(result);
	return new String[] { extracted.get("claimNo"), extracted.get("dob"), extracted.get("subscriberNo"),
		extracted.get("name") };
    }

    /**
     * Extract claim data from image (static convenience method). Automatically
     * loads API key from environment and saves result to JSON file.
     * 
     * @param imagePath Path to the claim image
     * @return Nested JSON structure with all claim data
     */
    public static Map<String, Object> extractClaimDataFromImage(String imagePath) {
	try {
	    Dotenv dotenv = Dotenv.load();
	    String apiKey = dotenv.get("ANTHROPIC_API_KEY");
	    System.out.println(apiKey);
	    ClaimDataExtractor extractor = new ClaimDataExtractor(apiKey);
	    Map<String, Object> result = extractor.extractClaimData(imagePath);

	    // Save to JSON file
	    try {
		JsonFileUtil.saveToJsonFileAtPath(result, "resources/jsonfolder/claim_data.json", true);
	    } catch (Exception e) {
		logger.warn("Could not save to JSON file: {}", e.getMessage());
	    }

	    return result;
	} catch (Exception e) {
	    logger.error("Error in static extractClaimDataFromImage: {}", e.getMessage(), e);
	    Map<String, Object> error = new HashMap<>();
	    error.put("error", e.getMessage());
	    return error;
	}
    }
}
