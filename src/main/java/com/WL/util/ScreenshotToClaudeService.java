package com.WL.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Service that reads images with Claude AI and saves the response to text files.
 * Accepts image path and prompt - does not take screenshots.
 */
public class ScreenshotToClaudeService {
    
    private ClaudeAIService claudeAIService;
    private String outputTextDirectory;
    private static final String DEFAULT_TEXT_OUTPUT_DIR = "screenshot_readings";
    
    /**
     * Constructor that initializes Claude AI service.
     * Reads ANTHROPIC_API_KEY from .env file or environment variable.
     */
    public ScreenshotToClaudeService() {
        this.claudeAIService = new ClaudeAIService();
        this.outputTextDirectory = DEFAULT_TEXT_OUTPUT_DIR;
        createTextOutputDirectory();
    }
    
    /**
     * Constructor that accepts API key directly.
     * 
     * @param apiKey The Anthropic API key
     */
    public ScreenshotToClaudeService(String apiKey) {
        this.claudeAIService = new ClaudeAIService(apiKey);
        this.outputTextDirectory = DEFAULT_TEXT_OUTPUT_DIR;
        createTextOutputDirectory();
    }
    
    /**
     * Constructor with API key and custom text output directory.
     * 
     * @param apiKey The Anthropic API key
     * @param textOutputDir Directory for text output files
     */
    public ScreenshotToClaudeService(String apiKey, String textOutputDir) {
        this.claudeAIService = new ClaudeAIService(apiKey);
        this.outputTextDirectory = textOutputDir;
        createTextOutputDirectory();
    }
    
    /**
     * Reads an image file with Claude AI using the provided prompt.
     * 
     * @param imagePath Path to the image file
     * @param prompt The prompt to send to Claude AI about the image
     * @return The text response from Claude AI
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public String readImage(String imagePath, String prompt) throws IOException {
        // Read image with Claude AI
        String response = claudeAIService.readImage(imagePath, prompt);
        
        // Save response to text file
        String textFilePath = saveResponseToFile(imagePath, response);
        
        System.out.println("Image processed: " + imagePath);
        System.out.println("Claude AI response saved: " + textFilePath);
        
        return response;
    }
    
    /**
     * Reads an image file with Claude AI using default text extraction prompt.
     * 
     * @param imagePath Path to the image file
     * @return The text response from Claude AI
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public String readImageText(String imagePath) throws IOException {
        String prompt = "Please read all text and structured data from this image. " +
                       "Extract any visible text, numbers, labels, and organize the information clearly. " +
                       "If there are forms, tables, or structured data, present them in a well-organized format.";
        return readImage(imagePath, prompt);
    }
    
    /**
     * Reads an image file with Claude AI and returns JSON structured output.
     * 
     * @param imagePath Path to the image file
     * @param prompt The prompt to send to Claude AI (should request JSON format)
     * @return The JSON response from Claude AI as a string
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public String readImageAsJson(String imagePath, String prompt) throws IOException {
        String jsonPrompt = prompt + " Please return the response as JSON format.";
        String response = claudeAIService.readImage(imagePath, jsonPrompt);
        
        // Save response to text file
        String textFilePath = saveResponseToFile(imagePath, response);
        
        System.out.println("Image processed: " + imagePath);
        System.out.println("Claude AI JSON response saved: " + textFilePath);
        
        return response;
    }
    
    /**
     * Reads an image file with Claude AI and returns JSON structured output using default prompt.
     * 
     * @param imagePath Path to the image file
     * @return The JSON response from Claude AI as a string
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public String readImageTextAsJson(String imagePath) throws IOException {
        String prompt = "Please read all text and structured data from this image and return it as JSON. " +
                       "Extract any visible text, numbers, labels, and organize the information in a JSON structure. " +
                       "If there are forms, tables, or structured data, represent them as JSON objects or arrays.";
        return readImageAsJson(imagePath, prompt);
    }
    
    /**
     * Reads table data from an image and returns it as structured JSON.
     * Specifically designed for extracting tabular data like claims tables, data grids, etc.
     * 
     * @param imagePath Path to the image file containing the table
     * @return The JSON response containing table data as a string
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public String readTableDataAsJson(String imagePath) throws IOException {
        String prompt = "Extract all table data from this image and return it as a well-structured JSON object. " +
                       "The JSON should have the following structure:\n" +
                       "{\n" +
                       "  \"table\": {\n" +
                       "    \"headers\": [\"column1\", \"column2\", ...],\n" +
                       "    \"rows\": [\n" +
                       "      {\"column1\": \"value1\", \"column2\": \"value2\", ...},\n" +
                       "      ...\n" +
                       "    ]\n" +
                       "  },\n" +
                       "  \"footer\": {\n" +
                       "    \"summary\": {...},\n" +
                       "    \"pagination\": {...}\n" +
                       "  },\n" +
                       "  \"metadata\": {\n" +
                       "    \"totalRows\": number,\n" +
                       "    \"currentPage\": number,\n" +
                       "    \"totalPages\": number\n" +
                       "  }\n" +
                       "}\n" +
                       "Extract all column headers exactly as they appear. " +
                       "For each row, extract all cell values and map them to their corresponding column headers. " +
                       "Include any footer information like totals, summaries, or pagination details. " +
                       "Preserve all numerical values, dates, and text exactly as shown. " +
                       "If there are clickable links or special indicators, note them in the data. " +
                       "Return ONLY valid JSON, no additional text or explanation, no markdown code blocks.";
        
        String response = claudeAIService.readImage(imagePath, prompt);
        
        // Extract JSON from markdown code blocks if present
        response = extractJsonFromResponse(response);
        
        // Save response to text file
        String textFilePath = saveResponseToFile(imagePath, response);
        
        System.out.println("Image processed: " + imagePath);
        System.out.println("Table data JSON saved: " + textFilePath);
        
        return response;
    }
    
    /**
     * Extracts JSON from response, removing markdown code blocks if present.
     * 
     * @param response The raw response from Claude AI
     * @return Clean JSON string
     */
    private String extractJsonFromResponse(String response) {
        if (response == null || response.trim().isEmpty()) {
            return response;
        }
        
        String cleaned = response.trim();
        
        // Remove markdown code blocks (```json ... ``` or ``` ... ```)
        if (cleaned.startsWith("```")) {
            int startIndex = cleaned.indexOf("```");
            if (startIndex >= 0) {
                // Find the end of the opening code block
                int newlineAfterStart = cleaned.indexOf("\n", startIndex);
                if (newlineAfterStart > 0) {
                    cleaned = cleaned.substring(newlineAfterStart + 1);
                } else {
                    cleaned = cleaned.substring(startIndex + 3);
                }
            }
            
            // Remove closing code block
            int endIndex = cleaned.lastIndexOf("```");
            if (endIndex > 0) {
                cleaned = cleaned.substring(0, endIndex);
            }
        }
        
        return cleaned.trim();
    }
    
    /**
     * Reads table data from an image and returns it as a JsonNode for easier parsing.
     * 
     * @param imagePath Path to the image file containing the table
     * @return JsonNode containing the structured table data
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public JsonNode readTableDataAsJsonNode(String imagePath) throws IOException {
        String jsonResponse = readTableDataAsJson(imagePath);
        jsonResponse = extractJsonFromResponse(jsonResponse);
        try {
            return claudeAIService.getObjectMapper().readTree(jsonResponse);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON response: " + e.getMessage(), e);
        }
    }
    
    /**
     * Reads table data from an image and returns it as a Map for easy code manipulation.
     * Returns the entire JSON structure as a Map&lt;String, Object&gt;.
     * 
     * @param imagePath Path to the image file containing the table
     * @return Map containing the structured table data
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public Map<String, Object> readTableDataAsMap(String imagePath) throws IOException {
        String jsonResponse = readTableDataAsJson(imagePath);
        jsonResponse = extractJsonFromResponse(jsonResponse);
        try {
            ObjectMapper mapper = claudeAIService.getObjectMapper();
            TypeReference<Map<String, Object>> typeRef = new TypeReference<Map<String, Object>>() {};
            return mapper.readValue(jsonResponse, typeRef);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON response to Map: " + e.getMessage(), e);
        }
    }
    
    /**
     * Reads table data and returns only the table rows as a List of Maps.
     * Each Map represents a row with column names as keys.
     * 
     * @param imagePath Path to the image file containing the table
     * @return List of Maps, where each Map represents a table row
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public List<Map<String, String>> readTableRowsAsList(String imagePath) throws IOException {
        Map<String, Object> data = readTableDataAsMap(imagePath);
        
        @SuppressWarnings("unchecked")
        Map<String, Object> table = (Map<String, Object>) data.get("table");
        if (table == null) {
            throw new IOException("Table data not found in response");
        }
        
        @SuppressWarnings("unchecked")
        List<Map<String, String>> rows = (List<Map<String, String>>) table.get("rows");
        if (rows == null) {
            throw new IOException("Table rows not found in response");
        }
        
        return rows;
    }
    
    /**
     * Reads table data and returns only the headers as a List of Strings.
     * 
     * @param imagePath Path to the image file containing the table
     * @return List of column header names
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    @SuppressWarnings("unchecked")
    public List<String> readTableHeadersAsList(String imagePath) throws IOException {
        Map<String, Object> data = readTableDataAsMap(imagePath);
        
        Map<String, Object> table = (Map<String, Object>) data.get("table");
        if (table == null) {
            throw new IOException("Table data not found in response");
        }
        
        List<String> headers = (List<String>) table.get("headers");
        if (headers == null) {
            throw new IOException("Table headers not found in response");
        }
        
        return headers;
    }
    
    /**
     * Reads table data and returns the footer information as a Map.
     * 
     * @param imagePath Path to the image file containing the table
     * @return Map containing footer summary and pagination data
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> readTableFooterAsMap(String imagePath) throws IOException {
        Map<String, Object> data = readTableDataAsMap(imagePath);
        
        Map<String, Object> footer = (Map<String, Object>) data.get("footer");
        if (footer == null) {
            throw new IOException("Footer data not found in response");
        }
        
        return footer;
    }
    
    /**
     * Reads table data and returns the metadata as a Map.
     * 
     * @param imagePath Path to the image file containing the table
     * @return Map containing metadata (totalRows, currentPage, totalPages, etc.)
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> readTableMetadataAsMap(String imagePath) throws IOException {
        Map<String, Object> data = readTableDataAsMap(imagePath);
        
        Map<String, Object> metadata = (Map<String, Object>) data.get("metadata");
        if (metadata == null) {
            throw new IOException("Metadata not found in response");
        }
        
        return metadata;
    }
    
    /**
     * Reads table data from an image and returns it as a TableData object for easy access.
     * 
     * @param imagePath Path to the image file containing the table
     * @return TableData object containing the structured table data
     * @throws IOException If there's an error reading the image or calling Claude AI
     */
    public TableData readTableDataAsObject(String imagePath) throws IOException {
        String jsonResponse = readTableDataAsJson(imagePath);
        // JSON is already extracted in readTableDataAsJson, but ensure it's clean
        jsonResponse = extractJsonFromResponse(jsonResponse);
        try {
            return claudeAIService.getObjectMapper().readValue(jsonResponse, TableData.class);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON response to TableData object: " + e.getMessage() + 
                                 "\nJSON Response: " + jsonResponse.substring(0, Math.min(500, jsonResponse.length())), e);
        }
    }
    
    /**
     * Saves the Claude AI response to a text file.
     * 
     * @param imagePath Path to the image file
     * @param response The response text from Claude AI
     * @return Path to the saved text file
     * @throws IOException If there's an error writing the file
     */
    private String saveResponseToFile(String imagePath, String response) throws IOException {
        // Extract image filename without extension
        String imageFileName = new java.io.File(imagePath).getName();
        String baseName;
        int lastDotIndex = imageFileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            baseName = imageFileName.substring(0, lastDotIndex);
        } else {
            baseName = imageFileName;
        }
        
        // Create text file with same base name
        String textFileName = baseName + "_reading.txt";
        String textFilePath = outputTextDirectory + "/" + textFileName;
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(textFilePath))) {
            writer.println("Image: " + imagePath);
            writer.println("Timestamp: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            writer.println("=".repeat(80));
            writer.println();
            writer.println(response);
        }
        
        return textFilePath;
    }
    
    /**
     * Creates the text output directory if it doesn't exist.
     */
    private void createTextOutputDirectory() {
        java.io.File dir = new java.io.File(outputTextDirectory);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
    
    /**
     * Sets the text output directory.
     * 
     * @param textOutputDir Directory for text output files
     */
    public void setTextOutputDirectory(String textOutputDir) {
        this.outputTextDirectory = textOutputDir;
        createTextOutputDirectory();
    }
    
    /**
     * Gets the text output directory.
     * 
     * @return The text output directory path
     */
    public String getTextOutputDirectory() {
        return outputTextDirectory;
    }
    
    /**
     * Gets the ClaudeAIService instance.
     * 
     * @return The ClaudeAIService instance
     */
    public ClaudeAIService getClaudeAIService() {
        return claudeAIService;
    }
}
