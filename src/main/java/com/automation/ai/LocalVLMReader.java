package com.automation.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Local Self-Hosted VLM Text Reader
 * Uses the self-hosted Qwen VL model to extract and read text from images.
 * Calls the self-hosted OpenAI-compatible endpoint the same way
 * SelfHostedAIService.sendImageWithPrompt does.
 */
public class LocalVLMReader {
    private static final Logger logger = LoggerFactory.getLogger(LocalVLMReader.class);
    private final String apiUrl;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String DEFAULT_API_URL = "http://10.1.242.250/v1/chat/completions";
    private static final String DEFAULT_MODEL = "Qwen/Qwen3-VL-30B-A3B-Instruct";
    /** Used when {@code LLM_API_KEY} is unset; override via env in deployment. */
    private static final String DEFAULT_API_KEY = "87aed034064dad7fc743e26a8453c8747de203ccd696122e6d6b51526f8202d8";
    private static final String DEFAULT_EMBEDDING_MODEL = "Qwen/Qwen3-Embedding-0.6B";

    private static final String SYSTEM_MESSAGE = "You are a document extraction assistant. Return ONLY valid JSON.";
    private final OkHttpClient httpClient;

    public LocalVLMReader(String apiUrl) {
        this.apiUrl = (apiUrl != null && !apiUrl.isEmpty()) ? apiUrl : DEFAULT_API_URL;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Get media type from file extension
     */
    private String getMediaType(String imagePath) {
        if (imagePath == null) return "image/png";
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
     * Read image and convert to smart JSON structure
     */
    public JsonNode readImageSmartJson(String imagePath) {
        try {
            logger.info("Reading image: {}", imagePath);

            if (!Files.exists(Paths.get(imagePath))) {
                ObjectNode errorResult = objectMapper.createObjectNode();
                errorResult.put("error", "Image file not found: " + imagePath);
                errorResult.put("content_type", "unknown");
                return errorResult;
            }

            byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mediaType = getMediaType(imagePath);

            String prompt = buildSmartJsonPrompt();
            String responseText = callLocalAPI(prompt, base64Image, mediaType, 8192, 0.1f);

            responseText = extractJsonFromResponse(responseText);

            if (responseText != null && !responseText.isEmpty()) {
                return objectMapper.readTree(responseText);
            }

            return objectMapper.createObjectNode()
                .put("content_type", "unknown")
                .put("error", "Could not parse response");

        } catch (Exception e) {
            logger.error("Error reading image smart JSON: {}", e.getMessage(), e);
            return objectMapper.createObjectNode()
                .put("content_type", "unknown")
                .put("error", e.getMessage());
        }
    }

    /**
     * Read text from image
     */
    public String readTextFromImage(String imagePath, boolean extractStructured,
                                    boolean includeCoordinates) {
        try {
            byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mediaType = getMediaType(imagePath);

            String prompt = extractStructured ? buildStructuredTextPrompt() : buildPlainTextPrompt();
            String responseText = callLocalAPI(prompt, base64Image, mediaType, 4096, 0.1f);

            if (extractStructured) {
                responseText = extractJsonFromResponse(responseText);
            }

            return responseText;
        } catch (Exception e) {
            logger.error("Error reading text from image: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Read text with coordinates and structure
     */
    public List<Map<String, Object>> readTextStructured(String imagePath) {
        String result = readTextFromImage(imagePath, true, true);
        try {
            if (result != null && !result.isEmpty()) {
                JsonNode data = objectMapper.readTree(result);
                List<Map<String, Object>> structured = new ArrayList<>();

                if (data.isArray()) {
                    for (JsonNode item : data) {
                        structured.add(objectMapper.convertValue(item, Map.class));
                    }
                } else {
                    structured.add(objectMapper.convertValue(data, Map.class));
                }
                return structured;
            }
        } catch (Exception e) {
            logger.error("Error parsing structured text: {}", e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * Find specific text in image and return its location
     */
    public List<Map<String, Object>> findTextInImage(String searchText, String imagePath) {
        try {
            byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mediaType = getMediaType(imagePath);

            String prompt = buildFindTextPrompt(searchText);
            String responseText = callLocalAPI(prompt, base64Image, mediaType, 2048, 0.1f);
            responseText = extractJsonFromResponse(responseText);

            if (responseText != null && !responseText.isEmpty()) {
                JsonNode data = objectMapper.readTree(responseText);
                List<Map<String, Object>> results = new ArrayList<>();

                if (data.isArray()) {
                    for (JsonNode item : data) {
                        results.add(objectMapper.convertValue(item, Map.class));
                    }
                } else {
                    results.add(objectMapper.convertValue(data, Map.class));
                }
                return results;
            }
        } catch (Exception e) {
            logger.error("Error finding text in image: {}", e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * Extract table data from image
     */
    public List<Map<String, Object>> extractTableData(String imagePath) {
        try {
            byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mediaType = getMediaType(imagePath);

            String prompt = buildTableExtractionPrompt();
            String responseText = callLocalAPI(prompt, base64Image, mediaType, 4096, 0.1f);
            responseText = extractJsonFromResponse(responseText);

            if (responseText != null && !responseText.isEmpty()) {
                JsonNode data = objectMapper.readTree(responseText);
                JsonNode tables = data.get("tables");
                if (tables != null && tables.isArray()) {
                    List<Map<String, Object>> result = new ArrayList<>();
                    for (JsonNode table : tables) {
                        result.add(objectMapper.convertValue(table, Map.class));
                    }
                    return result;
                }
            }
        } catch (Exception e) {
            logger.error("Error extracting table data: {}", e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * Read image to JSON format with text values only
     */
    public Map<String, Object> readImageToJson(String imagePath) {
        Map<String, Object> result = new HashMap<>();
        result.put("text", "");
        result.put("text_elements", new ArrayList<>());
        result.put("tables", new ArrayList<>());

        if (!Files.exists(Paths.get(imagePath))) {
            result.put("error", "Image file not found: " + imagePath);
            return result;
        }

        try {
            String text = readTextFromImage(imagePath, false, false);
            result.put("text", text);

            List<Map<String, Object>> structured = readTextStructured(imagePath);
            List<String> textElements = new ArrayList<>();
            for (Map<String, Object> elem : structured) {
                String textValue = (String) elem.get("text");
                if (textValue != null && !textValue.trim().isEmpty()) {
                    textElements.add(textValue);
                }
            }
            result.put("text_elements", textElements);

            List<Map<String, Object>> tables = extractTableData(imagePath);
            result.put("tables", tables);

        } catch (Exception e) {
            result.put("error", e.getMessage());
        }

        return result;
    }

    /**
     * Extract claims table data from image
     */
    public Map<String, Object> extractClaimsTable(String imagePath) {
        Map<String, Object> result = new HashMap<>();
        result.put("headers", new ArrayList<>());
        result.put("claims", new ArrayList<>());
        result.put("summary", new HashMap<>());

        if (!Files.exists(Paths.get(imagePath))) {
            result.put("error", "Image file not found: " + imagePath);
            return result;
        }

        try {
            byte[] imageBytes = Files.readAllBytes(Paths.get(imagePath));
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mediaType = getMediaType(imagePath);

            String prompt = buildClaimsTablePrompt();
            String responseText = callLocalAPI(prompt, base64Image, mediaType, 8192, 0.1f);
            responseText = extractJsonFromResponse(responseText);

            if (responseText != null && !responseText.isEmpty()) {
                JsonNode data = objectMapper.readTree(responseText);
                return objectMapper.convertValue(data, Map.class);
            }
        } catch (Exception e) {
            logger.error("Error extracting claims table: {}", e.getMessage());
            result.put("error", e.getMessage());
        }

        return result;
    }

    // Helper methods for building prompts
    private String buildSmartJsonPrompt() {
        return "Analyze this image and extract all content in structured JSON format.\n" +
               "First, identify the content type:\n\n" +
               "1. TABLE - if the image contains a data table with rows and columns\n" +
               "2. FORM - if the image contains form fields, labels, and input areas\n" +
               "3. DOCUMENT - if the image contains structured document with sections\n" +
               "4. TEXT - if the image contains mostly plain text without structure (including notepad, text editor, plain text areas)\n" +
               "5. NOTEPAD - if the image shows a notepad, text editor, or simple text area with editable text content\n\n" +
               "Then, extract the content based on the identified type:\n\n" +
               "FOR NOTEPAD/TEXT EDITOR:\n\n" +
               "CRITICAL: If this image contains a NOTEPAD or TEXT EDITOR window (Windows Notepad, text editor, or any plain text editing area), you MUST:\n" +
               "1. Identify the notepad/text editor area in the image (usually a white text area with a toolbar above it showing File, Edit, View menus)\n" +
               "2. Extract ALL text content from INSIDE the notepad/text editor area ONLY\n" +
               "3. Ignore UI elements outside the notepad (browser tabs, menus, sidebars, etc.)\n" +
               "4. Focus on the actual text content within the editable text area\n\n" +
               "Return JSON:\n\n" +
               "{\n" +
               "    \"content_type\": \"text\",\n" +
               "    \"text\": \"EXACT text content from the notepad/text editor area ONLY. Extract every character, word, and line visible in the notepad text area. Preserve exact spacing, line breaks, and formatting. Include timestamps, author names, and instructions exactly as shown.\",\n" +
               "    \"text_elements\": [\"line1\", \"line2\", \"line3\", ...],\n" +
               "    \"notepad_content\": \"complete text content from notepad area - same as text field\",\n" +
               "    \"billing_notes\": \"if the notepad contains billing notes in format 'Author Date Time > Instructions', extract and format them here\"\n" +
               "}\n\n" +
               "IMPORTANT FOR NOTEPAD/TEXT EXTRACTION:\n" +
               "- PRIORITY: Focus on the NOTEPAD/TEXT EDITOR area in the image - look for a white text editing area with text content\n" +
               "- Extract ONLY the text from inside the notepad/text editor window, NOT from surrounding UI elements\n" +
               "- Extract EVERY character, word, and line visible in the notepad text area\n" +
               "- Preserve EXACT spacing, line breaks, and formatting as shown in the notepad\n" +
               "- For billing notes format like \"Author Date Time > Instructions\", extract the complete text exactly:\n" +
               "  * Example: \"Sharma, Prashant 12/09/2025 09:22:48 AM > add 0358T\" - extract exactly as shown\n" +
               "  * Preserve commas, spaces, dates, times, and the \">\" separator exactly\n" +
               "  * Extract codes and modifiers accurately (e.g., \"0358T\", \"JZ\", \"J7\")\n" +
               "- Include all text even if it appears in a scrollable area within the notepad\n" +
               "- Do not skip any text content from the notepad area\n" +
               "- If the notepad contains multiple lines, extract ALL lines with proper line breaks\n" +
               "- Return the complete text content in the \"text\" field - this is the PRIMARY field for notepad content\n" +
               "- The \"text\" field should contain the EXACT text from the notepad, character-for-character accurate\n" +
               "- Character accuracy is CRITICAL - distinguish between similar characters:\n" +
               "  * Letter 'O' vs number '0' - in codes like \"0358T\", the first character is number 0\n" +
               "  * Letter 'Z' vs number '7' vs number '2' - examine shape carefully\n" +
               "  * Letter 'G' vs number '6' - G has horizontal line at bottom, 6 has open bottom\n" +
               "  * Letter 'I' vs number '1' vs letter 'l'\n" +
               "- When extracting dates and times, preserve the exact format (e.g., \"12/09/2025 09:22:48 AM\")\n" +
               "- When extracting author names, preserve commas and spacing (e.g., \"Sharma, Prashant\")\n" +
               "- When extracting instructions after \">\", extract the complete instruction text\n\n" +
               "FOR TABLES:\n\n" +
               "Return JSON:\n\n" +
               "{\n" +
               "    \"content_type\": \"table\",\n" +
               "    \"headers\": [\"header1\", \"header2\", ...],\n" +
               "    \"rows\": [\n" +
               "        {\"header1\": \"value1\", \"header2\": \"value2\", ...},\n" +
               "        ...\n" +
               "    ],\n" +
               "    \"summary\": {\n" +
               "        \"any_summary_info\": \"value\"\n" +
               "    },\n" +
               "    \"billing_notes\": \"extract any billing notes, notes, or comments section if present\"\n" +
               "}\n\n" +
               "FOR FORMS:\n\n" +
               "Return JSON:\n\n" +
               "{\n" +
               "    \"content_type\": \"form\",\n" +
               "    \"fields\": [\n" +
               "        {\"label\": \"Field Label\", \"value\": \"Field Value\", \"type\": \"text/checkbox/select\"},\n" +
               "        ...\n" +
               "    ],\n" +
               "    \"text\": \"any additional text content\",\n" +
               "    \"billing_notes\": \"extract any billing notes, notes, or comments section if present\"\n" +
               "}\n\n" +
               "IMPORTANT LABEL MAPPING RULES FOR FORMS:\n" +
               "- For insurance company names: Use label \"Insurance\" (not \"Name\" or \"Insurance Name\")\n" +
               "  Examples: If you see \"Name: Aetna Life Insurance Company\" or \"Insurance: Capitol Administrators\", use label \"Insurance\"\n" +
               "- For patient names (claim names): Use label \"Claim\" (not \"Name\" or \"Patient Name\")\n" +
               "  Examples: If you see \"Claim: YATTEAU, Rachel\" or \"Name: YATTEAU, Rachel\" (when it's a patient), use label \"Claim\"\n" +
               "- If a field labeled \"Name\" contains an insurance company (e.g., \"Capitol Administrators\", \"Aetna\", etc.), use label \"Insurance\" instead of \"Name\"\n" +
               "- If a field labeled \"Name\" contains a person's name (patient name), use label \"Claim\" instead of \"Name\"\n" +
               "- For Claim Numbers: Use label \"Claim No\" or \"Claim Number\" - CRITICAL: Extract ALL digits, don't skip any\n" +
               "  * Claim numbers are typically all digits (e.g., \"63589\", \"63576\", \"63415\")\n" +
               "  * Extract EVERY digit - don't skip or omit any digits in the claim number\n" +
               "  * Example: \"63589\" contains all 5 digits - read it as \"63589\" not \"6589\" (missing 3)\n" +
               "  * Example: \"63415\" contains all 5 digits - read it as \"63415\" not \"3415\" (missing 6)\n" +
               "  * Count the digits to ensure you've extracted the complete claim number\n" +
               "  * Preserve the exact numeric sequence as shown in the image - ALL digits must be included\n" +
               "- For Date of Birth (DOB): Use label \"DOB\" or \"Date of Birth\" - extract the date even if it appears in patient demographics like \"Mar 1, 1975 (50 yo F)\" or \"03/01/1975\"\n" +
               "  Examples: Extract \"03/01/1975\" or \"Mar 1, 1975\" or \"02/23/2002\" as DOB value with label \"DOB\"\n" +
               "  IMPORTANT: Look for DOB in patient demographics sections, even if it appears after gender/age information like \"(50 yo F)\"\n" +
               "  IMPORTANT: Extract DOB even if it appears in patient information bars without an explicit \"DOB\" label\n" +
               "  IMPORTANT: If you see a date in mm/dd/yyyy format in patient demographics (not service date or claim date), extract it as DOB\n" +
               "  Extract the actual date value (e.g., \"03/01/1975\", \"Mar 1, 1975\", \"02/23/2002\") as the DOB field value\n" +
               "  DOB dates are typically in the past (before current year) - distinguish from service dates which are current/future dates\n" +
               "- For Subscriber Numbers: Use label \"Subscriber No\" or \"Subscriber Number\" - CRITICAL CHARACTER ACCURACY:\n" +
               "  * Subscriber numbers often contain BOTH letters and numbers (e.g., \"S9G839407396\", \"W231572252\")\n" +
               "  * Carefully distinguish letter 'G' from number '6': G has a horizontal line at bottom, 6 has open bottom\n" +
               "  * Example: \"S9G839407396\" contains letter G (not 6) - read it as \"S9G839407396\" not \"S96839407396\"\n" +
               "  * Examine each character individually - don't assume all characters are numbers\n" +
               "  * Preserve the exact alphanumeric sequence as shown in the image\n\n" +
               "FOR DOCUMENTS:\n\n" +
               "Return JSON with TOP-LEVEL SECTION KEYS - DO NOT use a \"sections\" array. Instead, use section names as direct top-level keys with camelCase naming:\n\n" +
               "{\n" +
               "    \"content_type\": \"document\",\n" +
               "    \"searchCriteria\": {\n" +
               "        \"npi\": \"1144413765\",\n" +
               "        \"subscriber_id\": \"STHB080W1019\",\n" +
               "        \"patient_last_name\": \"Peer\",\n" +
               "        \"patient_first_name\": \"Geoffrey\",\n" +
               "        \"patient_date_of_birth\": \"07/15/1982\",\n" +
               "        \"relationship_to_subscriber\": \"Self\",\n" +
               "        \"eligibility_coverage_type\": \"Medical Care\",\n" +
               "        \"beginning_date_of_service\": \"12/23/2025\",\n" +
               "        \"ending_date_of_service\": \"12/23/2025\"\n" +
               "    },\n" +
               "    \"subscriber\": {\n" +
               "        \"name\": \"PEER, STACEE\",\n" +
               "        \"member_id_number\": \"STHB080W1019\",\n" +
               "        \"case_number\": \"Q6A0\",\n" +
               "        \"relationship\": \"Self\"\n" +
               "    },\n" +
               "    \"dependent\": {\n" +
               "        \"name\": \"PEER, GEOFFREY\",\n" +
               "        \"group_number\": \"GA8039H1BC\",\n" +
               "        \"group_name\": \"ANTHEM HMO PLAN\",\n" +
               "        \"plan_number\": \"101\",\n" +
               "        \"date_of_birth\": \"07/15/1982\",\n" +
               "        \"sex\": \"Male\",\n" +
               "        \"relationship\": \"Spouse\",\n" +
               "        \"plan_date\": \"01/01/2025 - Open-ended\"\n" +
               "    },\n" +
               "    \"activeCoverage\": [\n" +
               "        {\n" +
               "            \"plan_network\": \"In Network\",\n" +
               "            \"coverage_level\": \"Family\",\n" +
               "            \"service_type\": \"Health Benefit Plan Coverage\",\n" +
               "            \"insurance_type\": \"HMO\",\n" +
               "            \"plan_coverage_description\": \"OPEN ACCESS HMO\",\n" +
               "            \"benefit_date\": \"01/01/2025 - 12/31/2025\"\n" +
               "        },\n" +
               "        {\n" +
               "            \"plan_network\": \"In and Out of Network\",\n" +
               "            \"service_type\": \"Medical Care\",\n" +
               "            \"benefit_date\": \"01/01/2025 - 12/31/2025\"\n" +
               "        }\n" +
               "    ],\n" +
               "    \"healthBenefitPlanCoverage\": [\n" +
               "        {\n" +
               "            \"benefit\": \"Deductible\",\n" +
               "            \"plan_network\": \"In Network\",\n" +
               "            \"coverage_level\": \"Individual\",\n" +
               "            \"time_period\": \"Calendar Year\",\n" +
               "            \"amount\": \"$1,300.00\",\n" +
               "            \"plan_date\": \"01/01/2025 - 12/31/2025\"\n" +
               "        }\n" +
               "    ],\n" +
               "    \"text\": \"all document text\",\n" +
               "    \"billing_notes\": \"extract any billing notes, notes, or comments section if present\"\n" +
               "}\n\n" +
               "CRITICAL STRUCTURING RULES FOR DOCUMENTS:\n" +
               "- NEVER use a \"sections\" array or \"content\" field with concatenated text\n" +
               "- ALWAYS use section titles as TOP-LEVEL KEYS in camelCase format:\n" +
               "  * \"SEARCH CRITERIA\" → \"searchCriteria\"\n" +
               "  * \"SUBSCRIBER\" → \"subscriber\"\n" +
               "  * \"DEPENDENT\" → \"dependent\"\n" +
               "  * \"ACTIVE COVERAGE\" → \"activeCoverage\"\n" +
               "  * \"HEALTH BENEFIT PLAN COVERAGE\" → \"healthBenefitPlanCoverage\"\n" +
               "- For sections with key-value pairs (like SEARCH CRITERIA, SUBSCRIBER, DEPENDENT):\n" +
               "  * Extract as direct object: {\"searchCriteria\": {\"npi\": \"...\", \"subscriber_id\": \"...\", ...}}\n" +
               "  * Convert field labels to lowercase snake_case (e.g., \"Subscriber ID\" → \"subscriber_id\")\n" +
               "  * Preserve exact values as shown in the document\n" +
               "- For sections with tabular data (like ACTIVE COVERAGE, HEALTH BENEFIT PLAN COVERAGE):\n" +
               "  * Extract as array of objects: {\"activeCoverage\": [{\"plan_network\": \"...\", ...}, ...]}\n" +
               "  * Each row should be an object with column names as keys\n" +
               "  * Convert column headers to lowercase snake_case (e.g., \"Plan Network\" → \"plan_network\")\n" +
               "- For eligibility documents specifically:\n" +
               "  * \"searchCriteria\" key: Extract all fields (npi, subscriber_id, patient_last_name, patient_first_name, patient_date_of_birth, relationship_to_subscriber, eligibility_coverage_type, beginning_date_of_service, ending_date_of_service)\n" +
               "  * \"subscriber\" key: Extract fields (name, member_id_number, case_number, relationship)\n" +
               "  * \"dependent\" key: Extract fields (name, group_number, group_name, plan_number, date_of_birth, sex, relationship, plan_date)\n" +
               "  * \"activeCoverage\" key: Extract as array of row objects with fields (plan_network, coverage_level, service_type, insurance_type, plan_coverage_description, benefit_date)\n" +
               "  * \"healthBenefitPlanCoverage\" key: Extract as array of row objects with fields (benefit, plan_network, coverage_level, time_period, amount, plan_date)\n" +
               "- For other document types, convert section titles to camelCase and use as top-level keys\n" +
               "- Preserve all data - do not omit any information\n" +
               "- Use appropriate data types: strings for text, numbers for numeric values, objects for nested structures, arrays for lists\n\n" +
               "FOR PLAIN TEXT (including notepad, text editor, simple text areas):\n\n" +
               "Return JSON:\n\n" +
               "{\n" +
               "    \"content_type\": \"text\",\n" +
               "    \"text\": \"ALL extracted text from the image, including every visible character, word, and line. For notepad/text editor content, extract the complete text content.\",\n" +
               "    \"text_elements\": [\"line1\", \"line2\", \"line3\", ...],\n" +
               "    \"notepad_content\": \"if this is a notepad or text editor, include the complete text content here as well\",\n" +
               "    \"billing_notes\": \"extract any billing notes, notes, or comments section if present\"\n" +
               "}\n\n" +
               "CRITICAL FOR TEXT/NOTEPAD EXTRACTION:\n" +
               "- FIRST: Identify if this image contains a NOTEPAD or TEXT EDITOR window\n" +
               "  * Look for: White text editing area, toolbar with File/Edit/View menus, status bar showing line/column info\n" +
               "  * Common indicators: \"Untitled\" title, text editing area, formatting toolbar\n" +
               "- If NOTEPAD/TEXT EDITOR is detected:\n" +
               "  * Extract ONLY the text content from INSIDE the notepad/text editor area\n" +
               "  * Ignore all UI elements outside the notepad (browser, menus, sidebars, etc.)\n" +
               "  * Focus on the actual editable text content within the white text area\n" +
               "  * Extract EVERY character, word, and line visible in the notepad text area\n" +
               "  * Preserve EXACT spacing, line breaks, and formatting as shown\n" +
               "  * For billing notes format \"Author Date Time > Instructions\", extract exactly as shown\n" +
               "  * Character-level accuracy is CRITICAL - examine each character carefully\n" +
               "- Extract EVERY visible text character, word, and line from the notepad area\n" +
               "- Do not skip or omit any text content from the notepad\n" +
               "- Preserve line breaks and spacing exactly as shown\n" +
               "- Include text from scrollable areas if visible within the notepad\n" +
               "- For notepad/text editor windows, extract ALL text content from the text area\n" +
               "- Return complete text in both \"text\" and \"notepad_content\" fields (they should be identical for notepad content)\n" +
               "- The \"text\" field is the PRIMARY field - it must contain the exact notepad text content\n\n" +
               "CHARACTER RECOGNITION ACCURACY:\n" +
               "- Pay careful attention to similar-looking characters:\n" +
               "  * Letter 'Z' vs number '7' (Z has horizontal lines, 7 has diagonal)\n" +
               "  * Letter 'Z' vs number '2' (Z is more angular, 2 is more curved)\n" +
               "  * Letter 'O' vs number '0' (context helps: in codes like 'J2315', numbers are used)\n" +
               "  * Letter 'I' vs number '1' vs letter 'l'\n" +
               "  * Letter 'G' vs number '6' - CRITICAL for Subscriber Numbers:\n" +
               "    - 'G' is a letter with a curved top and horizontal line at bottom (like C with a horizontal line)\n" +
               "    - '6' is a number with a curved top and open bottom (like a backward C)\n" +
               "    - In subscriber numbers like 'S9G839407396', the 'G' must be read as letter G, not number 6\n" +
               "    - Look carefully: G has a horizontal line connecting the curves, 6 does not\n" +
               "- When reading modifier codes (like 'JZ', 'J7', 'J2'), carefully distinguish:\n" +
               "  * 'JZ' = letter J followed by letter Z\n" +
               "  * 'J7' = letter J followed by number 7\n" +
               "  * 'J2' = letter J followed by number 2\n" +
               "- For CLAIM NUMBERS - be EXTREMELY careful:\n" +
               "  * Claim numbers are typically all digits (e.g., '63589', '63576', '63415')\n" +
               "  * Extract ALL digits - don't skip or omit any digits in the claim number\n" +
               "  * Carefully distinguish 6 vs 4: 6 is curved (backward C), 4 is angular/triangular\n" +
               "  * Carefully distinguish 3 from other digits - ensure all digits are captured\n" +
               "  * Example: '63589' contains all 5 digits - read it as '63589' not '6589' (missing 3)\n" +
               "  * Example: '63415' contains all 5 digits - read it as '63415' not '3415' (missing 6)\n" +
               "  * Count the digits to ensure you've extracted the complete claim number\n" +
               "  * Examine each digit individually - don't skip any digits\n" +
               "- For SUBSCRIBER NUMBERS and INSURANCE IDs - be EXTREMELY careful:\n" +
               "  * Subscriber numbers often contain both letters and numbers (e.g., 'S9G839407396', 'W231572252')\n" +
               "  * Examine each character individually - don't assume all are numbers\n" +
               "  * Look for letters like G, O, I, Z mixed with numbers\n" +
               "  * If you see a character that could be G or 6, examine the shape carefully:\n" +
               "    - G has a horizontal line at the bottom connecting the curves\n" +
               "    - 6 has an open bottom, no horizontal connecting line\n" +
               "- Look at the actual character shape in the image, not guess based on context\n" +
               "- If uncertain, examine the character more carefully - look for:\n" +
               "  * Horizontal lines (Z has them, 7 doesn't; G has one at bottom, 6 doesn't)\n" +
               "  * Diagonal lines (7 has diagonal, Z has horizontal)\n" +
               "  * Curved vs angular shapes\n" +
               "  * Open vs closed bottoms (6 is open, G has horizontal line)\n\n" +
               "IMPORTANT - BILLING NOTES EXTRACTION:\n" +
               "- Look for sections labeled \"Billing Notes\", \"Notes\", \"Comments\", \"Billing Instructions\", or similar\n" +
               "- Extract the complete text content from these sections, including:\n" +
               "  * Author/User name (e.g., \"Rawat, Ravi\")\n" +
               "  * Date and time stamps (e.g., \"12/05/2025 04:17:45 AM\")\n" +
               "  * All instructions, changes, and notes text\n" +
               "- If billing notes contain multiple entries, preserve all of them\n" +
               "- Include any formatting, line breaks, or structure present in the notes\n" +
               "- If no billing notes section exists, set \"billing_notes\" to empty string \"\"\n\n" +
               "CHARACTER RECOGNITION EXAMPLES:\n" +
               "- \"Add JZ Mod\" = letter J + letter Z (Z has horizontal top and bottom lines)\n" +
               "- \"Add J7 Mod\" = letter J + number 7 (7 has diagonal line from top-left to bottom-right)\n" +
               "- \"Add J2 Mod\" = letter J + number 2 (2 is curved, not angular like Z)\n" +
               "- When you see \"J\" followed by a character that could be Z/7/2, carefully examine:\n" +
               "  * Does it have horizontal lines? → likely Z\n" +
               "  * Does it have a diagonal line? → likely 7\n" +
               "  * Is it curved? → likely 2\n" +
               "- Read the actual visual shape, not guess based on what seems logical\n\n" +
               "Rules:\n" +
               "- Accurately identify the content type\n" +
               "- Extract ALL visible data\n" +
               "- For FORMS: Extract ALL fields including patient information (name, DOB, phone, account number, claim number, etc.)\n" +
               "- For FORMS: Pay special attention to patient demographics sections - extract DOB even if it appears in formats like \"Mar 1, 1975 (50 yo F)\" or \"03/01/1975\" or \"02/23/2002\"\n" +
               "- For FORMS: Extract DOB with label \"DOB\" or \"Date of Birth\" - look for dates in patient info sections\n" +
               "  * Extract DOB even if it appears in patient information bars (e.g., \"02/23/2002\" in patient info section)\n" +
               "  * Extract DOB even if it appears after age/gender info (e.g., \"Feb 23, 2002 (23 yo M)\" - extract \"02/23/2002\")\n" +
               "  * Look for dates in mm/dd/yyyy format in patient demographics - these are likely DOB if year is in the past\n" +
               "- For FORMS: Extract Claim Numbers with label \"Claim No\" or \"Claim Number\" - CRITICAL: Extract ALL digits, don't skip any\n" +
               "  * Example: If you see \"63589\", extract all 5 digits as \"63589\", not \"6589\" (missing 3)\n" +
               "  * Count digits to ensure completeness - claim numbers typically have 5 digits\n" +
               "  * Don't skip middle digits - examine each digit position carefully\n" +
               "- For TEXT/NOTEPAD content: FIRST identify the notepad/text editor area, then extract ONLY text from that area\n" +
               "- For TEXT/NOTEPAD: Extract EVERY character, word, and line visible in the notepad text area\n" +
               "- For TEXT/NOTEPAD: Do NOT skip any text, even if it appears in a scrollable area within the notepad\n" +
               "- For TEXT/NOTEPAD: Preserve EXACT line breaks, spacing, and formatting as shown in the notepad\n" +
               "- For TEXT/NOTEPAD: Character-level accuracy is CRITICAL - examine each character shape carefully\n" +
               "- For TEXT/NOTEPAD: If billing notes format is present (\"Author Date Time > Instructions\"), extract exactly as shown\n" +
               "- CHARACTER ACCURACY: Carefully distinguish between similar characters:\n" +
               "  * 'Z' (letter) vs '7' (number) - Z has horizontal lines, 7 has diagonal line\n" +
               "  * 'Z' (letter) vs '2' (number) - Z is angular, 2 is curved\n" +
               "  * 'O' (letter) vs '0' (number) - use context clues\n" +
               "  * 'I' (letter) vs '1' (number) vs 'l' (letter)\n" +
               "  * 'G' (letter) vs '6' (number) - CRITICAL for Subscriber Numbers:\n" +
               "    - G has a horizontal line at the bottom connecting the curves\n" +
               "    - 6 has an open bottom, no horizontal connecting line\n" +
               "    - In subscriber numbers, carefully examine each character - don't misread G as 6\n" +
               "  * '6' (number) vs '4' (number) - CRITICAL for Claim Numbers:\n" +
               "    - 6 has a curved top and open bottom (backward C shape)\n" +
               "    - 4 has a triangular/angular shape with vertical line on right\n" +
               "    - In claim numbers, carefully examine each digit - don't misread 6 as 4\n" +
               "    - Example: '63589' starts with 6 (curved), not 4 (angular)\n" +
               "  * For Claim Numbers: Extract ALL digits - don't skip any\n" +
               "    - Count digits to ensure completeness (typically 5 digits)\n" +
               "    - Example: '63589' has 5 digits - extract all 5, not '6589' (missing 3)\n" +
               "- When reading codes like 'JZ', 'J7', 'J2' - examine the actual character shape carefully\n" +
               "- For SUBSCRIBER NUMBERS: Be extremely careful - they often mix letters and numbers\n" +
               "  * Example: 'S9G839407396' contains letter G, not number 6\n" +
               "  * Examine each character individually - look for the horizontal line in G vs open bottom in 6\n" +
               "- Look at the visual characteristics: horizontal lines, diagonal lines, curves, angles, open vs closed shapes\n" +
               "- Preserve structure and relationships\n" +
               "- Include headers, labels, and metadata\n" +
               "- Extract summary information if present (totals, counts, etc.)\n" +
               "- For tables, convert rows to objects with header keys\n" +
               "- For forms, extract label-value pairs\n" +
               "- For documents, preserve section structure\n" +
               "- ALWAYS include billing_notes field in the response, even if empty\n" +
               "- ALWAYS include text field with complete extracted text for text/notepad content\n" +
               "- Return clean, valid JSON only\n\n" +
               "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildPlainTextPrompt() {
        return "Extract all visible text from this image.\n" +
               "Rules:\n" +
               "- Extract ALL text you can see in the image\n" +
               "- Include text from buttons, labels, input fields, tables, menus, etc.\n" +
               "- Preserve the structure and layout as much as possible\n" +
               "- Group related text together\n" +
               "- If text is in a table, maintain the table structure\n" +
               "- If text is in a list, maintain the list structure\n" +
               "- Return the text in a clear, readable format\n" +
               "Return ONLY the extracted text, no explanations, no markdown formatting.";
    }

    private String buildStructuredTextPrompt() {
        return "Extract all visible text from this image and return it as structured JSON.\n" +
               "Return a JSON array where each object represents a text element:\n\n" +
               "[\n" +
               "    {\n" +
               "        \"text\": \"the extracted text\",\n" +
               "        \"x\": <left coordinate>,\n" +
               "        \"y\": <top coordinate>,\n" +
               "        \"width\": <width in pixels>,\n" +
               "        \"height\": <height in pixels>,\n" +
               "        \"confidence\": <0.0 to 1.0>\n" +
               "    }\n" +
               "]\n\n" +
               "Rules:\n" +
               "- Extract ALL visible text from the image\n" +
               "- Include text from buttons, labels, fields, tables, etc.\n" +
               "- Group related text together when appropriate\n" +
               "- Provide accurate coordinates for each text element\n" +
               "- If coordinates cannot be determined, use 0 for x, y, width, height\n" +
               "- Confidence should reflect how clear/readable the text is\n" +
               "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildFindTextPrompt(String searchText) {
        return String.format("Find the text \"%s\" in this image and return its location.\n" +
                            "Return a JSON array with all occurrences:\n\n" +
                            "[\n" +
                            "    {\n" +
                            "        \"text\": \"the found text\",\n" +
                            "        \"x\": <left coordinate>,\n" +
                            "        \"y\": <top coordinate>,\n" +
                            "        \"width\": <width in pixels>,\n" +
                            "        \"height\": <height in pixels>,\n" +
                            "        \"confidence\": <0.0 to 1.0>,\n" +
                            "        \"context\": \"surrounding text or UI element description\"\n" +
                            "    }\n" +
                            "]\n\n" +
                            "Rules:\n" +
                            "- Search for exact or similar text (case-insensitive)\n" +
                            "- Provide accurate coordinates for the text location\n" +
                            "- Include context about what UI element contains this text\n" +
                            "- If text not found, return empty array []\n" +
                            "- If multiple occurrences, return all of them\n" +
                            "Return ONLY valid JSON array, no markdown, no explanations.", searchText);
    }

    private String buildTableExtractionPrompt() {
        return "Extract all data from tables in this image and return as structured JSON.\n" +
               "Return a JSON object:\n\n" +
               "{\n" +
               "    \"tables\": [\n" +
               "        {\n" +
               "            \"headers\": [\"header1\", \"header2\", ...],\n" +
               "            \"rows\": [\n" +
               "                [\"cell1\", \"cell2\", ...],\n" +
               "                [\"cell1\", \"cell2\", ...]\n" +
               "            ]\n" +
               "        }\n" +
               "    ]\n" +
               "}\n\n" +
               "Rules:\n" +
               "- Extract all tables visible in the image\n" +
               "- Preserve column structure\n" +
               "- Include all headers\n" +
               "- Include all data rows\n" +
               "- Maintain data types (numbers, dates, etc.) as strings\n" +
               "- If no tables found, return {\"tables\": []}\n" +
               "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildClaimsTablePrompt() {
        return "Extract all data from this claims table image and return as structured JSON.\n" +
               "The image contains a claims table with the following structure:\n" +
               "- Table headers: CLAIM #, SERVICE DATE, PVDR, PATIENT, PAYER, STATUS\n" +
               "- Multiple rows of claim data\n" +
               "- Summary information at the bottom (claims to submit, charges, balance, pagination)\n\n" +
               "Return a JSON object with this exact structure:\n\n" +
               "{\n" +
               "    \"headers\": [\"CLAIM #\", \"SERVICE DATE\", \"PVDR\", \"PATIENT\", \"PAYER\", \"STATUS\"],\n" +
               "    \"claims\": [\n" +
               "        {\n" +
               "            \"claim_number\": \"58088\",\n" +
               "            \"service_date\": \"12/01/2025\",\n" +
               "            \"provider\": \"NV\",\n" +
               "            \"patient\": \"Stephens, Nikki\",\n" +
               "            \"payer\": \"Blue Cross and Blue Shield of GA\",\n" +
               "            \"status\": \"Coding Audit\"\n" +
               "        }\n" +
               "    ],\n" +
               "    \"summary\": {\n" +
               "        \"claims_to_submit\": \"Electronic = 2\",\n" +
               "        \"total_charges\": \"12,933.72\",\n" +
               "        \"page_charges\": \"4,116.84\",\n" +
               "        \"balance\": \"3,977.84\",\n" +
               "        \"items_per_page\": \"20\"\n" +
               "    }\n" +
               "}\n\n" +
               "Rules:\n" +
               "- Extract ALL visible rows from the table\n" +
               "- Include claim numbers exactly as shown (they may be clickable links, extract the number)\n" +
               "- Extract patient names exactly as shown\n" +
               "- Extract all payer information\n" +
               "- Extract all status information\n" +
               "- Include summary information from the bottom bar\n" +
               "- Preserve dates in their original format\n" +
               "- If a row is highlighted, note it in the data\n" +
               "- Extract pagination information if visible\n" +
               "Return ONLY valid JSON, no markdown formatting, no explanations.";
    }

    private String extractJsonFromResponse(String responseText) {
        if (responseText == null) return "";

        responseText = responseText.trim();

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
     * Call self-hosted local VLM API with prompt and image (defaults to image/png).
     */
    private String callLocalAPI(String prompt, String imgBase64, int maxTokens, float temperature) {
        return callLocalAPI(prompt, imgBase64, "image/png", maxTokens, temperature);
    }

    /**
     * Call self-hosted local VLM API with prompt, image base64, and media type.
     * Uses OpenAI-compatible vision format (data URI + image_url) exactly as
     * SelfHostedAIService.sendImageWithPrompt does.
     */
    private String callLocalAPI(String prompt, String imgBase64, String mediaType, int maxTokens, float temperature) {
        try {
            logger.info("Calling local VLM API (image base64 length: {}, media type: {})",
                    imgBase64.length(), mediaType);

            String dataUri = "data:" + mediaType + ";base64," + imgBase64;

            Map<String, Object> imageUrlPart = Map.of(
                    "type", "image_url",
                    "image_url", Map.of("url", dataUri)
            );
            Map<String, Object> textPart = Map.of(
                    "type", "text",
                    "text", prompt != null ? prompt : ""
            );

            Map<String, Object> sysMsg = Map.of("role", "system", "content", SYSTEM_MESSAGE);
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", new Object[]{ imageUrlPart, textPart });

            Map<String, Object> body = new HashMap<>();
            body.put("model", DEFAULT_MODEL);
            body.put("messages", new Object[]{ sysMsg, userMsg });
            body.put("temperature", temperature);
            body.put("max_tokens", maxTokens);
            body.put("top_p", 0.9);
            body.put("stream", false);

            String requestBodyJson = objectMapper.writeValueAsString(body);
            logger.debug("Request body size: {} bytes", requestBodyJson.length());

            RequestBody rb = RequestBody.create(
                    requestBodyJson,
                    okhttp3.MediaType.parse("application/json; charset=utf-8")
            );
            Request request = new Request.Builder().url(apiUrl).post(rb).build();

            logger.info("Sending request to local VLM API...");
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String err = response.body() != null ? response.body().string() : "";
                    throw new RuntimeException("Local VLM API error: " + response.code() + " " + response.message() + " - " + err);
                }
                String responseBody = response.body() != null ? response.body().string() : "";
                logger.info("Local VLM API response received (length: {} chars)", responseBody.length());

                JsonNode root = objectMapper.readTree(responseBody);
                if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                    JsonNode first = root.get("choices").get(0);
                    if (first.has("message") && first.get("message").has("content")) {
                        String text = first.get("message").get("content").asText();
                        logger.info("Successfully received response from local VLM API (length: {} chars)", text.length());
                        return text;
                    }
                    if (first.has("text")) {
                        return first.get("text").asText();
                    }
                }

                logger.warn("Unexpected response format: {}", responseBody);
                return responseBody;
            }
        } catch (Exception e) {
            logger.error("Error calling local VLM API: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to call local VLM API: " + e.getMessage(), e);
        }
    }

    // Static helper functions — apiUrl is the self-hosted endpoint URL
    public static Map<String, Object> readImageTextJson(String imagePath, String apiUrl) {
        try {
            LocalVLMReader reader = new LocalVLMReader(apiUrl);
            return reader.readImageToJson(imagePath);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            error.put("text", "");
            error.put("structured", new ArrayList<>());
            error.put("tables", new ArrayList<>());
            return error;
        }
    }

    public static Map<String, Object> extractClaimsTableJson(String imagePath, String apiUrl) {
        try {
            LocalVLMReader reader = new LocalVLMReader(apiUrl);
            return reader.extractClaimsTable(imagePath);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            error.put("headers", new ArrayList<>());
            error.put("claims", new ArrayList<>());
            error.put("summary", new HashMap<>());
            return error;
        }
    }

    public static Map<String, Object> readImageSmartJson(String imagePath, String apiUrl) {
        logger.info("reading .....");
        try {
            LocalVLMReader reader = new LocalVLMReader(apiUrl);
            JsonNode result = reader.readImageSmartJson(imagePath);
            return new ObjectMapper().convertValue(result, Map.class);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("content_type", "unknown");
            error.put("error", e.getMessage());
            return error;
        }
    }
}
