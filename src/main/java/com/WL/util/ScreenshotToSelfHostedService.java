package com.WL.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Service that reads images with a self-hosted LLM endpoint and returns JSON/text.
 * Mirrors functionality of ScreenshotToClaudeService but uses SelfHostedAIService.
 */
public class ScreenshotToSelfHostedService {

    private final SelfHostedAIService client;
    private final ObjectMapper mapper = new ObjectMapper();
    private String outputTextDirectory = "screenshot_readings";

    public ScreenshotToSelfHostedService(String apiUrl) {
        this.client = new SelfHostedAIService(apiUrl);
        createTextOutputDirectory();
    }

    public ScreenshotToSelfHostedService(SelfHostedAIService client) {
        this.client = client;
        createTextOutputDirectory();
    }

    public void setTextOutputDirectory(String dir) {
        this.outputTextDirectory = dir;
        createTextOutputDirectory();
    }

    private void createTextOutputDirectory() {
        File dir = new File(outputTextDirectory);
        if (!dir.exists()) dir.mkdirs();
    }

    public String readImageAsJson(String imagePath, String prompt) throws IOException {
        File image = new File(imagePath);
        String raw = null;
        try {
            raw = client.sendImageWithPrompt(image, "Please return ONLY JSON.", prompt, 0.0, 1024, 0.9);
            String cleaned = extractJsonFromResponse(raw);
            // Quick heuristic: if model just echoed base64 or returned data uri, treat as failed.
            if (cleaned == null || cleaned.isEmpty() || cleaned.contains("data:image") || cleaned.length() < 20) {
                throw new IOException("Model response looks like an echo or is empty");
            }
            saveResponseToFile(imagePath, cleaned);
            return cleaned;
        } catch (IOException e) {
            // Fallback: perform local OCR and send extracted text to the model (text-only).
            String ocrText = com.WL.core.SikuliService.doOCRForFile(image);
            if (ocrText == null || ocrText.trim().isEmpty()) {
                throw new IOException("Image processing failed and OCR produced no text. Last error: " + e.getMessage(), e);
            }
            // Build a prompt that asks the model to parse the OCR text into JSON matching our schema.
            String textOnlyPrompt = "The following is the plain extracted text from an image. Extract structured information and return ONLY valid JSON with keys: metadata, full_text, tables, forms, lists, counts, ui_elements, entities, visual_layout, notes. " +
                    "metadata should include image_width (unknown), image_height (unknown), source (null), extraction_time (now). " +
                    "Text: " + ocrText;
            String response = client.sendChat("You are a JSON extractor. Return ONLY valid JSON.", textOnlyPrompt, 0.0, 1024, 0.9);
            String cleaned = extractJsonFromResponse(response);
            saveResponseToFile(imagePath, cleaned);
            return cleaned;
        }
    }

    public JsonNode readImageAsJsonNode(String imagePath, String prompt) throws IOException {
        String json = readImageAsJson(imagePath, prompt);
        try {
            return mapper.readTree(json);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON response: " + e.getMessage() + "\nRaw: " + json, e);
        }
    }

    public Map<String, Object> readImageAsMap(String imagePath, String prompt) throws IOException {
        String json = readImageAsJson(imagePath, prompt);
        try {
            TypeReference<Map<String, Object>> typeRef = new TypeReference<>() {};
            return mapper.readValue(json, typeRef);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON to Map: " + e.getMessage() + "\nRaw: " + json, e);
        }
    }

    public TableData readImageAsTableData(String imagePath, String prompt) throws IOException {
        String json = readImageAsJson(imagePath, prompt);
        try {
            return mapper.readValue(json, TableData.class);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON to TableData: " + e.getMessage() + "\nRaw: " + json, e);
        }
    }

    public List<Map<String, String>> readTableRowsAsList(String imagePath, String prompt) throws IOException {
        Map<String, Object> map = readImageAsMap(imagePath, prompt);
        @SuppressWarnings("unchecked")
        Map<String, Object> table = (Map<String, Object>) map.get("table");
        if (table == null) throw new IOException("Table data not found in response");
        @SuppressWarnings("unchecked")
        List<Map<String, String>> rows = (List<Map<String, String>>) table.get("rows");
        if (rows == null) throw new IOException("Table rows not found in response");
        return rows;
    }

    public List<String> readTableHeadersAsList(String imagePath, String prompt) throws IOException {
        Map<String, Object> map = readImageAsMap(imagePath, prompt);
        @SuppressWarnings("unchecked")
        Map<String, Object> table = (Map<String, Object>) map.get("table");
        if (table == null) throw new IOException("Table data not found in response");
        @SuppressWarnings("unchecked")
        List<String> headers = (List<String>) table.get("headers");
        if (headers == null) throw new IOException("Table headers not found in response");
        return headers;
    }

    public Map<String, Object> readTableFooterAsMap(String imagePath, String prompt) throws IOException {
        Map<String, Object> map = readImageAsMap(imagePath, prompt);
        @SuppressWarnings("unchecked")
        Map<String, Object> footer = (Map<String, Object>) map.get("footer");
        if (footer == null) throw new IOException("Footer data not found in response");
        return footer;
    }

    public Map<String, Object> readTableMetadataAsMap(String imagePath, String prompt) throws IOException {
        Map<String, Object> map = readImageAsMap(imagePath, prompt);
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) map.get("metadata");
        if (metadata == null) throw new IOException("Metadata not found in response");
        return metadata;
    }

    private String extractJsonFromResponse(String response) {
        if (response == null) return null;
        String s = response.trim();
        if (s.startsWith("```")) {
            int end = s.lastIndexOf("```");
            if (end > 3) {
                // skip opening fence line
                int firstNewline = s.indexOf("\n");
                if (firstNewline > 0) {
                    s = s.substring(firstNewline + 1, end);
                } else {
                    s = s.substring(3, end);
                }
            }
        }
        return s.trim();
    }

    private String saveResponseToFile(String imagePath, String response) throws IOException {
        String imageFileName = new File(imagePath).getName();
        String baseName;
        int lastDot = imageFileName.lastIndexOf('.');
        if (lastDot > 0) baseName = imageFileName.substring(0, lastDot);
        else baseName = imageFileName;
        String textFileName = baseName + "_reading.txt";
        String textFilePath = outputTextDirectory + "/" + textFileName;
        try (PrintWriter writer = new PrintWriter(new FileWriter(textFilePath))) {
            writer.println("Image: " + imagePath);
            writer.println("Timestamp: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            writer.println("=".repeat(80));
            writer.println();
            writer.println(response == null ? "" : response);
        }
        return textFilePath;
    }
}

