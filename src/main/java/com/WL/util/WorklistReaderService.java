package com.WL.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the medical authorization worklist table from a screenshot.
 *
 * Owns its own focused prompt so only the tokens actually needed are sent.
 * Uses {@link LLMService} for the raw model call — no HTTP logic here.
 *
 * Extracts:
 *  - total_accounts  : the Y from "0 of Y Selected" shown in the header bar
 *  - selected_count  : X from "X of Y Selected"
 *  - viewed_count    : X from "X of Y Viewed"
 *  - worked_count    : X from "X of Y Worked"
 *  - accounts        : every visible table row
 *
 * Table columns expected (left → right):
 *   Name / DOB | Status / Need By | Auth/Referral Type | Ref Location |
 *   Attending Provider | Eff Date | Units SCH | Units REM | Exp Date |
 *   Insurance | Financial Class
 *
 * Usage:
 *   WorklistReaderService svc = new WorklistReaderService();
 *   Map<String, Object> result = svc.readWorklist("screenshots/worklist.png");
 *   int total = svc.getTotalAccountCount("screenshots/worklist.png"); // → 334
 */
public class WorklistReaderService {

    private static final Logger logger = LoggerFactory.getLogger(WorklistReaderService.class);

    // ─── focused system + user prompts (kept short on purpose) ───────────────

    private static final String SYSTEM_MSG =
            "You are a medical authorization worklist extraction assistant. "
            + "Extract exactly the data asked for. Return ONLY valid JSON — "
            + "no markdown fences, no explanation.";

    /**
     * Focused prompt: describes only what this screen looks like so the model
     * needs fewer tokens to understand context.
     *
     * Key columns map directly to the field names in the JSON so no translation
     * is needed.
     */
    private static final String PROMPT =
            "This is a medical authorization worklist screen.\n\n"

            + "STEP 1 — Header bar (top of the screen):\n"
            + "Find text in the format  \"X of Y Selected\", \"X of Y Viewed\", \"X of Y Worked\".\n"
            + "Extract X (current) and Y (total) for each.\n"
            + "Example: \"0 of 334 Selected\" → selected_count=0, total_accounts=334.\n\n"

            + "STEP 2 — Table rows:\n"
            + "The table has these columns in order:\n"
            + "  1. Name (LAST,FIRST format) — appears on line 1 of the cell\n"
            + "  2. DOB (MM/DD/YYYY) — appears on line 2 of the name cell\n"
            + "  3. Status (e.g. Expired, Approved, Not Applicable/None Needed)\n"
            + "  4. Need By date — appears below Status (may be empty)\n"
            + "  5. Auth/Referral Type\n"
            + "  6. Ref Location\n"
            + "  7. Attending Provider\n"
            + "  8. Eff Date\n"
            + "  9. Units SCH  (first number in the SCH/REM column)\n"
            + " 10. Units REM  (second number in the SCH/REM column)\n"
            + " 11. Exp Date\n"
            + " 12. Insurance\n"
            + " 13. Financial Class\n\n"

            + "Return ONLY this JSON — no markdown:\n"
            + "{\n"
            + "  \"total_accounts\": 334,\n"
            + "  \"selected_count\": 0,\n"
            + "  \"viewed_count\": 0,\n"
            + "  \"worked_count\": 0,\n"
            + "  \"accounts\": [\n"
            + "    {\n"
            + "      \"name\": \"WARD,TRACY L\",\n"
            + "      \"dob\": \"04/25/1972\",\n"
            + "      \"status\": \"Expired\",\n"
            + "      \"need_by\": \"\",\n"
            + "      \"auth_referral_type\": \"Outpatient Sleep Center\",\n"
            + "      \"ref_location\": \"WMC Sleep Center\",\n"
            + "      \"attending_provider\": \"Smith,Irving S\",\n"
            + "      \"eff_date\": \"01/27/26\",\n"
            + "      \"units_sch\": \"0\",\n"
            + "      \"units_rem\": \"1\",\n"
            + "      \"exp_date\": \"01/27/26\",\n"
            + "      \"insurance\": \"WELL SENSE HEALTH PLAN\",\n"
            + "      \"financial_class\": \"MEDICAID\"\n"
            + "    }\n"
            + "  ]\n"
            + "}";

    // ─── fields ───────────────────────────────────────────────────────────────

    private final LLMService llmService;
    private final ObjectMapper mapper = new ObjectMapper();

    // ─── constructors ─────────────────────────────────────────────────────────

    /** Uses the default self-hosted API URL. */
    public WorklistReaderService() {
        this.llmService = new LLMService();
    }

    /** Inject a pre-configured LLMService (useful for testing / custom model). */
    public WorklistReaderService(LLMService llmService) {
        this.llmService = llmService;
    }

    /** Construct with a custom API URL. */
    public WorklistReaderService(String apiUrl) {
        this.llmService = new LLMService(apiUrl);
    }

    // ─── public API ───────────────────────────────────────────────────────────

    /**
     * Read the full worklist from the given screenshot path.
     *
     * @param imagePath path to the worklist screenshot
     * @return Map with keys: total_accounts, selected_count, viewed_count,
     *         worked_count, accounts (List of account maps)
     */
    public Map<String, Object> readWorklist(String imagePath) throws IOException {
        return readWorklist(new File(imagePath));
    }

    /**
     * Read the full worklist from the given image file.
     */
    public Map<String, Object> readWorklist(File imageFile) throws IOException {
        logger.info("Reading worklist from: {}", imageFile.getName());

        String raw  = llmService.callWithImage(imageFile, SYSTEM_MSG, PROMPT, 4096, 0.0);
        String json = extractJson(raw);

        try {
            TypeReference<Map<String, Object>> typeRef = new TypeReference<>() {};
            Map<String, Object> result = mapper.readValue(json, typeRef);
            logger.info("Worklist read: total_accounts={}, rows={}",
                    result.get("total_accounts"),
                    result.get("accounts") instanceof List ? ((List<?>) result.get("accounts")).size() : 0);
            return result;
        } catch (Exception e) {
            logger.error("Failed to parse worklist response: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to parse response: " + e.getMessage());
            error.put("raw_response", raw);
            return error;
        }
    }

    /**
     * Returns only the total account count (the Y from "0 of Y Selected").
     * Example: for "0 of 334 Selected" this returns 334.
     */
    public int getTotalAccountCount(String imagePath) throws IOException {
        Map<String, Object> result = readWorklist(imagePath);
        Object count = result.get("total_accounts");
        if (count instanceof Number) {
            return ((Number) count).intValue();
        }
        return -1;
    }

    /**
     * Returns only the list of account rows extracted from the visible table.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getAccounts(String imagePath) throws IOException {
        Map<String, Object> result = readWorklist(imagePath);
        Object accounts = result.get("accounts");
        if (accounts instanceof List) {
            return (List<Map<String, Object>>) accounts;
        }
        return new ArrayList<>();
    }

    /**
     * Returns a human-readable summary string.
     * Example: "334 accounts total | 0 selected | 0 viewed | 0 worked | 17 rows visible"
     */
    public String getSummary(String imagePath) throws IOException {
        Map<String, Object> result = readWorklist(imagePath);
        int total    = toInt(result.get("total_accounts"));
        int selected = toInt(result.get("selected_count"));
        int viewed   = toInt(result.get("viewed_count"));
        int worked   = toInt(result.get("worked_count"));
        int visible  = result.get("accounts") instanceof List ? ((List<?>) result.get("accounts")).size() : 0;
        return String.format("%d accounts total | %d selected | %d viewed | %d worked | %d rows visible",
                total, selected, viewed, worked, visible);
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private String extractJson(String text) {
        if (text == null) return "{}";
        text = text.trim();
        if (text.contains("```json")) {
            int s = text.indexOf("```json") + 7;
            int e = text.indexOf("```", s);
            if (e > s) return text.substring(s, e).trim();
        } else if (text.contains("```")) {
            int s = text.indexOf("```") + 3;
            int e = text.indexOf("```", s);
            if (e > s) return text.substring(s, e).trim();
        }
        int s = text.indexOf("{");
        int e = text.lastIndexOf("}") + 1;
        if (s != -1 && e > s) return text.substring(s, e);
        return text;
    }

    private int toInt(Object val) {
        if (val instanceof Number) return ((Number) val).intValue();
        return 0;
    }
}
