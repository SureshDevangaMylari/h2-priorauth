package com.automation.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Image-to-JSON extraction using the self-hosted Qwen VL model.
 * All API requests go through {@link LLMService}.
 * All methods return Map<String, Object>.
 */
public class LLMServiceImageToJson2 {
    private static final Logger logger = LoggerFactory.getLogger(LLMServiceImageToJson2.class);
    private final LLMService llmService;

    private static final String SYSTEM_MESSAGE = "You are a document extraction assistant. Return ONLY valid JSON.";

    public LLMServiceImageToJson2(String apiUrl) {
        this.llmService = (apiUrl != null && !apiUrl.isEmpty()) ? new LLMService(apiUrl) : new LLMService();
    }

    public LLMServiceImageToJson2(LLMService llmService) {
        this.llmService = llmService;
    }

    public Map<String, Object> readImageSmartJson(String imagePath) {
        try {
            logger.info("Reading image: {}", imagePath);

            if (!Files.exists(Paths.get(imagePath))) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Image file not found: " + imagePath);
                error.put("content_type", "unknown");
                return error;
            }

            String prompt = buildSmartJsonPrompt();

Map<String, Object> response = llmService.callWithImageToMap(new File(imagePath), SYSTEM_MESSAGE, prompt, 8192, 0.1);

return response;

        } catch (Exception e) {
            logger.error("Error reading image smart JSON: {}", e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("content_type", "unknown");
            error.put("error", e.getMessage());
            return error;
        }
    }

    public Map<String, Object> readTextFromImage(String imagePath, boolean extractStructured, boolean includeCoordinates) {
        try {
            String prompt = extractStructured ? buildStructuredTextPrompt() : buildPlainTextPrompt();
            return llmService.callWithImageToMap(new File(imagePath), SYSTEM_MESSAGE, prompt, 4096, 0.1);
        } catch (Exception e) {
            logger.error("Error reading text from image: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    public Map<String, Object> readTextStructured(String imagePath) {
        return readTextFromImage(imagePath, true, true);
    }

    public Map<String, Object> findTextInImage(String searchText, String imagePath) {
        try {
            String prompt = buildFindTextPrompt(searchText);
            return llmService.callWithImageToMap(new File(imagePath), SYSTEM_MESSAGE, prompt, 2048, 0.1);
        } catch (Exception e) {
            logger.error("Error finding text in image: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    public Map<String, Object> extractTableData(String imagePath) {
        try {
            String prompt = buildTableExtractionPrompt();
            return llmService.callWithImageToMap(new File(imagePath), SYSTEM_MESSAGE, prompt, 4096, 0.1);
        } catch (Exception e) {
            logger.error("Error extracting table data: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    public Map<String, Object> readImageToJson(String imagePath) {
        Map<String, Object> result = new HashMap<>();

        if (!Files.exists(Paths.get(imagePath))) {
            result.put("error", "Image file not found: " + imagePath);
            return result;
        }

        try {
            Map<String, Object> textResult = readTextFromImage(imagePath, false, false);
            result.put("text", textResult);

            Map<String, Object> structured = readTextStructured(imagePath);
            result.put("text_elements", structured);

            Map<String, Object> tables = extractTableData(imagePath);
            result.put("tables", tables);

        } catch (Exception e) {
            result.put("error", e.getMessage());
        }

        return result;
    }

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
            String prompt = buildClaimsTablePrompt();
            return llmService.callWithImageToMap(new File(imagePath), SYSTEM_MESSAGE, prompt, 8192, 0.1);
        } catch (Exception e) {
            logger.error("Error extracting claims table: {}", e.getMessage());
            result.put("error", e.getMessage());
        }

        return result;
    }

    // ─── CODES SCREEN ─────────────────────────────────────────────────────────

    /**
     * Extracts all data from the medical Codes screen (the "Codes" tab).
     *
     * The screen has four sections:
     *   1. Diagnosis Data     – Code Set, DRG Version, Primary flag, code rows (Code + Description)
     *   2. Procedure Data     – rows with Code, Description, Date, Provider
     *   3. HCPCS/CPT Code Data– rows with Code, Description, Quantity, Date, Provider
     *   4. HCPCS/CPT Modifiers– rows with Modifier + Description
     *
     * Returns a properly structured JSON map.
     *
     * @param imagePath path to the screenshot of the Codes tab
     */
    public Map<String, Object> extractCodesData(String imagePath) {
        try {
            if (!Files.exists(Paths.get(imagePath))) {
                Map<String, Object> err = new HashMap<>();
                err.put("error", "Image not found: " + imagePath);
                return err;
            }
            String prompt = buildCodesScreenPrompt();
            Map<String, Object> result = llmService.callWithImageToMap(
                    new File(imagePath), SYSTEM_MESSAGE, prompt, 4096, 0.0);
            logger.info("extractCodesData completed for: {}", imagePath);
            return result;
        } catch (Exception e) {
            logger.error("extractCodesData error: {}", e.getMessage(), e);
            Map<String, Object> err = new HashMap<>();
            err.put("error", e.getMessage());
            return err;
        }
    }

    /**
     * Same as {@link #extractCodesData(String)} but also prints to console
     * and saves to {@code output.json}.
     */
    public Map<String, Object> extractCodesDataAndSave(String imagePath) {
        return extractCodesDataAndSave(imagePath, "output.json");
    }

    public Map<String, Object> extractCodesDataAndSave(String imagePath, String outputPath) {
        Map<String, Object> result = extractCodesData(imagePath);
        ObjectMapper pretty = new ObjectMapper();
        try {
            String json = pretty.writerWithDefaultPrettyPrinter().writeValueAsString(result);
            System.out.println("=".repeat(70));
            System.out.println("IMAGE  : " + imagePath);
            System.out.println("OUTPUT : " + outputPath);
            System.out.println("=".repeat(70));
            System.out.println(json);
            System.out.println("=".repeat(70));
            File outFile = new File(outputPath);
            if (outFile.getParentFile() != null) outFile.getParentFile().mkdirs();
            Files.writeString(outFile.toPath(), json);
            System.out.println("Saved  → " + outFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("Failed to save codes output: {}", e.getMessage(), e);
        }
        return result;
    }

    /** Focused, token-efficient prompt for the Codes tab screen. */
    private String buildCodesScreenPrompt() {
        return "This is a medical authorization Codes screen with four sections.\n"
             + "Extract every section and every row visible, even if cells are empty.\n\n"

             + "SECTION 1 — \"Diagnosis Data\" (top section):\n"
             + "Header row has: Code Set, DRG Version, Primary.\n"
             + "Below the header is a table with columns: Code | Description.\n\n"

             + "SECTION 2 — \"Procedure Data\" (second section):\n"
             + "Table columns: Code | Description | Date | Provider.\n\n"

             + "SECTION 3 — \"HCPCS/CPT Code Data\" (third section):\n"
             + "Table columns: Code | Description | Quantity | Date | Provider.\n\n"

             + "SECTION 4 — \"HCPCS/CPT Modifiers\" (fourth section):\n"
             + "Table columns: Modifier | Description.\n\n"

             + "Return ONLY this JSON (no markdown):\n"
             + "{\n"
             + "  \"diagnosis_data\": {\n"
             + "    \"code_set\": \"ICD10\",\n"
             + "    \"drg_version\": \"43\",\n"
             + "    \"primary\": \"Y\",\n"
             + "    \"codes\": [\n"
             + "      { \"code\": \"Z12.11\", \"description\": \"Encounter for screening for malignant neoplasm of colon\" }\n"
             + "    ]\n"
             + "  },\n"
             + "  \"procedure_data\": [\n"
             + "    { \"code\": \"\", \"description\": \"\", \"date\": \"\", \"provider\": \"\" }\n"
             + "  ],\n"
             + "  \"hcpcs_cpt_codes\": [\n"
             + "    { \"code\": \"45378\", \"description\": \"DIAGNOSTIC COLONOSCOPY\", \"quantity\": \"\", \"date\": \"\", \"provider\": \"\" }\n"
             + "  ],\n"
             + "  \"hcpcs_cpt_modifiers\": [\n"
             + "    { \"modifier\": \"\", \"description\": \"\" }\n"
             + "  ]\n"
             + "}\n\n"
             + "Rules:\n"
             + "- Extract EVERY non-empty row you see; skip rows where all cells are blank.\n"
             + "- If a section has no data, return an empty array [].\n"
             + "- For diagnosis_data, the header values (code_set, drg_version, primary) come from the coloured header row.\n"
             + "- Preserve exact codes (e.g. Z12.11, 45378) — do NOT alter digits or letters.\n"
             + "- Return ONLY valid JSON, nothing else.";
    }

    public static String buildSmartJsonPromptStatic() {
        return new LLMServiceImageToJson2((String) null).buildSmartJsonPrompt();
    }

    // ─── PROMPTS ──────────────────────────────────────────────────────────────

    String buildSmartJsonPrompt() {
        return "Analyze this image and extract all content in structured JSON format.\n"
                + "First, identify the content type:\n\n"
                + "1. TABLE - if the image contains a data table with rows and columns\n"
                + "2. FORM - if the image contains form fields, labels, and input areas\n"
                + "3. DOCUMENT - if the image contains structured document with sections\n"
                + "4. TEXT - if the image contains mostly plain text without structure (including notepad, text editor, plain text areas)\n"
                + "5. NOTEPAD - if the image shows a notepad, text editor, or simple text area with editable text content\n\n"
                + "Then, extract the content based on the identified type:\n\n"
                + "FOR NOTEPAD/TEXT EDITOR:\n\n"
                + "CRITICAL: If this image contains a NOTEPAD or TEXT EDITOR window, you MUST:\n"
                + "1. Identify the notepad/text editor area\n"
                + "2. Extract ALL text content from INSIDE the notepad/text editor area ONLY\n"
                + "3. Ignore UI elements outside the notepad\n"
                + "4. Focus on the actual text content within the editable text area\n\n"
                + "Return JSON:\n\n"
                + "{\n"
                + "    \"content_type\": \"text\",\n"
                + "    \"text\": \"EXACT text content from the notepad/text editor area ONLY.\",\n"
                + "    \"text_elements\": [\"line1\", \"line2\", \"line3\", ...],\n"
                + "    \"notepad_content\": \"complete text content from notepad area\",\n"
                + "    \"billing_notes\": \"if billing notes present, extract here\"\n"
                + "}\n\n"
                + "FOR TABLES:\n\n"
                + "Return JSON:\n\n"
                + "{\n"
                + "    \"content_type\": \"table\",\n"
                + "    \"headers\": [\"header1\", \"header2\", ...],\n"
                + "    \"rows\": [{\"header1\": \"value1\", \"header2\": \"value2\", ...}, ...],\n"
                + "    \"summary\": {\"any_summary_info\": \"value\"},\n"
                + "    \"billing_notes\": \"extract any billing notes if present\"\n"
                + "}\n\n"
                + "FOR FORMS:\n\n"
                + "Return JSON:\n\n"
                + "{\n"
                + "    \"content_type\": \"form\",\n"
                + "    \"fields\": [{\"label\": \"Field Label\", \"value\": \"Field Value\", \"type\": \"text/checkbox/select\"}, ...],\n"
                + "    \"text\": \"any additional text content\",\n"
                + "    \"billing_notes\": \"extract any billing notes if present\"\n"
                + "}\n\n"
                + "FOR DOCUMENTS:\n\n"
                + "Return JSON with section names as direct top-level keys in camelCase.\n\n"
                + "FOR PLAIN TEXT:\n\n"
                + "Return JSON:\n\n"
                + "{\n"
                + "    \"content_type\": \"text\",\n"
                + "    \"text\": \"ALL extracted text from the image\",\n"
                + "    \"text_elements\": [\"line1\", \"line2\", ...],\n"
                + "    \"billing_notes\": \"extract any billing notes if present\"\n"
                + "}\n\n"
                + "Rules:\n"
                + "- Accurately identify the content type\n"
                + "- Extract ALL visible data\n"
                + "- Character accuracy is CRITICAL\n"
                + "- ALWAYS include billing_notes field\n"
                + "- Return clean, valid JSON only\n\n"
                + "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildPlainTextPrompt() {
        return "Extract all visible text from this image.\n"
                + "Return ONLY the extracted text, no explanations, no markdown formatting.";
    }

    private String buildStructuredTextPrompt() {
        return "Extract all visible text from this image and return as structured JSON.\n"
                + "Return a JSON array: [{\"text\": \"...\", \"x\": 0, \"y\": 0, \"width\": 0, \"height\": 0, \"confidence\": 1.0}]\n"
                + "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildFindTextPrompt(String searchText) {
        return String.format(
                "Find the text \"%s\" in this image and return its location.\n"
                + "Return JSON array: [{\"text\": \"...\", \"x\": 0, \"y\": 0, \"width\": 0, \"height\": 0, \"confidence\": 1.0, \"context\": \"...\"}]\n"
                + "If text not found, return []. Return ONLY valid JSON.", searchText);
    }

    private String buildTableExtractionPrompt() {
        return "Extract all data from tables in this image.\n"
                + "Return: {\"tables\": [{\"headers\": [\"h1\",...], \"rows\": [[\"c1\",...], ...]}]}\n"
                + "Return ONLY valid JSON, no markdown, no explanations.";
    }

    private String buildClaimsTablePrompt() {
        return "Extract all data from this claims table image.\n"
                + "Return: {\"headers\": [...], \"claims\": [{\"claim_number\": \"...\", \"service_date\": \"...\", ...}], \"summary\": {...}}\n"
                + "Return ONLY valid JSON, no markdown formatting, no explanations.";
    }

    // ─── EDIT AUTH PATIENT HEADER ─────────────────────────────────────────────

    /**
     * Extracts the patient demographic and appointment info shown in the
     * top header banner of the Edit Authorization screen.
     *
     * Captured fields: patient_name, gender, age, dob, appointment_date,
     * insurance, auth_type, status, wh_number, w_number, effective_date.
     *
     * @param imagePath path to the editAuth screenshot
     */
    public Map<String, Object> extractEditAuthData(String imagePath) {
        try {
            if (!Files.exists(Paths.get(imagePath))) {
                Map<String, Object> err = new HashMap<>();
                err.put("error", "Image not found: " + imagePath);
                return err;
            }
            String prompt = buildEditAuthPrompt();
            Map<String, Object> result = llmService.callWithImageToMap(
                    new File(imagePath), SYSTEM_MESSAGE, prompt, 2048, 0.0);
            logger.info("extractEditAuthData completed for: {}", imagePath);
            return result;
        } catch (Exception e) {
            logger.error("extractEditAuthData error: {}", e.getMessage(), e);
            Map<String, Object> err = new HashMap<>();
            err.put("error", e.getMessage());
            return err;
        }
    }

    /**
     * Same as {@link #extractEditAuthData(String)} but also prints JSON to
     * console and saves to {@code output.json}.
     */
    public Map<String, Object> extractEditAuthDataAndSave(String imagePath) {
        return extractEditAuthDataAndSave(imagePath, "output.json");
    }

    public Map<String, Object> extractEditAuthDataAndSave(String imagePath, String outputPath) {
        Map<String, Object> result = extractEditAuthData(imagePath);
        ObjectMapper pretty = new ObjectMapper();
        try {
            String json = pretty.writerWithDefaultPrettyPrinter().writeValueAsString(result);
            System.out.println("=".repeat(70));
            System.out.println("IMAGE  : " + imagePath);
            System.out.println("OUTPUT : " + outputPath);
            System.out.println("=".repeat(70));
            System.out.println(json);
            System.out.println("=".repeat(70));
            File outFile = new File(outputPath);
            if (outFile.getParentFile() != null) outFile.getParentFile().mkdirs();
            Files.writeString(outFile.toPath(), json);
            System.out.println("Saved  → " + outFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("Failed to save editAuth output: {}", e.getMessage(), e);
        }
        return result;
    }

    /**
     * Focused, token-efficient prompt for the Edit Authorization header banner.
     *
     * The banner is a single coloured strip (typically dark blue/grey) at the
     * top of the screen and contains, from left to right:
     *   • Patient name   (LAST,FIRST M format — first line, bold)
     *   • Age  Gender    (e.g. "42 M" — second line, below name)
     *   • DOB            (MM/DD/YYYY — same second line, after age/gender)
     *   • Appointment date/time  (e.g. "05/29/26 13:00 -")
     *   • Insurance name (e.g. "AMERIHEALTH CARITAS")
     *   • Auth/service type (e.g. "Outpatient Surgical Services")
     *   • Status         (e.g. "Pending")
     *   • WH number      (e.g. "WH0008454100")
     *   • W  number      (e.g. "W020011241")
     *   • Effective date (e.g. "Effective: 05/04/26")
     */
    private String buildEditAuthPrompt() {
        return "This is a medical authorization Edit screen.\n"
             + "The TOP HEADER BANNER (coloured strip) contains patient demographics and auth details.\n\n"
             + "Extract the following fields EXACTLY as they appear in the IMAGE:\n"
             + "  1. patient_name  — full name in LAST,FIRST format\n"
             + "  2. gender        — single letter: M or F\n"
             + "  3. age           — numeric age\n"
             + "  4. dob           — date of birth MM/DD/YYYY\n"
             + "  5. appointment_date — date and time shown after the patient block\n"
             + "  6. insurance     — insurance / payer name\n"
             + "  7. auth_type     — authorization or service type\n"
             + "  8. status        — authorization status\n"
             + "  9. wh_number     — number starting with WH\n"
             + " 10. w_number      — number starting with W but NOT WH\n"
             + " 11. effective_date — date after the label \"Effective:\"\n\n"
             + "Return ONLY this JSON structure with values read FROM THE IMAGE (no markdown, no extra keys):\n"
             + "{\n"
             + "  \"patient_name\": \"<value from image>\",\n"
             + "  \"gender\": \"<value from image>\",\n"
             + "  \"age\": \"<value from image>\",\n"
             + "  \"dob\": \"<value from image>\",\n"
             + "  \"appointment_date\": \"<value from image>\",\n"
             + "  \"insurance\": \"<value from image>\",\n"
             + "  \"auth_type\": \"<value from image>\",\n"
             + "  \"status\": \"<value from image>\",\n"
             + "  \"wh_number\": \"<value from image>\",\n"
             + "  \"w_number\": \"<value from image>\",\n"
             + "  \"effective_date\": \"<value from image>\"\n"
             + "}\n\n"
             + "Rules:\n"
             + "- Read values FROM THE IMAGE ONLY — do NOT invent or use example values.\n"
             + "- Copy values EXACTLY — preserve capitalisation, slashes, spaces.\n"
             + "- If a field is not visible in the image, set its value to \"\".\n"
             + "- Return ONLY valid JSON, nothing else.";
    }

    // ─── PROVIDER INFO LOOKUP ─────────────────────────────────────────────────

    /**
     * Extracts all provider details shown in the MIS Provider Lookup dialog.
     *
     * Captured fields: name, mnemonic, type, on_staff, address, city, state,
     * zip, phone, fax, full_name_with_credentials, admit_priv, provider_group,
     * npi_number, specialty, pager, ordering_physician.
     *
     * @param imagePath path to the providerInfo screenshot
     */
    public Map<String, Object> extractProviderInfo(String imagePath) {
        try {
            if (!Files.exists(Paths.get(imagePath))) {
                Map<String, Object> err = new HashMap<>();
                err.put("error", "Image not found: " + imagePath);
                return err;
            }
            String prompt = buildProviderInfoPrompt();
            Map<String, Object> result = llmService.callWithImageToMap(
                    new File(imagePath), SYSTEM_MESSAGE, prompt, 2048, 0.0);
            logger.info("extractProviderInfo completed for: {}", imagePath);
            return result;
        } catch (Exception e) {
            logger.error("extractProviderInfo error: {}", e.getMessage(), e);
            Map<String, Object> err = new HashMap<>();
            err.put("error", e.getMessage());
            return err;
        }
    }

    /**
     * Same as {@link #extractProviderInfo(String)} but also prints JSON to
     * console and saves to {@code output.json}.
     */
    public Map<String, Object> extractProviderInfoAndSave(String imagePath) {
        return extractProviderInfoAndSave(imagePath, "output.json");
    }

    public Map<String, Object> extractProviderInfoAndSave(String imagePath, String outputPath) {
        Map<String, Object> result = extractProviderInfo(imagePath);
        ObjectMapper pretty = new ObjectMapper();
        try {
            String json = pretty.writerWithDefaultPrettyPrinter().writeValueAsString(result);
            System.out.println("=".repeat(70));
            System.out.println("IMAGE  : " + imagePath);
            System.out.println("OUTPUT : " + outputPath);
            System.out.println("=".repeat(70));
            System.out.println(json);
            System.out.println("=".repeat(70));
            File outFile = new File(outputPath);
            if (outFile.getParentFile() != null) outFile.getParentFile().mkdirs();
            Files.writeString(outFile.toPath(), json);
            System.out.println("Saved  → " + outFile.getAbsolutePath());
        } catch (IOException e) {
            logger.error("Failed to save providerInfo output: {}", e.getMessage(), e);
        }
        return result;
    }

    /**
     * Focused, token-efficient prompt for the MIS Provider Lookup dialog.
     *
     * The dialog has three visual areas:
     *   1. Result table row  — Name, Mnemonic, Type, Service, On Staff
     *   2. Address block     — Address lines, City/State/Zip, Phone/FAX,
     *                          Full Name with Credentials
     *   3. Detail fields     — Admit Priv, On Staff, Provider Group,
     *                          Allow Scribe Documentation,
     *                          NPI Number, Specialty, Pager, Ordering Physician
     */
    private String buildProviderInfoPrompt() {
        return "This is a MIS Provider Lookup dialog showing provider details.\n"
             + "Extract EVERY labelled field visible in the dialog FROM THE IMAGE.\n\n"
             + "AREA 1 — result table row (highlighted row):\n"
             + "  name, mnemonic, type, service, on_staff_table\n\n"
             + "AREA 2 — address block (white box in the middle):\n"
             + "  address_line — combine all address lines into one string,\n"
             + "  city, state, zip,\n"
             + "  phone, fax,\n"
             + "  full_name_with_credentials\n\n"
             + "AREA 3 — detail fields (two-column grid at the bottom):\n"
             + "  admit_priv, on_staff, provider_group,\n"
             + "  allow_scribe_documentation,\n"
             + "  npi_number, specialty, pager, ordering_physician\n\n"
             + "Return ONLY this JSON structure with values read FROM THE IMAGE (no markdown, no extra keys):\n"
             + "{\n"
             + "  \"name\": \"<value from image>\",\n"
             + "  \"mnemonic\": \"<value from image>\",\n"
             + "  \"type\": \"<value from image>\",\n"
             + "  \"service\": \"<value from image>\",\n"
             + "  \"on_staff_table\": \"<value from image>\",\n"
             + "  \"address_line\": \"<value from image>\",\n"
             + "  \"city\": \"<value from image>\",\n"
             + "  \"state\": \"<value from image>\",\n"
             + "  \"zip\": \"<value from image>\",\n"
             + "  \"phone\": \"<value from image>\",\n"
             + "  \"fax\": \"<value from image>\",\n"
             + "  \"full_name_with_credentials\": \"<value from image>\",\n"
             + "  \"admit_priv\": \"<value from image>\",\n"
             + "  \"on_staff\": \"<value from image>\",\n"
             + "  \"provider_group\": \"<value from image>\",\n"
             + "  \"allow_scribe_documentation\": \"<value from image>\",\n"
             + "  \"npi_number\": \"<value from image>\",\n"
             + "  \"specialty\": \"<value from image>\",\n"
             + "  \"pager\": \"<value from image>\",\n"
             + "  \"ordering_physician\": \"<value from image>\"\n"
             + "}\n\n"
             + "Rules:\n"
             + "- Read values FROM THE IMAGE ONLY — do NOT invent or use example values.\n"
             + "- Copy values EXACTLY — preserve capitalisation, punctuation, spaces.\n"
             + "- If a field is blank or not visible in the image, set its value to \"\".\n"
             + "- Return ONLY valid JSON, nothing else.";
    }

    // ─── STATIC HELPERS ───────────────────────────────────────────────────────

    public static Map<String, Object> readImageTextJson(String imagePath, String apiUrl) {
        try {
            LLMServiceImageToJson2 reader = new LLMServiceImageToJson2(apiUrl);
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
            LLMServiceImageToJson2 reader = new LLMServiceImageToJson2(apiUrl);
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
            LLMServiceImageToJson2 reader = new LLMServiceImageToJson2(apiUrl);
            return reader.readImageSmartJson(imagePath);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("content_type", "unknown");
            error.put("error", e.getMessage());
            return error;
        }
    }

    // ─── PRINT + SAVE ─────────────────────────────────────────────────────────

    /**
     * Read the image, print the JSON response to the console, and save it to
     * {@code output.json} in the current working directory.
     *
     * @param imagePath path to the image file
     * @return the extracted JSON as a Map
     */
    public Map<String, Object> readAndSave(String imagePath) {
        return readAndSave(imagePath, "output.json");
    }

    /**
     * Read the image, print the JSON response to the console, and save it to
     * the specified output file path.
     *
     * @param imagePath  path to the image file
     * @param outputPath path for the output JSON file (e.g. "output.json")
     * @return the extracted JSON as a Map
     */
    public Map<String, Object> readAndSave(String imagePath, String outputPath) {
        Map<String, Object> result = readImageSmartJson(imagePath);

        ObjectMapper pretty = new ObjectMapper();
        try {
            String json = pretty.writerWithDefaultPrettyPrinter().writeValueAsString(result);

            // ── print to console ──────────────────────────────────────────────
            System.out.println("=".repeat(70));
            System.out.println("IMAGE  : " + imagePath);
            System.out.println("OUTPUT : " + outputPath);
            System.out.println("=".repeat(70));
            System.out.println(json);
            System.out.println("=".repeat(70));

            // ── save to file ──────────────────────────────────────────────────
            File outFile = new File(outputPath);
            if (outFile.getParentFile() != null) {
                outFile.getParentFile().mkdirs();
            }
            Files.writeString(outFile.toPath(), json);
            System.out.println("Saved  → " + outFile.getAbsolutePath());

        } catch (IOException e) {
            logger.error("Failed to save output JSON: {}", e.getMessage(), e);
        }

        return result;
    }

    // ─── MAIN ─────────────────────────────────────────────────────────────────

    /**
     * Quick runner.
     *
     * With no arguments:  reads screenshots/codes.png using the Codes-specific extractor.
     * First argument:     image path
     * Second argument:    "codes"    → extractCodesData prompt
     *                     "editauth"    → extractEditAuthData prompt (patient header banner)
     *                     "providerinfo"→ extractProviderInfo prompt (MIS Provider Lookup)
     *                     anything else → generic readImageSmartJson prompt
     * Third argument:     output file path (defaults to output.json)
     *
     * Examples:
     *   java LLMServiceImageToJson
     *   java LLMServiceImageToJson screenshots/codes.png codes
     *   java LLMServiceImageToJson screenshots/editAuth.png editauth output.json
     *   java LLMServiceImageToJson screenshots/providerInfo.png providerinfo output.json
     *   java LLMServiceImageToJson screenshots/details.png smart output.json
     */
    public static void main(String[] args) {
        String imagePath  = args.length > 0 ? args[0] : "screenshots/codes.png";
        String mode       = args.length > 1 ? args[1] : "codes";
        String outputPath = args.length > 2 ? args[2] : "output.json";

        System.out.println("LLMServiceImageToJson");
        System.out.println("Image  : " + imagePath);
        System.out.println("Mode   : " + mode);
        System.out.println("Output : " + outputPath);

        LLMServiceImageToJson2 service = new LLMServiceImageToJson2((String) null);

        if ("codes".equalsIgnoreCase(mode)) {
            service.extractCodesDataAndSave(imagePath, outputPath);
        } else if ("editauth".equalsIgnoreCase(mode)) {
            service.extractEditAuthDataAndSave(imagePath, outputPath);
        } else if ("providerinfo".equalsIgnoreCase(mode)) {
            service.extractProviderInfoAndSave(imagePath, outputPath);
        } else {
            service.readAndSave(imagePath, outputPath);
        }
    }
}
