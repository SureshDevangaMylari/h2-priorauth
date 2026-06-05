package com.WL.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Minimal HTTP client for a self-hosted chat-completions endpoint.
 */
public class SelfHostedAIService {
    private final String apiUrl;
    private final OkHttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final String modelName;

    public SelfHostedAIService(String apiUrl) {
        this(apiUrl, "Qwen/Qwen3-VL-30B-A3B-Instruct");
    }

    /**
     * Constructor with explicit model name.
     */
    public SelfHostedAIService(String apiUrl, String modelName) {
        this.apiUrl = apiUrl;
        this.modelName = modelName == null ? "Qwen/Qwen3-VL-30B-A3B-Instruct" : modelName;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    public String sendChat(String systemMessage, String userMessage, double temperature, int maxTokens, double topP) throws IOException {
        Map<String, Object> body = new HashMap<>();
        Map<String, String> sys = Map.of("role", "system", "content", systemMessage == null ? "" : systemMessage);
        Map<String, String> usr = Map.of("role", "user", "content", userMessage == null ? "" : userMessage);
        body.put("messages", new Object[]{sys, usr});
        body.put("model", modelName);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("top_p", topP);
        body.put("stream", false);

        RequestBody rb = RequestBody.create(mapper.writeValueAsString(body), JSON);
        Request req = new Request.Builder().url(apiUrl).post(rb).build();
        try (Response resp = httpClient.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                String err = resp.body() != null ? resp.body().string() : "";
                throw new IOException("API error: " + resp.code() + " " + resp.message() + " - " + err);
            }
            String respBody = resp.body() != null ? resp.body().string() : "";
            // Try common schemas
            try {
                JsonNode root = mapper.readTree(respBody);
                if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                    JsonNode first = root.get("choices").get(0);
                    if (first.has("message") && first.get("message").has("content")) {
                        return first.get("message").get("content").asText();
                    }
                    if (first.has("text")) {
                        return first.get("text").asText();
                    }
                }
                if (root.has("content")) return root.get("content").asText();
            } catch (Exception ignored) {}
            return respBody;
        }
    }

    public String sendImageWithPrompt(File imageFile, String systemMessage, String prompt, double temperature, int maxTokens, double topP) throws IOException {
        if (!imageFile.exists()) throw new IOException("Image not found: " + imageFile.getAbsolutePath());
        // Try to compress image to keep request under token limits.
        // Start with conservative dimensions and quality, then reduce if necessary.
        int maxDimension = 1200;
        float quality = 0.75f;
        final int MIN_DIMENSION = 300;
        final float MIN_QUALITY = 0.25f;
        final int MAX_BASE64_CHARS = 100000;

        byte[] compressedBytes;
        String base64;
        try {
            compressedBytes = compressImageToBytes(imageFile, maxDimension, quality);
            base64 = Base64.getEncoder().encodeToString(compressedBytes);
        } catch (Exception e) {
            byte[] raw = Files.readAllBytes(imageFile.toPath());
            base64 = Base64.getEncoder().encodeToString(raw);
            compressedBytes = raw;
        }

        while (base64.length() > MAX_BASE64_CHARS && (maxDimension > MIN_DIMENSION || quality > MIN_QUALITY)) {
            if (maxDimension > MIN_DIMENSION) {
                maxDimension = Math.max(MIN_DIMENSION, (int) (maxDimension * 0.7));
            }
            if (quality > MIN_QUALITY) {
                quality = Math.max(MIN_QUALITY, quality * 0.8f);
            }
            try {
                compressedBytes = compressImageToBytes(imageFile, maxDimension, quality);
                base64 = Base64.getEncoder().encodeToString(compressedBytes);
            } catch (Exception e) {
                break;
            }
        }

        String mediaType = determineMediaType(imageFile.getName());
        String dataUri = "data:" + mediaType + ";base64," + base64;

        // OpenAI-compatible vision API format: user content is an array with
        // "image_url" and "text" objects. This is what vLLM / Qwen-VL expects.
        Map<String, Object> imageUrlPart = Map.of(
                "type", "image_url",
                "image_url", Map.of("url", dataUri)
        );
        Map<String, Object> textPart = Map.of(
                "type", "text",
                "text", prompt == null ? "" : prompt
        );

        Map<String, Object> body = new HashMap<>();
        Map<String, String> sys = Map.of("role", "system", "content", systemMessage == null ? "" : systemMessage);
        Map<String, Object> usr = new HashMap<>();
        usr.put("role", "user");
        usr.put("content", new Object[]{ imageUrlPart, textPart });
        body.put("model", modelName);
        body.put("messages", new Object[]{ sys, usr });
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("top_p", topP);
        body.put("stream", false);

        RequestBody rb = RequestBody.create(mapper.writeValueAsString(body), JSON);
        Request req = new Request.Builder().url(apiUrl).post(rb).build();
        try (Response resp = httpClient.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                String err = resp.body() != null ? resp.body().string() : "";
                throw new IOException("API error: " + resp.code() + " " + resp.message() + " - " + err);
            }
            return resp.body() != null ? resp.body().string() : "";
        }
    }

    private String determineMediaType(String fileName) {
        String n = fileName.toLowerCase();
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".gif")) return "image/gif";
        return "application/octet-stream";
    }

    /**
     * Compresses and resizes an image file to JPEG bytes.
     *
     * @param inputFile    the input image file
     * @param maxDimension maximum width or height in pixels
     * @param quality      JPEG quality (0.0 - 1.0)
     * @return compressed JPEG bytes
     * @throws IOException on read/write errors
     */
    private byte[] compressImageToBytes(File inputFile, int maxDimension, float quality) throws IOException {
        BufferedImage img = ImageIO.read(inputFile);
        if (img == null) {
            throw new IOException("Cannot read image: " + inputFile.getAbsolutePath());
        }

        int w = img.getWidth();
        int h = img.getHeight();
        double scale = 1.0;
        int maxSide = Math.max(w, h);
        if (maxSide > maxDimension) {
            scale = (double) maxDimension / (double) maxSide;
        }
        int newW = Math.max(1, (int) Math.round(w * scale));
        int newH = Math.max(1, (int) Math.round(h * scale));

        BufferedImage resized = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, newW, newH, null);
        g.dispose();

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG writer available");
        }
        ImageWriter writer = writers.next();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(Math.max(0f, Math.min(1f, quality)));
            }
            writer.write(null, new IIOImage(resized, null, null), param);
            ios.flush();
            return baos.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}

