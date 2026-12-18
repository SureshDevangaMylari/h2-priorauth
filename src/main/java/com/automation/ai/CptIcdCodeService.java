package com.automation.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the CPT and ICD-10 codes for one problem by reading the full document text.
 *
 * Uses {@link LLMService#call(String, String)}. Codes are taken from the document
 * and must apply to the given problem. When a code is not in the document, that
 * field is an empty string.
 *
 * <pre>
 * CptIcdCodeService codes = new CptIcdCodeService();
 * Map&lt;String, String&gt; result = codes.getCptAndIcd(problem, documentText);
 * String cpt = result.get("cpt");
 * String icd = result.get("icd");
 * </pre>
 */
public class CptIcdCodeService {

    private static final Logger logger = LoggerFactory.getLogger(CptIcdCodeService.class);

    static final String CPT = "cpt";
    static final String CPT_DESCRIPTION = "cptDescription";
    static final String ICD = "icd";
    static final String ICD_DESCRIPTION = "icdDescription";

    private static final Pattern ICD_CODE = Pattern.compile(
            "\\b([A-Z][0-9][0-9A-Z](?:\\.[0-9A-Z]{1,4})?)\\b");
    /** CPT (5 digits, or Category II/III) or HCPCS Level II. */
    private static final Pattern CPT_CODE = Pattern.compile(
            "\\b(\\d{5}|\\d{4}[FTU]|[A-V]\\d{4})\\b");

    private static final Set<String> EMPTY_TOKENS = Set.of(
            "", "n/a", "na", "none", "null", "nil", "unknown", "not found", "notfound", "-", "--");

    private static final String SYSTEM_PROMPT =
            "You extract medical codes from a clinical document. "
                    + "Return ONLY valid JSON. No markdown fences and no explanation. "
                    + "Use an empty string for any code or description that is not written in the document.";

    private final LLMService llmService;

    public CptIcdCodeService() {
        this(new LLMService());
    }

    public CptIcdCodeService(LLMService llmService) {
        this.llmService = llmService;
    }

    /**
     * Analyzes {@code documentText} for {@code problem} and returns the matching CPT and ICD.
     *
     * @param problem      problem or disease to look for
     * @param documentText full document text
     * @return keys {@code cpt}, {@code cptDescription}, {@code icd}, {@code icdDescription};
     *         each value is {@code ""} when that item is not in the document for this problem
     */
    public Map<String, String> getCptAndIcd(String problem, String documentText) throws IOException {
        if (isBlank(problem) || isBlank(documentText)) {
            logger.info("CPT/ICD lookup skipped: problem or document text is empty");
            return emptyResult();
        }

        String raw = llmService.call(SYSTEM_PROMPT, userPrompt(problem.trim(), documentText));
        Map<String, String> result = fromModelText(raw, llmService);
        logger.info("CPT/ICD for problem '{}': cpt='{}', icd='{}'", problem.trim(), result.get(CPT), result.get(ICD));
        return result;
    }

    static Map<String, String> fromModelText(String raw, LLMService llmService) {
        Map<String, Object> parsed = llmService.parseToMap(raw);
        if (parsed.containsKey("raw") && !parsed.containsKey(CPT) && !parsed.containsKey(ICD)
                && !parsed.containsKey("cpt1") && !parsed.containsKey("ICD")) {
            logger.warn("CPT/ICD response was not JSON; returning empty codes");
            return emptyResult();
        }
        return normalize(parsed);
    }

    static Map<String, String> normalize(Map<String, Object> parsed) {
        String cpt = codeOrEmpty(firstText(parsed, "cpt", "cpt1", "CPT", "hcpcs", "hcpcs_cpt"), true);
        String icd = codeOrEmpty(firstText(parsed, "icd", "icd10", "ICD", "diagnosis", "dx"), false);
        String cptDescription = descriptionOrEmpty(
                firstText(parsed, "cptDescription", "cpt_description", "cptDesc"));
        String icdDescription = descriptionOrEmpty(
                firstText(parsed, "icdDescription", "icd_description", "icdDesc"));

        if (cpt.isEmpty()) {
            cptDescription = "";
        }
        if (icd.isEmpty()) {
            icdDescription = "";
        }

        Map<String, String> result = emptyResult();
        result.put(CPT, cpt);
        result.put(CPT_DESCRIPTION, cptDescription);
        result.put(ICD, icd);
        result.put(ICD_DESCRIPTION, icdDescription);
        return result;
    }

    static Map<String, String> emptyResult() {
        Map<String, String> result = new LinkedHashMap<>();
        result.put(CPT, "");
        result.put(CPT_DESCRIPTION, "");
        result.put(ICD, "");
        result.put(ICD_DESCRIPTION, "");
        return result;
    }

    private static String userPrompt(String problem, String documentText) {
        return "Problem/disease:\n"
                + problem
                + "\n\nFull document:\n"
                + documentText
                + "\n\nRead the full document and find the CPT (or HCPCS) procedure code and the "
                + "ICD-10-CM diagnosis code that the document assigns to the problem above.\n"
                + "Rules:\n"
                + "1. Use a code only when it is written in the document and it applies to this problem.\n"
                + "2. Ignore codes in the document that belong to a different problem.\n"
                + "3. If several codes apply to this problem, return the primary one for CPT and the primary one for ICD.\n"
                + "4. If the document does not contain a CPT for this problem, set cpt and cptDescription to \"\".\n"
                + "5. If the document does not contain an ICD for this problem, set icd and icdDescription to \"\".\n"
                + "6. Do not invent, guess, or look up a code that is not written in the document.\n"
                + "7. Copy the description from the document. If the document has the code but no description, use \"\".\n\n"
                + "Return only this JSON:\n"
                + "{\n"
                + "  \"cpt\": \"\",\n"
                + "  \"cptDescription\": \"\",\n"
                + "  \"icd\": \"\",\n"
                + "  \"icdDescription\": \"\"\n"
                + "}";
    }

    private static String firstText(Map<String, Object> parsed, String... keys) {
        if (parsed == null) {
            return "";
        }
        for (String key : keys) {
            Object value = parsed.get(key);
            if (value == null) {
                continue;
            }
            String text = String.valueOf(value).trim();
            if (!text.isEmpty() && !"null".equalsIgnoreCase(text)) {
                return text;
            }
        }
        return "";
    }

    private static String codeOrEmpty(String value, boolean cpt) {
        if (isPlaceholder(value)) {
            return "";
        }
        String upper = value.toUpperCase(Locale.ROOT).trim();
        Pattern pattern = cpt ? CPT_CODE : ICD_CODE;
        Matcher exact = pattern.matcher(upper);
        if (exact.matches()) {
            return upper;
        }
        Matcher found = pattern.matcher(upper);
        if (found.find()) {
            return found.group(1);
        }
        return "";
    }

    private static String descriptionOrEmpty(String value) {
        if (isPlaceholder(value)) {
            return "";
        }
        return value.trim();
    }

    private static boolean isPlaceholder(String value) {
        if (value == null) {
            return true;
        }
        return EMPTY_TOKENS.contains(value.trim().toLowerCase(Locale.ROOT));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
