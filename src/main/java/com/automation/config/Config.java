package com.automation.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

/**
 * Configuration settings for Vision Agent
 */
public class Config {
    // Project Paths
    public static final Path PROJECT_ROOT = Paths.get(System.getProperty("user.dir"));
    public static final Path SCREENSHOTS_DIR = PROJECT_ROOT.resolve("screenshots");
    public static final Path OUTPUTS_DIR = PROJECT_ROOT.resolve("outputs");

    static {
        // Create directories
        try {
            java.nio.file.Files.createDirectories(SCREENSHOTS_DIR);
            java.nio.file.Files.createDirectories(OUTPUTS_DIR);
        } catch (Exception e) {
            System.err.println("Failed to create directories: " + e.getMessage());
        }
    }

    // AWS Configuration (from environment variables)
    public static final String AWS_ACCESS_KEY_ID = System.getenv("AWS_ACCESS_KEY_ID");
    public static final String AWS_SECRET_ACCESS_KEY = System.getenv("AWS_SECRET_ACCESS_KEY");
    public static final String AWS_REGION = System.getenv("AWS_DEFAULT_REGION") != null ? 
                                           System.getenv("AWS_DEFAULT_REGION") : "us-east-1";
    public static final String NOVA_MODEL = "amazon.nova-pro-v1:0";

    // Agent Configuration
    public static final int MAX_STEPS_PER_CYCLE = 5;
    public static final int DEFAULT_MAX_CYCLES = 10;
    public static final int SCREENSHOT_DELAY = 1; // seconds
    public static final int STEP_DELAY = 2; // seconds

    // Model Configuration
    public static final double TEMPERATURE = 0.2;
    public static final int MAX_NEW_TOKENS = 2000;

    // Allowed Actions
    public static final List<String> ALLOWED_ACTIONS = Arrays.asList(
        "click",
        "double_click",
        "type_text",
        "press_key",
        "hotkey",
        "scroll",
        "wait"
    );
}

