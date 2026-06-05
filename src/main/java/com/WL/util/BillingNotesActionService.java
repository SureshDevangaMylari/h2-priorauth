package com.WL.util;

import com.WL.core.SikuliService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.sikuli.script.Location;
import org.sikuli.script.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.AWTException;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.*;

/**
 * Service for parsing billing notes and extracting structured actions using
 * Claude AI. Supports actions: ADD, DELETE, REMOVE, CHANGE/PUT
 */
public class BillingNotesActionService {

    private static final Logger logger = LoggerFactory.getLogger(BillingNotesActionService.class);
    private final ClaudeAIService claudeAIService;
    private final ObjectMapper objectMapper;

    public BillingNotesActionService() {
	this.claudeAIService = new ClaudeAIService();
	this.objectMapper = new ObjectMapper();
    }

    public BillingNotesActionService(ClaudeAIService claudeAIService) {
	this.claudeAIService = claudeAIService;
	this.objectMapper = new ObjectMapper();
    }

    /**
     * Parse billing notes and extract structured actions using Claude AI.
     * 
     * @param billingNotes The billing notes text to parse
     * @return List of parsed actions
     * @throws IOException If there's an error calling Claude API
     */
    public List<BillingAction> parseBillingNotes(String billingNotes) throws IOException {
	if (billingNotes == null || billingNotes.trim().isEmpty()) {
	    logger.warn("Billing notes is empty");
	    return new ArrayList<>();
	}

	logger.info("Parsing billing notes using Claude AI...");
	logger.debug("Billing notes input: {}", billingNotes);

	// Preprocess billing notes: split by semicolons and clean up
	String preprocessedNotes = preprocessBillingNotes(billingNotes);
	logger.debug("Preprocessed billing notes: {}", preprocessedNotes);

	// Build prompt for Claude to parse billing notes
	String prompt = buildBillingNotesParsePrompt(preprocessedNotes);

	logger.debug("Generated prompt length: {} characters", prompt.length());
	logger.debug("Prompt preview (first 500 chars): {}",
		prompt.length() > 500 ? prompt.substring(0, 500) + "..." : prompt);

	// Call Claude API (text-only, no image)
	String response = claudeAIService.readText(prompt);

	logger.debug("Claude response length: {} characters", response.length());
	logger.debug("Claude response preview: {}",
		response.length() > 500 ? response.substring(0, 500) + "..." : response);

	// Extract JSON from response
	String jsonResponse = extractJsonFromResponse(response);

	logger.debug("Extracted JSON length: {} characters", jsonResponse.length());
	logger.debug("Extracted JSON: {}", jsonResponse);

	// Parse JSON to actions
	List<BillingAction> actions = parseActionsFromJson(jsonResponse);
	Map<String, Object> data = new HashMap<String, Object>();
	logger.info("Parsed {} actions from billing notes", actions.size());
	try {
	    JsonFileUtil.saveToJsonFile(data, "/resources/jsonfolder/actions.json");
	} catch (Exception e) {
	    // TODO: handle exception
	}

	return actions;
    }

    /**
     * Preprocess billing notes by splitting on semicolons and formatting. This
     * helps ensure each action is properly separated.
     * 
     * @param billingNotes Original billing notes
     * @return Preprocessed billing notes with actions separated
     */
    private String preprocessBillingNotes(String billingNotes) {
	if (billingNotes == null || billingNotes.trim().isEmpty()) {
	    return billingNotes;
	}

	// Split by semicolons
	String[] parts = billingNotes.split(";");
	StringBuilder preprocessed = new StringBuilder();

	for (int i = 0; i < parts.length; i++) {
	    String part = parts[i].trim();
	    if (!part.isEmpty()) {
		// Check if this part contains multiple actions (look for action keywords)
		// This is a simple heuristic - Claude will do the final parsing
		if (i > 0) {
		    preprocessed.append("; ");
		}
		preprocessed.append(part);
	    }
	}

	return preprocessed.toString();
    }

    /**
     * Build prompt for Claude to parse billing notes into structured actions.
     */
    private String buildBillingNotesParsePrompt(String billingNotes) {
	// Ensure billing notes are properly included
	if (billingNotes == null || billingNotes.trim().isEmpty()) {
	    throw new IllegalArgumentException("Billing notes cannot be null or empty");
	}

	StringBuilder prompt = new StringBuilder();

	prompt.append(
		"You are a medical billing expert. Parse the following billing notes and extract ALL actions in structured JSON format.\n\n");
	prompt.append("=== BILLING NOTES TO PARSE ===\n");
	prompt.append(billingNotes);
	prompt.append("\n=== END OF BILLING NOTES ===\n\n");

	prompt.append("Extract every action from the billing notes above and return them as a JSON array.\n\n");

	prompt.append("REQUIRED JSON FORMAT:\n");
	prompt.append("[\n");
	prompt.append("  {\n");
	prompt.append("    \"action\": \"ADD\" | \"DELETE\" | \"REMOVE\" | \"CHANGE\" | \"PUT\",\n");
	prompt.append("    \"type\": \"CPT\" | \"ICD\" | \"MODIFIER\"  | \"POS\"| \"OTHER\",\n");
	prompt.append("    \"target\": \"the code/item being acted upon (e.g., '99213', 'J2315', 'Mod 25')\",\n");
	prompt.append("    \"value\": \"new value if action is CHANGE/PUT (e.g., '99214'), null otherwise\",\n");
	prompt.append("    \"modifier\": \"modifier code if applicable (e.g., '25', '59', '17'), null otherwise\",\n");
	prompt.append(
		"    \"modifierTarget\": \"code that modifier applies to (e.g., '99214', '81002'), null otherwise\",\n");
	prompt.append("    \"primaryDiagnosis\": \"ICD code to set as primary diagnosis (pdx) if action involves pdx, null otherwise\",\n");
	prompt.append("    \"primaryDiagnosisTargets\": \"array of CPT codes that should have this primary dx (e.g., ['99214', 'G2211']), null otherwise\",\n");
	prompt.append("    \"secondaryDiagnosis\": \"ICD code to set as secondary diagnosis (sdx) if action involves sdx/secondary, null otherwise\",\n");
	prompt.append("    \"secondaryDiagnosisTargets\": \"array of CPT codes that should have this secondary dx (e.g., ['99214', 'G2211']), null otherwise\",\n");
	prompt.append("    \"description\": \"human-readable description of the action\",\n");
	prompt.append("    \"originalText\": \"the exact original text from billing notes for this action\"\n");
	prompt.append("  }\n");
	prompt.append("]\n\n");

	prompt.append("ACTION TYPE DEFINITIONS:\n");
	prompt.append("- ADD: Add a new code, modifier, or item (e.g., 'Add J2315', 'Add Mod 25')\n");
	prompt.append("- DELETE: Delete/remove a code or item (e.g., 'Delete Z13.228')\n");
	prompt.append("- REMOVE: Same as DELETE\n");
	prompt.append("- CHANGE: Change/replace a code with another (e.g., 'Change 99213 to 99214')\n");
	prompt.append("- PUT: Same as CHANGE. Also used for setting primary diagnosis: 'put X as pdx to Y' means set ICD code X as primary diagnosis (pdx) for CPT code(s) Y\n\n");
	
	prompt.append("PRIMARY DIAGNOSIS (PDX) HANDLING:\n");
	prompt.append("- When you see 'put X as pdx to Y' or 'put X pdx to Y', this means:\n");
	prompt.append("  * Set ICD code X as the primary diagnosis (position 1) for CPT code(s) Y\n");
	prompt.append("  * X may be an ICD code that needs normalization (e.g., 'm54.2as' should be normalized to 'M54.25')\n");
	prompt.append("  * Y can be a single CPT code or multiple codes separated by commas\n");
	prompt.append("  * Create an action with action='PUT', type='ICD', primaryDiagnosis=X (normalized), primaryDiagnosisTargets=[list of CPT codes]\n\n");
	
	prompt.append("SECONDARY DIAGNOSIS (SDX) HANDLING:\n");
	prompt.append("- When you see 'put X as sdx to Y', 'put X sdx to Y', 'put X secondary to Y', or 'put X as secondary to Y', this means:\n");
	prompt.append("  * Set ICD code X as the secondary diagnosis (position 2) for CPT code(s) Y\n");
	prompt.append("  * X may be an ICD code that needs normalization (e.g., 'm54.2as' should be normalized to 'M54.25')\n");
	prompt.append("  * Y can be a single CPT code or multiple codes separated by commas\n");
	prompt.append("  * Create an action with action='PUT', type='ICD', secondaryDiagnosis=X (normalized), secondaryDiagnosisTargets=[list of CPT codes]\n");
	prompt.append("- ICD CODE NORMALIZATION RULES:\n");
	prompt.append("  * Convert to uppercase (e.g., 'm54.2as' -> 'M54.2AS')\n");
	prompt.append("  * If code ends with 'as' or 'AS', replace with '5' (e.g., 'M54.2AS' -> 'M54.25')\n");
	prompt.append("  * If code ends with 'bs' or 'BS', replace with '6' (e.g., 'M54.2BS' -> 'M54.26')\n");
	prompt.append("  * If code ends with 'cs' or 'CS', replace with '7' (e.g., 'M54.2CS' -> 'M54.27')\n");
	prompt.append("  * Ensure proper ICD-10 format: Letter(s) followed by digits, optional decimal, then digits\n");
	prompt.append("  * Examples: 'm54.2as' -> 'M54.25', 'G89.21as' -> 'G89.215', 'E11.9' -> 'E11.9'\n\n");

	prompt.append("CODE TYPE DEFINITIONS:\n");
	prompt.append("- CPT: Current Procedural Terminology codes (e.g., 99213, 99214, J2315)\n");
	prompt.append("- ICD: International Classification of Diseases codes (e.g., Z13.228, F10.11)\n");
	prompt.append("- MODIFIER: Modifier codes (e.g., Mod 25, Mod 59, Mod 17)\n");
	prompt.append("- CODE: Generic code if type is unclear\n");
	prompt.append("- OTHER: Other types of items\n\n");

	prompt.append("EXAMPLES:\n");
	prompt.append("Input: \"Change 99213 to 99214\"\n");
	prompt.append(
		"Output: {\"action\": \"CHANGE\", \"type\": \"CPT\", \"target\": \"99213\", \"value\": \"99214\", \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Change CPT code 99213 to 99214\", \"originalText\": \"Change 99213 to 99214\"}\n\n");

	prompt.append("Input: \"Add Mod 25 to 99214\"\n");
	prompt.append(
		"Output: {\"action\": \"ADD\", \"type\": \"MODIFIER\", \"target\": null, \"value\": null, \"modifier\": \"25\", \"modifierTarget\": \"99214\", \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Add modifier 25 to CPT code 99214\", \"originalText\": \"Add Mod 25 to 99214\"}\n\n");

	prompt.append("Input: \"Delete Z13.228\"\n");
	prompt.append(
		"Output: {\"action\": \"DELETE\", \"type\": \"ICD\", \"target\": \"Z13.228\", \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Delete ICD code Z13.228\", \"originalText\": \"Delete Z13.228\"}\n\n");

	prompt.append("Input: \"Add J2315\"\n");
	prompt.append(
		"Output: {\"action\": \"ADD\", \"type\": \"CPT\", \"target\": \"J2315\", \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Add CPT code J2315\", \"originalText\": \"Add J2315\"}\n\n");

	prompt.append("Input: \"Add Mod 17 with J2315\" or \"Add J7 Mod. with J2315\"\n");
	prompt.append(
		"Output: {\"action\": \"ADD\", \"type\": \"MODIFIER\", \"target\": null, \"value\": null, \"modifier\": \"17\" or \"7\", \"modifierTarget\": \"J2315\", \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Add modifier 17 (or 7) to CPT code J2315\", \"originalText\": \"Add Mod 17 with J2315\"}\n\n");

	prompt.append("Input: \"Change 81001 to VIVI TROL add J2315 with 5*\"\n");
	prompt.append("Output: [\n");
	prompt.append(
		"  {\"action\": \"CHANGE\", \"type\": \"CPT\", \"target\": \"81001\", \"value\": \"VIVI TROL\", \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Change CPT code 81001 to VIVI TROL\", \"originalText\": \"Change 81001 to VIVI TROL\"},\n");
	prompt.append(
		"  {\"action\": \"ADD\", \"type\": \"CPT\", \"target\": \"J2315\", \"value\": \"5*\", \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Add CPT code J2315 with 5*\", \"originalText\": \"add J2315 with 5*\"}\n");
	prompt.append("]\n\n");
	
	prompt.append("Input: \"put m54.2as pdx to 99214,G2211\"\n");
	prompt.append("Output: {\"action\": \"PUT\", \"type\": \"ICD\", \"target\": null, \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": \"M54.25\", \"primaryDiagnosisTargets\": [\"99214\", \"G2211\"], \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Set M54.25 as primary diagnosis for CPT codes 99214 and G2211\", \"originalText\": \"put m54.2as pdx to 99214,G2211\"}\n\n");
	
	prompt.append("Input: \"put G89.21as pdx to G3002\"\n");
	prompt.append("Output: {\"action\": \"PUT\", \"type\": \"ICD\", \"target\": null, \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": \"G89.215\", \"primaryDiagnosisTargets\": [\"G3002\"], \"secondaryDiagnosis\": null, \"secondaryDiagnosisTargets\": null, \"description\": \"Set G89.215 as primary diagnosis for CPT code G3002\", \"originalText\": \"put G89.21as pdx to G3002\"}\n\n");
	
	prompt.append("Input: \"put E11.9 sdx to 99214\"\n");
	prompt.append("Output: {\"action\": \"PUT\", \"type\": \"ICD\", \"target\": null, \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": \"E11.9\", \"secondaryDiagnosisTargets\": [\"99214\"], \"description\": \"Set E11.9 as secondary diagnosis for CPT code 99214\", \"originalText\": \"put E11.9 sdx to 99214\"}\n\n");
	
	prompt.append("Input: \"put m54.2as secondary to 99214,G2211\"\n");
	prompt.append("Output: {\"action\": \"PUT\", \"type\": \"ICD\", \"target\": null, \"value\": null, \"modifier\": null, \"modifierTarget\": null, \"primaryDiagnosis\": null, \"primaryDiagnosisTargets\": null, \"secondaryDiagnosis\": \"M54.25\", \"secondaryDiagnosisTargets\": [\"99214\", \"G2211\"], \"description\": \"Set M54.25 as secondary diagnosis for CPT codes 99214 and G2211\", \"originalText\": \"put m54.2as secondary to 99214,G2211\"}\n\n");

	prompt.append("CRITICAL RULES:\n");
	prompt.append("1. Parse the EXACT billing notes provided above (between === markers)\n");
	prompt.append("2. Extract EVERY action from the billing notes\n");
	prompt.append(
		"3. Actions are typically separated by semicolons (;), but may also be combined in one statement.\n");
	prompt.append(
		"4. CRITICAL: Even within a single segment (between semicolons), if you see multiple distinct actions, you MUST split them into separate objects.\n");
	prompt.append("   - Look for action keywords: \"Change\", \"Add\", \"Delete\", \"Remove\", \"Put\"\n");
	prompt.append(
		"   - When you see a new action keyword after completing a previous action, that indicates a new action.\n");
	prompt.append("   - Example: \"Change 81001 to VIVI TROL add J2315 with 5*\" contains TWO separate actions:\n");
	prompt.append("     * Action 1: \"Change 81001 to VIVI TROL\" (action keyword: \"Change\")\n");
	prompt.append("     * Action 2: \"add J2315 with 5*\" (action keyword: \"add\")\n");
	prompt.append("   - These must be TWO separate JSON objects in the array.\n");
	prompt.append("5. Pattern to detect multiple actions in one segment:\n");
	prompt.append("   - If you see: [Action1] [Action2] (e.g., \"Change X to Y add Z\")\n");
	prompt.append("   - Split at the second action keyword: \"Change X to Y\" and \"add Z\"\n");
	prompt.append("6. Each action should be a separate object in the array\n");
	prompt.append(
		"7. Preserve the EXACT original text for each action in 'originalText' field (use the split portion, not the combined text)\n");
	prompt.append("8. If action mentions \"DO NOT\" or \"NEVER\", still extract it as an action\n");
	prompt.append("9. Use null for optional fields that don't apply\n");
	prompt.append(
		"10. Return ONLY valid JSON array, no markdown code blocks, no explanations, no additional text\n");
	prompt.append("11. Start your response directly with [ and end with ]\n\n");

	prompt.append("Now parse the billing notes provided above and return the JSON array of actions:");

	return prompt.toString();
    }

    /**
     * Extract JSON from Claude's response (removes markdown code blocks if
     * present).
     */
    private String extractJsonFromResponse(String response) {
	if (response == null || response.trim().isEmpty()) {
	    return "[]";
	}

	String cleaned = response.trim();

	// Remove markdown code blocks if present
	if (cleaned.startsWith("```")) {
	    int startIndex = cleaned.indexOf("```");
	    if (startIndex >= 0) {
		int newlineAfterStart = cleaned.indexOf("\n", startIndex);
		if (newlineAfterStart > 0) {
		    cleaned = cleaned.substring(newlineAfterStart + 1);
		} else {
		    cleaned = cleaned.substring(startIndex + 3);
		}
	    }
	    int endIndex = cleaned.lastIndexOf("```");
	    if (endIndex > 0) {
		cleaned = cleaned.substring(0, endIndex);
	    }
	}

	return cleaned.trim();
    }

    /**
     * Parse JSON string to list of BillingAction objects.
     */
    private List<BillingAction> parseActionsFromJson(String jsonResponse) {
	List<BillingAction> actions = new ArrayList<>();

	try {
	    JsonNode rootNode = objectMapper.readTree(jsonResponse);

	    if (rootNode.isArray()) {
		for (JsonNode actionNode : rootNode) {
		    BillingAction action = parseActionNode(actionNode);
		    if (action != null) {
			actions.add(action);
		    }
		}
	    } else if (rootNode.isObject()) {
		// Single action
		BillingAction action = parseActionNode(rootNode);
		if (action != null) {
		    actions.add(action);
		}
	    }
	} catch (Exception e) {
	    logger.error("Error parsing actions from JSON: {}", e.getMessage(), e);
	}

	return actions;
    }

    /**
     * Parse a single action node from JSON.
     */
    private BillingAction parseActionNode(JsonNode actionNode) {
	try {
	    BillingAction action = new BillingAction();

	    if (actionNode.has("action")) {
		JsonNode actionNodeValue = actionNode.get("action");
		if (!actionNodeValue.isNull()) {
		    String actionStr = actionNodeValue.asText().toUpperCase();
		    action.setAction(ActionType.valueOf(actionStr));
		}
	    }

	    if (actionNode.has("type")) {
		JsonNode typeNodeValue = actionNode.get("type");
		if (!typeNodeValue.isNull()) {
		    String typeStr = typeNodeValue.asText().toUpperCase();
		    action.setType(CodeType.valueOf(typeStr));
		}
	    }

	    if (actionNode.has("target")) {
		JsonNode targetNode = actionNode.get("target");
		if (!targetNode.isNull()) {
		    action.setTarget(targetNode.asText());
		} else {
		    action.setTarget(null);
		}
	    }

	    if (actionNode.has("value")) {
		JsonNode valueNode = actionNode.get("value");
		if (!valueNode.isNull()) {
		    action.setValue(valueNode.asText());
		} else {
		    action.setValue(null);
		}
	    }

	    if (actionNode.has("modifier")) {
		JsonNode modifierNode = actionNode.get("modifier");
		if (!modifierNode.isNull()) {
		    action.setModifier(modifierNode.asText());
		} else {
		    action.setModifier(null);
		}
	    }

	    if (actionNode.has("modifierTarget")) {
		JsonNode modifierTargetNode = actionNode.get("modifierTarget");
		if (!modifierTargetNode.isNull()) {
		    action.setModifierTarget(modifierTargetNode.asText());
		} else {
		    action.setModifierTarget(null);
		}
	    }

	    if (actionNode.has("description")) {
		JsonNode descriptionNode = actionNode.get("description");
		if (!descriptionNode.isNull()) {
		    action.setDescription(descriptionNode.asText());
		} else {
		    action.setDescription(null);
		}
	    }

	    if (actionNode.has("originalText")) {
		JsonNode originalTextNode = actionNode.get("originalText");
		if (!originalTextNode.isNull()) {
		    action.setOriginalText(originalTextNode.asText());
		} else {
		    action.setOriginalText(null);
		}
	    }

	    if (actionNode.has("primaryDiagnosis")) {
		JsonNode primaryDiagnosisNode = actionNode.get("primaryDiagnosis");
		if (!primaryDiagnosisNode.isNull()) {
		    String primaryDx = primaryDiagnosisNode.asText();
		    // Normalize the ICD code
		    primaryDx = normalizeICDCode(primaryDx);
		    action.setPrimaryDiagnosis(primaryDx);
		} else {
		    action.setPrimaryDiagnosis(null);
		}
	    }

	    if (actionNode.has("primaryDiagnosisTargets")) {
		JsonNode primaryDiagnosisTargetsNode = actionNode.get("primaryDiagnosisTargets");
		if (!primaryDiagnosisTargetsNode.isNull() && primaryDiagnosisTargetsNode.isArray()) {
		    List<String> targets = new ArrayList<>();
		    for (JsonNode targetNode : primaryDiagnosisTargetsNode) {
			if (!targetNode.isNull()) {
			    targets.add(targetNode.asText().trim());
			}
		    }
		    action.setPrimaryDiagnosisTargets(targets);
		} else {
		    action.setPrimaryDiagnosisTargets(null);
		}
	    }

	    if (actionNode.has("secondaryDiagnosis")) {
		JsonNode secondaryDiagnosisNode = actionNode.get("secondaryDiagnosis");
		if (!secondaryDiagnosisNode.isNull()) {
		    String secondaryDx = secondaryDiagnosisNode.asText();
		    // Normalize the ICD code
		    secondaryDx = normalizeICDCode(secondaryDx);
		    action.setSecondaryDiagnosis(secondaryDx);
		} else {
		    action.setSecondaryDiagnosis(null);
		}
	    }

	    if (actionNode.has("secondaryDiagnosisTargets")) {
		JsonNode secondaryDiagnosisTargetsNode = actionNode.get("secondaryDiagnosisTargets");
		if (!secondaryDiagnosisTargetsNode.isNull() && secondaryDiagnosisTargetsNode.isArray()) {
		    List<String> targets = new ArrayList<>();
		    for (JsonNode targetNode : secondaryDiagnosisTargetsNode) {
			if (!targetNode.isNull()) {
			    targets.add(targetNode.asText().trim());
			}
		    }
		    action.setSecondaryDiagnosisTargets(targets);
		} else {
		    action.setSecondaryDiagnosisTargets(null);
		}
	    }

	    return action;
	} catch (Exception e) {
	    logger.error("Error parsing action node: {}", e.getMessage(), e);
	    return null;
	}
    }

    /**
     * Execute actions on a claim data structure.
     * 
     * @param actions   List of actions to execute
     * @param claimData The claim data Map to modify
     * @return List of execution results
     */
    public List<ActionResult> executeActions(List<BillingAction> actions, Map<String, Object> claimData) {
	List<ActionResult> results = new ArrayList<>();

	if (actions == null || actions.isEmpty()) {
	    logger.warn("No actions to execute");
	    return results;
	}

	if (claimData == null) {
	    claimData = new HashMap<>();
	}

	logger.info("Executing {} actions...", actions.size());

	for (BillingAction action : actions) {
	    ActionResult result = executeAction(action, claimData);
	    results.add(result);
	}

	logger.info("Completed execution of {} actions", actions.size());
	return results;
    }

    /**
     * Execute a single action.
     */
    ActionResult executeAction(BillingAction action, Map<String, Object> claimData) {
	ActionResult result = new ActionResult();
	result.setAction(action);
	result.setSuccess(false);

	try {
	    switch (action.getAction()) {
	    case ADD:
		result = executeAddAction(action, claimData);
		break;
	    case DELETE:
		result = executeDeleteAction(action, claimData);
		break;
	    case REMOVE:
		result = executeDeleteAction(action, claimData);
		break;
	    case CHANGE:
		result = executeChangeAction(action, claimData);
		break;
	    case PUT:
		result = executeChangeAction(action, claimData);
		break;
	    default:
		result.setMessage("Unknown action type: " + action.getAction());
		logger.warn("Unknown action type: {}", action.getAction());
	    }
	} catch (Exception e) {
	    result.setMessage("Error executing action: " + e.getMessage());
	    logger.error("Error executing action: {}", e.getMessage(), e);
	}

	return result;
    }

    /**
     * Execute ADD action.
     */
    private ActionResult executeAddAction(BillingAction action, Map<String, Object> claimData) {
	ActionResult result = new ActionResult();
	result.setAction(action);
	ScreenshotService screenshotService = new ScreenshotService();
	try {

	    if (action.getType() == CodeType.MODIFIER && action.getModifier() != null) {
		find(action.getModifierTarget());
		// Add modifier to a code
		String modifier = action.getModifier();
		String targetCode = action.getModifierTarget() != null ? action.getModifierTarget()
			: action.getTarget();
		Point point = TextService.findTextLocation(action.getModifierTarget(), 17, 55, 35, 15);
		Point anchorPoint = TextService.getAnchorPercent(point, 0, 17, 0, 0);
		if (anchorPoint != null) {
		    System.out.println("Text found at: (" + point.getX() + ", " + point.getY() + ")");

		    // Convert Point to Location for clicking
		    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
		    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
		    TextService.clickAtLocation(location);

		    Thread.sleep(2000);
		    sikuli.typeText(action.getModifier());

		} else {
		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
		    System.out.println("Text  not found in the specified region!");

		}

		PopUp.showSnackbarOn(
			"Agent completed   " + action.getAction() + " action for " + action.getModifierTarget(),
			PopUp.StatusType.SUCCESS);
	    } else if (action.getType().equals(CodeType.CPT)) {

		// Show a permanent snackbar
		// for clicking add cpt
		sikuli.anchorClickPercentage("cptHcps_claim.png", 0.0, 13.0, 0, 0);
		Thread.sleep(2000);
		// clicking below cpt text to enter cpt code
		sikuli.anchorClickPercentage("cpt_add.png", 0, 0, 0, 3.0);
		Thread.sleep(2000);
		sikuli.typeText(action.getTarget());

		Thread.sleep(1000);
		sikuli.click("cpt_ok.png");
		System.out.println(" adding cpt code");
		PopUp.showSnackbarOn("Agent completed   " + action.getAction() + " action for " + action.getTarget(),
			PopUp.StatusType.SUCCESS);
	    } else if (action.getType().equals(CodeType.ICD)) {
		sikuli.anchorClickPercentage("icdCodes.png", 0, 16, 0, 0);
		Thread.sleep(1000);
		sikuli.clickType("typecode_cpt.png", action.getTarget());
		Thread.sleep(2000);

		sikuli.anchorClickPercentage("icd_settings.png", 0, 0, 0, 5);
		Thread.sleep(2000);
		sikuli.click("icd_add_ok.png");
//		Point point = TextService.findTextLocation(action.getTarget(), 23, 29, 38, 20);
//
//		Point anchorPoint = TextService.getAnchorPercent(point, 0, 2, 0, 0);
//		if (anchorPoint != null) {
//		    System.out.println("Text found at: (" + anchorPoint.getX() + ", " + anchorPoint.getY() + ")");
//
//		    // Convert Point to Location for clicking
//		    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
//		    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
//		    TextService.clickAtLocation(location);
//
//		    Thread.sleep(2000);
//		    sikuli.click("icd_add_ok.png");
//
//		} else {
//		    System.out.println("Text  not found in the specified region!");
//		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
//
//		}

		System.out.println(" for adding icd codes ");
	    }
	} catch (Exception e) {
	    result.setMessage("Error adding: " + e.getMessage());
	    logger.error("Error executing ADD action: {}", e.getMessage(), e);
	}

	return result;
    }

    /**
     * Execute DELETE/REMOVE action.
     */
    private ActionResult executeDeleteAction(BillingAction action, Map<String, Object> claimData) {
	ActionResult result = new ActionResult();
	result.setAction(action);
	SikuliService sk = new SikuliService();
	try {

	    String target = action.getTarget();
	    CodeType type = action.getType();
	    if (action.getType().equals("")) {
		find(action.getTarget());
		System.out.println(" deleting cpt code");
		Thread.sleep(3000);
		// for checking cpt code
		Point point = TextService.findTextLocation(action.getModifierTarget(), 17, 55, 35, 15);
		Point anchorPoint = TextService.getAnchorPercent(point, 0, 1, 0, 0);
		if (anchorPoint != null) {
		    System.out.println("Text found at: (" + point.getX() + ", " + point.getY() + ")");

		    // Convert Point to Location for clicking
		    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
		    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
		    TextService.clickAtLocation(location);

		    Thread.sleep(2000);
		    // fpr clicking delete icon
		    sk.anchorClickPercentage("cptHcps_claim.png", 0.0, 20.0, 0, 0);
		} else {
		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
		    System.out.println("Text  not found in the specified region!");

		}

		Thread.sleep(2000);
//		sk.click("yes_delete_cpt.png");

	    } else if (action.getType().equals("MODIFIER")) {
		find(action.getModifierTarget());
		// for the clicking the modifier
		TextService.anchorClick(action.getModifierTarget(), 0, 0, 0, 0);
		Thread.sleep(2000);
		Robot robot = new Robot();

		// Press keys
		robot.keyPress(KeyEvent.VK_BACK_SPACE);
		robot.keyRelease(KeyEvent.VK_BACK_SPACE);
		System.out.println(" for deleting modifyers ");
	    } else if (action.getType().equals(CodeType.ICD)) {
		find(action.getTarget());
		System.out.println(" for icd code deleting");
		TextService.moveTo(17, 45, 35, 15);
		Point point = TextService.findTextLocation(action.getTarget(), 17, 45, 35, 15);
		Point anchorPoint = TextService.getAnchorPercent(point, 0, 19, 0, 0);
		if (anchorPoint != null) {
		    System.out.println("Text found at: (" + point.getX() + ", " + point.getY() + ")");

		    // Convert Point to Location for clicking
		    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
		    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
		    TextService.clickAtLocation(location);

		    Thread.sleep(2000);
//		    RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
		    sk.click("yes_delete_cpt.png",3);

		} else {
		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
		    System.out.println("Text  not found in the specified region!");

		}
//		  
	    }

	} catch (Exception e) {
	    result.setMessage("Error deleting: " + e.getMessage());
	    logger.error("Error executing DELETE action: {}", e.getMessage(), e);
	}

	return result;
    }

    /**
     * Execute CHANGE/PUT action.
     */
    static SikuliService sikuli = new SikuliService();

    private ActionResult executeChangeAction(BillingAction action, Map<String, Object> claimData)
	    throws InterruptedException, AWTException {
	Robot robot = new Robot();
	ActionResult result = new ActionResult();
	result.setAction(action);
	TextService tService = new TextService();
	SikuliService sk = new SikuliService();
	logger.info("inside the change actionss");

	try {
	    // Check if this is a primary diagnosis assignment
	    if (action.getPrimaryDiagnosis() != null && action.getPrimaryDiagnosisTargets() != null 
		    && !action.getPrimaryDiagnosisTargets().isEmpty()) {
		// This is a "put X as pdx to Y" action - change diagnosis position to 1
		logger.info("Changing diagnosis position: Setting {} as primary (position 1) for CPT codes: {}", 
			action.getPrimaryDiagnosis(), action.getPrimaryDiagnosisTargets());
		
		String primaryDx = action.getPrimaryDiagnosis();
		List<String> targetCodes = action.getPrimaryDiagnosisTargets();
		
		// For each CPT code, change the diagnosis position to set primary dx
		for (String cptCode : targetCodes) {
		    try {
			logger.info("Changing diagnosis position: Setting {} as primary (position 1) for CPT code {}", 
				primaryDx, cptCode);
			System.out.println("Setting primary diagnosis " + primaryDx + " as position 1 for CPT code " + cptCode);
			
			// Step 1: Find the CPT code
			find(cptCode);
			Thread.sleep(2000);
			
			Point point = TextService.findTextLocation(cptCode, 17, 55, 35, 15);
			if (point == null) {
			    logger.warn("CPT code {} not found, skipping primary diagnosis assignment", cptCode);
			    PopUp.showSnackbarOn("Agent: CPT code " + cptCode + " not found", PopUp.StatusType.ERROR);
			    continue;
			}
			
			// Step 2: Double-click on CPT code to open details
			Location location = new Location(point.getX(), point.getY());
			System.out.println("Opening CPT code details at: (" + location.x + ", " + location.y + ")");
			TextService.doubleClickAtLocation(location);
			
			Thread.sleep(2000);
			
			// Step 3: Click on CPT info/details button
			sikuli.click("cptInfo.png");
			Thread.sleep(2000);
			
			// Step 4: Navigate to diagnosis section and find the ICD code
			// Search for the primary diagnosis ICD code
			find(primaryDx);
			Thread.sleep(1500);
			
			// Step 5: Find the ICD code in the diagnosis list
			Point dxPoint = TextService.findTextLocation(primaryDx, 17, 45, 35, 15);
			if (dxPoint == null) {
			    // Try a different region or search again
			    logger.warn("Primary diagnosis {} not found in diagnosis list, trying alternative search", primaryDx);
			    dxPoint = TextService.findTextLocation(primaryDx, 20, 30, 50, 40);
			}
			
			if (dxPoint != null) {
			    System.out.println("Found primary diagnosis " + primaryDx + " at: (" + dxPoint.getX() + ", " + dxPoint.getY() + ")");
			    
			    // Step 6: Click on the diagnosis row to select it
			    Location dxLocation = new Location(dxPoint.getX(), dxPoint.getY());
			    TextService.clickAtLocation(dxLocation);
			    Thread.sleep(1000);
			    
			    // Step 7: Change the diagnosis position to 1 (primary)
			    // Look for position/dx position field - typically to the right of the diagnosis code
			    // Click on the position field and change it to 1
			    Point anchorPoint = TextService.getAnchorPercent(dxPoint, 0, 0, 50, 0);
			    if (anchorPoint != null) {
				Location posLocation = new Location(anchorPoint.getX(), anchorPoint.getY());
				TextService.clickAtLocation(posLocation);
				Thread.sleep(500);
				
				// Clear existing position and enter "1"
				robot.keyPress(KeyEvent.VK_CONTROL);
				robot.keyPress(KeyEvent.VK_A);
				robot.keyRelease(KeyEvent.VK_A);
				robot.keyRelease(KeyEvent.VK_CONTROL);
				Thread.sleep(200);
				sikuli.typeText("1");
				Thread.sleep(500);
			    } else {
				// Alternative: Try to find and click a "Set Primary" or "Move to Position 1" button
				// Or use keyboard shortcut if available
				logger.info("Position field not found, trying alternative method to set primary");
				// Try clicking on a "Primary" checkbox or button if available
				// sikuli.click("primary_dx_checkbox.png"); // Uncomment if you have this image
			    }
			    
			    // Step 8: Save the changes
			    sikuli.click("cpt_ok.png");
			    Thread.sleep(2000);
			    
			    logger.info("Successfully set {} as primary diagnosis (position 1) for CPT code {}", 
				primaryDx, cptCode);
			    PopUp.showSnackbarOn("Agent set primary diagnosis " + primaryDx + " (pos 1) for " + cptCode,
				PopUp.StatusType.SUCCESS);
			} else {
			    logger.error("Primary diagnosis {} not found in diagnosis list for CPT code {}", 
				primaryDx, cptCode);
			    PopUp.showSnackbarOn("Agent: Diagnosis " + primaryDx + " not found for " + cptCode, 
				PopUp.StatusType.ERROR);
			    // Close the dialog if open
			    sikuli.click("cpt_ok.png");
			    Thread.sleep(1000);
			}
			
		    } catch (Exception e) {
			logger.error("Error setting primary diagnosis position for CPT code {}: {}", 
				cptCode, e.getMessage(), e);
			PopUp.showSnackbarOn("Agent error setting pdx position for " + cptCode, 
				PopUp.StatusType.ERROR);
			try {
			    // Try to close any open dialogs
			    RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
			    Thread.sleep(1000);
			} catch (Exception ex) {
			    // Ignore
			}
		    }
		}
		
		result.setSuccess(true);
		result.setMessage("Changed diagnosis position: Set " + primaryDx + " as primary (position 1) for " 
			+ targetCodes.size() + " CPT code(s)");
		return result;
	    }

	    // Check if this is a secondary diagnosis assignment
	    if (action.getSecondaryDiagnosis() != null && action.getSecondaryDiagnosisTargets() != null 
		    && !action.getSecondaryDiagnosisTargets().isEmpty()) {
		// This is a "put X as sdx/secondary to Y" action - change diagnosis position to 2
		logger.info("Changing diagnosis position: Setting {} as secondary (position 2) for CPT codes: {}", 
			action.getSecondaryDiagnosis(), action.getSecondaryDiagnosisTargets());
		
		String secondaryDx = action.getSecondaryDiagnosis();
		List<String> targetCodes = action.getSecondaryDiagnosisTargets();
		
		// For each CPT code, change the diagnosis position to set secondary dx
		for (String cptCode : targetCodes) {
		    try {
			logger.info("Changing diagnosis position: Setting {} as secondary (position 2) for CPT code {}", 
				secondaryDx, cptCode);
			System.out.println("Setting secondary diagnosis " + secondaryDx + " as position 2 for CPT code " + cptCode);
			
			// Step 1: Find the CPT code
			find(cptCode);
			Thread.sleep(2000);
			
			Point point = TextService.findTextLocation(cptCode, 17, 55, 35, 15);
			if (point == null) {
			    logger.warn("CPT code {} not found, skipping secondary diagnosis assignment", cptCode);
			    PopUp.showSnackbarOn("Agent: CPT code " + cptCode + " not found", PopUp.StatusType.ERROR);
			    continue;
			}
			
			// Step 2: Double-click on CPT code to open details
			Location location = new Location(point.getX(), point.getY());
			System.out.println("Opening CPT code details at: (" + location.x + ", " + location.y + ")");
			TextService.doubleClickAtLocation(location);
			
			Thread.sleep(2000);
			
			// Step 3: Click on CPT info/details button
			sikuli.click("cptInfo.png");
			Thread.sleep(2000);
			
			// Step 4: Navigate to diagnosis section and find the ICD code
			// Search for the secondary diagnosis ICD code
			find(secondaryDx);
			Thread.sleep(1500);
			
			// Step 5: Find the ICD code in the diagnosis list
			Point dxPoint = TextService.findTextLocation(secondaryDx, 17, 45, 35, 15);
			if (dxPoint == null) {
			    // Try a different region or search again
			    logger.warn("Secondary diagnosis {} not found in diagnosis list, trying alternative search", secondaryDx);
			    dxPoint = TextService.findTextLocation(secondaryDx, 20, 30, 50, 40);
			}
			
			if (dxPoint != null) {
			    System.out.println("Found secondary diagnosis " + secondaryDx + " at: (" + dxPoint.getX() + ", " + dxPoint.getY() + ")");
			    
			    // Step 6: Click on the diagnosis row to select it
			    Location dxLocation = new Location(dxPoint.getX(), dxPoint.getY());
			    TextService.clickAtLocation(dxLocation);
			    Thread.sleep(1000);
			    
			    // Step 7: Change the diagnosis position to 2 (secondary)
			    // Look for position/dx position field - typically to the right of the diagnosis code
			    // Click on the position field and change it to 2
			    Point anchorPoint = TextService.getAnchorPercent(dxPoint, 0, 0, 50, 0);
			    if (anchorPoint != null) {
				Location posLocation = new Location(anchorPoint.getX(), anchorPoint.getY());
				TextService.clickAtLocation(posLocation);
				Thread.sleep(500);
				
				// Clear existing position and enter "2"
				Robot robot2 = new Robot();
				robot2.keyPress(KeyEvent.VK_CONTROL);
				robot2.keyPress(KeyEvent.VK_A);
				robot2.keyRelease(KeyEvent.VK_A);
				robot2.keyRelease(KeyEvent.VK_CONTROL);
				Thread.sleep(200);
				sikuli.typeText("2");
				Thread.sleep(500);
			    } else {
				// Alternative: Try to find and click a "Set Secondary" or "Move to Position 2" button
				logger.info("Position field not found, trying alternative method to set secondary");
				// Try clicking on a "Secondary" checkbox or button if available
				// sikuli.click("secondary_dx_checkbox.png"); // Uncomment if you have this image
			    }
			    
			    // Step 8: Save the changes
			    sikuli.click("cpt_ok.png");
			    Thread.sleep(2000);
			    
			    logger.info("Successfully set {} as secondary diagnosis (position 2) for CPT code {}", 
				secondaryDx, cptCode);
			    PopUp.showSnackbarOn("Agent set secondary diagnosis " + secondaryDx + " (pos 2) for " + cptCode,
				PopUp.StatusType.SUCCESS);
			} else {
			    logger.error("Secondary diagnosis {} not found in diagnosis list for CPT code {}", 
				secondaryDx, cptCode);
			    PopUp.showSnackbarOn("Agent: Diagnosis " + secondaryDx + " not found for " + cptCode, 
				PopUp.StatusType.ERROR);
			    // Close the dialog if open
			    sikuli.click("cpt_ok.png");
			    Thread.sleep(1000);
			}
			
		    } catch (Exception e) {
			logger.error("Error setting secondary diagnosis position for CPT code {}: {}", 
				cptCode, e.getMessage(), e);
			PopUp.showSnackbarOn("Agent error setting sdx position for " + cptCode, 
				PopUp.StatusType.ERROR);
			try {
			    // Try to close any open dialogs
			    RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
			    Thread.sleep(1000);
			} catch (Exception ex) {
			    // Ignore
			}
		    }
		}
		
		result.setSuccess(true);
		result.setMessage("Changed diagnosis position: Set " + secondaryDx + " as secondary (position 2) for " 
			+ targetCodes.size() + " CPT code(s)");
		return result;
	    }

	    if (action.getType().equals(CodeType.CPT)) {
		find(action.getTarget());
		System.out.println(" changing cpt code");
		Thread.sleep(3000);
		Point point = TextService.findTextLocation(action.getTarget(), 17, 55, 35, 15);
		if (point == null) {
		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
		    return result;
		}
		Location location = new Location(point.getX(), point.getY());

		System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
		TextService.doubleClickAtLocation(location);

		Thread.sleep(2000);
		sikuli.click("cptInfo.png");
		Thread.sleep(2000);
		sikuli.anchorClick("cpt-hcpcs.png", 0, 100, 0, 0);
		Thread.sleep(2000);
		sikuli.typeText(action.getValue());
		Thread.sleep(1000);
		sikuli.click();
		sikuli.click("cpt_ok_change.png");
		Thread.sleep(1000);
		sikuli.click("cpt_ok.png");
		Thread.sleep(2000);

	    } else if (action.getType().equals("MODIFIER")) {
		find(action.getModifierTarget());

		Point point = TextService.findTextLocation(action.getModifierTarget(), 17, 55, 35, 15);
		Point anchorPoint = TextService.getAnchorPercent(point, 0, 10, 0, 0);
		if (anchorPoint != null) {
		    System.out.println("Text found at: (" + point.getX() + ", " + point.getY() + ")");

		    // Convert Point to Location for clicking
		    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
		    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
		    TextService.clickAtLocation(location);

		    Thread.sleep(2000);
		    sk.typeText(action.getModifier());

		} else {
		    PopUp.showSnackbarOn("Agent : already updated", PopUp.StatusType.ERROR);
		    System.out.println("Text  not found in the specified region!");

		}

		System.out.println(" for changing modifyers ");
	    } else if (action.getType().equals(CodeType.ICD)) {
		find(action.getTarget());
		System.out.println(" for icd code changing");
	    }
	} catch (Exception e) {
	    result.setMessage("Error changing: " + e.getMessage());
	    logger.error("Error executing CHANGE action: {}", e.getMessage(), e);
	}

	return result;
    }

    /**
     * Save parsed actions to JSON file.
     */
    public String saveActionsToJson(List<BillingAction> actions, String fileName) throws IOException {
	Map<String, Object> data = new HashMap<>();
	data.put("actions", actions);
	data.put("count", actions.size());
	data.put("timestamp", new Date().toString());

	return JsonFileUtil.saveToJsonFile(data, fileName);
    }

    public static void find(String target) throws AWTException, InterruptedException {
	Robot robot = new Robot();
	robot.setAutoDelay(50);

	// Press keys
	robot.keyPress(KeyEvent.VK_CONTROL);
	robot.keyPress(KeyEvent.VK_F);

	// Release keys
	robot.keyRelease(KeyEvent.VK_F);
	robot.keyRelease(KeyEvent.VK_CONTROL);
	Thread.sleep(1000);
	sikuli.typeText(target);
	for (int i = 0; i < 2; i++) {
	    sikuli.pressEnter();
	    Thread.sleep(1000);
	}
	Thread.sleep(2000);
	sikuli.typeText("123");
	RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
	Thread.sleep(2000);

    }

    /**
     * Normalize ICD code format. Handles common variations like:
     * - "m54.2as" -> "M54.25"
     * - "G89.21as" -> "G89.215"
     * - "E11.9" -> "E11.9"
     * 
     * @param code The ICD code to normalize
     * @return Normalized ICD code
     */
    private String normalizeICDCode(String code) {
	if (code == null || code.trim().isEmpty()) {
	    return code;
	}

	String normalized = code.trim().toUpperCase();

	// Handle common suffix replacements
	if (normalized.endsWith("AS")) {
	    normalized = normalized.substring(0, normalized.length() - 2) + "5";
	} else if (normalized.endsWith("BS")) {
	    normalized = normalized.substring(0, normalized.length() - 2) + "6";
	} else if (normalized.endsWith("CS")) {
	    normalized = normalized.substring(0, normalized.length() - 2) + "7";
	} else if (normalized.endsWith("DS")) {
	    normalized = normalized.substring(0, normalized.length() - 2) + "8";
	} else if (normalized.endsWith("ES")) {
	    normalized = normalized.substring(0, normalized.length() - 2) + "9";
	}

	// Ensure proper format: Letter(s) + digits + optional decimal + digits
	// This is a basic normalization - more complex validation could be added
	return normalized;
    }
}
