package com.WL.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.github.cdimascio.dotenv.Dotenv;
import okhttp3.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Service for interacting with Claude AI (Anthropic) to read images and get structured output.
 * Uses the claude-sonnet-4-20250514 model.
 */
public class ClaudeAIService {
    
    private static final String MODEL = "claude-sonnet-4-20250514";
    private static final String API_KEY_ENV = "ANTHROPIC_API_KEY";
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    
    private String apiKey;
    private OkHttpClient httpClient;
    private ObjectMapper objectMapper;
    private MediaType jsonMediaType;
    
    /**
     * Constructor that reads API key from multiple sources in order:
     * 1. .env file (using dotenv) - highest priority for local development
     * 2. Environment variable ANTHROPIC_API_KEY
     * 3. System property anthropic.api.key
     * 
     * @throws IllegalStateException if API key cannot be found in any source
     */
    public ClaudeAIService() {
        String apiKey = loadApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException(
                "ANTHROPIC_API_KEY not found. Please set it using one of the following methods:\n" +
                "1. .env file: Create .env in project root with ANTHROPIC_API_KEY=your_key\n" +
                "2. Environment variable: ANTHROPIC_API_KEY\n" +
                "3. System property: -Danthropic.api.key=your_key\n" +
                "4. Use constructor: new ClaudeAIService(\"your_key\")"
            );
        }
        this.apiKey = apiKey;
        initialize();
    }
    
    /**
     * Attempts to load API key from multiple sources.
     * 
     * @return API key if found, null otherwise
     */
    private String loadApiKey() {
        // Try 1: .env file using dotenv (highest priority for local development)
        try {
            Dotenv dotenv = Dotenv.configure()
                    .ignoreIfMissing()
                    .load();
            String apiKey = dotenv.get(API_KEY_ENV);
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                System.out.println("API key loaded from .env file: ANTHROPIC_API_KEY");
                return apiKey.trim();
            }
        } catch (Exception e) {
            // .env file not found or error loading - continue to other methods
            System.out.println("Note: .env file not found, trying other methods...");
        }
        
        // Try 2: Environment variable (system environment)
        String apiKey = System.getenv(API_KEY_ENV);
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            System.out.println("API key loaded from environment variable: ANTHROPIC_API_KEY");
            return apiKey.trim();
        }
        
        // Try 3: System property
        apiKey = System.getProperty("anthropic.api.key");
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            System.out.println("API key loaded from system property: anthropic.api.key");
            return apiKey.trim();
        }
        
        System.err.println("Warning: Could not find API key in any of the following sources:");
        System.err.println("  - .env file: .env (project root)");
        System.err.println("  - Environment variable: " + API_KEY_ENV);
        System.err.println("  - System property: anthropic.api.key");
        
        return null;
    }
    
    /**
     * Constructor that accepts API key directly.
     * 
     * @param apiKey The Anthropic API key
     */
    public ClaudeAIService(String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        this.apiKey = apiKey;
        initialize();
    }
    
    /**
     * Initializes HTTP client and object mapper.
     */
    private void initialize() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
        this.jsonMediaType = MediaType.parse("application/json");
    }
    
    /**
     * Reads an image file and returns structured text output from Claude AI.
     * 
     * @param imagePath Path to the image file
     * @param prompt The prompt to send to Claude AI about the image
     * @return Structured text response from Claude AI
     * @throws IOException If there's an error reading the image file or calling the API
     */
    public String readImage(String imagePath, String prompt) throws IOException {
        return readImage(new File(imagePath), prompt);
    }
    
    /**
     * Reads an image file and returns structured text output from Claude AI.
     * 
     * @param imageFile The image file to read
     * @param prompt The prompt to send to Claude AI about the image
     * @return Structured text response from Claude AI
     * @throws IOException If there's an error reading the image file or calling the API
     */
    public String readImage(File imageFile, String prompt) throws IOException {
        if (!imageFile.exists()) {
            throw new IOException("Image file does not exist: " + imageFile.getAbsolutePath());
        }
        
        // Read image file and convert to base64
        byte[] imageBytes = Files.readAllBytes(imageFile.toPath());
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        
        // Determine media type based on file extension
        String mediaType = getMediaType(imageFile.getName());
        
        // Build JSON request body
        String requestBody = buildRequestBody(base64Image, mediaType, prompt);
        
        // Create HTTP request
        RequestBody body = RequestBody.create(requestBody, jsonMediaType);
        Request request = new Request.Builder()
                .url(API_URL)
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .post(body)
                .build();
        
        // Execute request
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error details";
                throw new IOException("API request failed with code " + response.code() + ": " + errorBody);
            }
            
            String responseBody = response.body().string();
            JsonNode jsonResponse = objectMapper.readTree(responseBody);
            
            // Extract text from response
            JsonNode content = jsonResponse.get("content");
            if (content != null && content.isArray() && content.size() > 0) {
                JsonNode firstContent = content.get(0);
                JsonNode text = firstContent.get("text");
                if (text != null) {
                    return text.asText();
                }
            }
            
            return "No response from Claude AI";
        }
    }
    
    /**
     * Builds the JSON request body for the API call.
     */
    private String buildRequestBody(String base64Image, String mediaType, String prompt) throws IOException {
        try {
            // Build the JSON structure
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"model\":\"").append(MODEL).append("\",");
            json.append("\"max_tokens\":4096,");
            json.append("\"messages\":[{");
            json.append("\"role\":\"user\",");
            json.append("\"content\":[{");
            json.append("\"type\":\"image\",");
            json.append("\"source\":{");
            json.append("\"type\":\"base64\",");
            json.append("\"media_type\":\"").append(mediaType).append("\",");
            json.append("\"data\":\"").append(base64Image).append("\"");
            json.append("}");
            json.append("},{");
            json.append("\"type\":\"text\",");
            json.append("\"text\":").append(objectMapper.writeValueAsString(prompt));
            json.append("}]");
            json.append("}]");
            json.append("}");
            
            return json.toString();
        } catch (Exception e) {
            throw new IOException("Error building request body: " + e.getMessage(), e);
        }
    }
    
    /**
     * Reads an image file and returns structured JSON output from Claude AI.
     * 
     * @param imagePath Path to the image file
     * @param prompt The prompt to send to Claude AI about the image (should request JSON format)
     * @return JsonNode containing the structured response
     * @throws IOException If there's an error reading the image file or parsing JSON
     */
    public JsonNode readImageAsJson(String imagePath, String prompt) throws IOException {
        String response = readImage(imagePath, prompt);
        try {
            return objectMapper.readTree(response);
        } catch (Exception e) {
            throw new IOException("Error parsing JSON response: " + e.getMessage(), e);
        }
    }
    
    /**
     * Reads an image file and returns structured output as a specific class type.
     * 
     * @param imagePath Path to the image file
     * @param prompt The prompt to send to Claude AI about the image (should request JSON format)
     * @param clazz The class type to deserialize the response to
     * @return Object of the specified type
     * @throws IOException If there's an error reading the image file or parsing JSON
     */
    public <T> T readImageAsObject(String imagePath, String prompt, Class<T> clazz) throws IOException {
        String response = readImage(imagePath, prompt);
        try {
            return objectMapper.readValue(response, clazz);
        } catch (Exception e) {
            throw new IOException("Error parsing response to " + clazz.getSimpleName() + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * Sends a text-only prompt to Claude AI (no image).
     * 
     * @param prompt The text prompt to send to Claude AI
     * @return Text response from Claude AI
     * @throws IOException If there's an error calling the API
     */
    public String readText(String prompt) throws IOException {
        try {
            // Build request body for text-only message
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"model\":\"").append(MODEL).append("\",");
            json.append("\"max_tokens\":4096,");
            json.append("\"messages\":[{");
            json.append("\"role\":\"user\",");
            json.append("\"content\":").append(objectMapper.writeValueAsString(prompt));
            json.append("}]");
            json.append("}");
            
            RequestBody body = RequestBody.create(json.toString(), jsonMediaType);
            Request request = new Request.Builder()
                    .url(API_URL)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("Content-Type", "application/json")
                    .post(body)
                    .build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new IOException("API call failed: " + response.code() + " " + response.message());
                }
                
                String responseBody = response.body().string();
                JsonNode jsonResponse = objectMapper.readTree(responseBody);
                
                // Extract text from response
                JsonNode content = jsonResponse.get("content");
                if (content != null && content.isArray() && content.size() > 0) {
                    JsonNode textNode = content.get(0).get("text");
                    if (textNode != null) {
                        return textNode.asText();
                    }
                }
                
                throw new IOException("Unexpected response format: " + responseBody);
            }
        } catch (Exception e) {
            throw new IOException("Error calling Claude API: " + e.getMessage(), e);
        }
    }
    
    /**
     * Reads an image with a default prompt for extracting text and structured data.
     * 
     * @param imagePath Path to the image file
     * @return Structured text response from Claude AI
     * @throws IOException If there's an error reading the image file
     */
    public String readImageText(String imagePath) throws IOException {
        String prompt = "Please read all text and structured data from this image. " +
                       "Extract any visible text, numbers, labels, and organize the information clearly. " +
                       "If there are forms, tables, or structured data, present them in a well-organized format.";
        return readImage(imagePath, prompt);
    }
    
    /**
     * Reads an image and extracts text in JSON format.
     * 
     * @param imagePath Path to the image file
     * @return JsonNode containing extracted text and data
     * @throws IOException If there's an error reading the image file or parsing JSON
     */
    public JsonNode readImageTextAsJson(String imagePath) throws IOException {
        String prompt = "Please read all text and structured data from this image and return it as JSON. " +
                       "Extract any visible text, numbers, labels, and organize the information in a JSON structure. " +
                       "If there are forms, tables, or structured data, represent them as JSON objects or arrays.";
        return readImageAsJson(imagePath, prompt);
    }
    
    /**
     * Determines the media type based on file extension.
     * 
     * @param fileName The name of the file
     * @return The media type string
     */
    private String getMediaType(String fileName) {
        String lowerName = fileName.toLowerCase();
        if (lowerName.endsWith(".png")) {
            return "image/png";
        } else if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lowerName.endsWith(".gif")) {
            return "image/gif";
        } else if (lowerName.endsWith(".webp")) {
            return "image/webp";
        } else {
            // Default to PNG
            return "image/png";
        }
    }
    
    /**
     * Gets the model name being used.
     * 
     * @return The model name
     */
    public String getModel() {
        return MODEL;
    }
    
    /**
     * Gets the ObjectMapper instance for JSON parsing.
     * 
     * @return The ObjectMapper instance
     */
    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}