package com.WL.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * Simple runnable main that sends an image to the self-hosted LLM and prints
 * JSON output.
 *
 * Usage: java com.WL.util.ImageToJsonMain [imagePath] [prompt] [apiUrl]
 *
 * Defaults: imagePath = screenshots/testDemo.png prompt = give like json format
 * {state:capital apiUrl = http://10.1.242.250:8000/v1/chat/completions
 */
public class ImageToJsonMain {
    public static void main(String[] args) {
	String imagePath = args.length > 0 ? args[0] : "screenshots/details.png";
	String prompt = "Carefully read every visible label and its corresponding value from this image form/screen. " +
			"Pay special attention to numbers and digits — read each digit carefully, do NOT guess or round. " +
			"Return ONLY a single flat JSON object where each key is a field label and each value is the exact field value as shown on screen. " +
			"Rules: " +
			"1. Read all digits carefully character by character (e.g. 91917455 not 91917555). " +
			"2. If a field has no visible value, use empty string. " +
			"3. Do NOT repeat any field key. " +
			"4. Do NOT include tables, arrays, nested objects or markdown. " +
			"5. Return ONLY the JSON object, nothing else. " +
			"Example output: {\"Patient Name\": \"Tangaro,Randy\", \"Pat Policy Number\": \"1133233\", \"Status\": \"Pending\"}";
	String apiUrl = args.length > 2 ? args[2] : "http://10.1.242.250:8000/v1/chat/completions";

        SelfHostedAIService client = new SelfHostedAIService(apiUrl);
        try {
            System.out.println("Sending image: " + imagePath);
            String systemMsg = "You are a form-data extraction assistant. Extract every label-value pair visible in the image and return them as a single flat JSON object. Each key is a label, each value is the text value. Do NOT repeat fields. Do NOT output image bytes or data URLs. Return ONLY the JSON object with no markdown, no explanation.";
            String raw = client.sendImageWithPrompt(new File(imagePath), systemMsg, prompt, 0.0, 4096, 0.9);

            ObjectMapper mapper = new ObjectMapper();

            // Extract choices[0].message.content from the OpenAI-compatible response
            String content = raw;
            try {
                JsonNode root = mapper.readTree(raw);
                JsonNode choices = root.path("choices");
                if (choices.isArray() && choices.size() > 0) {
                    content = choices.get(0).path("message").path("content").asText();
                    System.out.println("finish_reason: " + choices.get(0).path("finish_reason").asText());
                }
            } catch (Exception ignored) {}

            // Strip markdown code fences if present
            String cleaned = content == null ? "" : content.trim();
            if (cleaned.startsWith("```")) {
                int end = cleaned.lastIndexOf("```");
                if (end > 3) {
                    int firstNl = cleaned.indexOf("\n");
                    if (firstNl > 0) cleaned = cleaned.substring(firstNl + 1, end);
                }
            }

            System.out.println("\n=== Extracted Content ===");
            System.out.println(cleaned);

            System.out.println("\n=== Parsed Map<String, Object> ===");
            try {
                Map<String, Object> resultMap = mapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
                System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(resultMap));
            } catch (Exception e) {
                // JSON may be truncated — try to repair by trimming after the last complete key:value pair
                System.err.println("JSON truncated, attempting repair...");
                try {
                    String repaired = repairTruncatedJson(cleaned);
                    Map<String, Object> resultMap = mapper.readValue(repaired, new TypeReference<Map<String, Object>>() {});
                    System.out.println("(repaired) " + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(resultMap));
                } catch (Exception e2) {
                    System.err.println("Unable to parse even after repair: " + e2.getMessage());
                    System.err.println("Raw cleaned content:\n" + cleaned);
                }
            }
        } catch (IOException e) {
            System.err.println("Error calling self-hosted service: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Attempts to repair a truncated JSON object by finding the last complete
     * key:value pair (ending with a quote before a comma or closing brace) and
     * closing the object.
     */
    private static String repairTruncatedJson(String json) {
        if (json == null || json.isEmpty()) return "{}";
        String s = json.trim();
        if (!s.startsWith("{")) return "{}";
        // Find the last occurrence of ': "...' value ending with a closing quote
        // Walk backwards to find last complete entry
        int lastComma = s.lastIndexOf(",");
        if (lastComma > 0) {
            // Trim everything after the last comma and close the object
            s = s.substring(0, lastComma) + "}";
        } else if (!s.endsWith("}")) {
            s = s + "}";
        }
        return s;
    }
}
