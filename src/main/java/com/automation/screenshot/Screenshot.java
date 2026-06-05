package com.automation.screenshot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.io.File;

/**
 * Enhanced Screenshot Utility
 * Functions for taking screenshots and cropping images with percentage support
 */
public class Screenshot {
    private static final Logger logger = LoggerFactory.getLogger(Screenshot.class);
    private static final String DEFAULT_FOLDER = "screenshots";

    /**
     * Take a screenshot and save it to a folder with specified name.
     */
    public static String takeScreenshot(String filename, String folder) {
        return ScreenshotUtils.takeScreenshot(filename);
    }

    public static String takeScreenshot(String filename) {
        return takeScreenshot(filename, DEFAULT_FOLDER);
    }

    public static String takeScreenshot() {
        return takeScreenshot(null, DEFAULT_FOLDER);
    }

    /**
     * Take a screenshot of a specific region (crop) and save it.
     */
    public static String cropScreenshot(int left, int top, int width, int height, 
                                       String filename, String folder) {
        return ScreenshotUtils.takeScreenshotRegion(left, top, width, height, filename);
    }

    public static String cropScreenshot(int left, int top, int width, int height, String filename) {
        return cropScreenshot(left, top, width, height, filename, DEFAULT_FOLDER);
    }

    /**
     * Crop an existing image file to specified dimensions.
     */
    public static String cropImage(String imagePath, int left, int top, int width, int height,
                                  String outputPath, String folder) {
        return ScreenshotUtils.cropImage(imagePath, left, top, width, height, outputPath);
    }

    public static String cropImage(String imagePath, int left, int top, int width, int height) {
        return cropImage(imagePath, left, top, width, height, null, DEFAULT_FOLDER);
    }

    /**
     * Take a screenshot of a specific region using percentage-based coordinates.
     */
    public static String cropScreenshotPercentage(double leftPercent, double topPercent,
                                                 double widthPercent, double heightPercent,
                                                 String filename, String folder) {
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        
        int left = (int) ((leftPercent / 100) * screenSize.width);
        int top = (int) ((topPercent / 100) * screenSize.height);
        int width = (int) ((widthPercent / 100) * screenSize.width);
        int height = (int) ((heightPercent / 100) * screenSize.height);
        
        // Validate dimensions
        if (left < 0 || top < 0) {
            throw new IllegalArgumentException("Percentage coordinates cannot be negative");
        }
        
        if (left + width > screenSize.width || top + height > screenSize.height) {
            width = Math.min(width, screenSize.width - left);
            height = Math.min(height, screenSize.height - top);
            logger.warn("Adjusted dimensions to fit screen: {}x{}", width, height);
        }
        
        logger.info("Screen size: {}x{}", screenSize.width, screenSize.height);
        logger.info("Capturing region: ({}, {}) with size {}x{} pixels", left, top, width, height);
        
        return cropScreenshot(left, top, width, height, filename, folder);
    }

    public static String cropScreenshotPercentage(double leftPercent, double topPercent,
                                                  double widthPercent, double heightPercent,
                                                  String filename) {
        return cropScreenshotPercentage(leftPercent, topPercent, widthPercent, heightPercent, 
                                       filename, DEFAULT_FOLDER);
    }

    /**
     * Crop an existing image file using percentage-based coordinates.
     */
    public static String cropImagePercentage(String imagePath, double leftPercent, double topPercent,
                                           double widthPercent, double heightPercent,
                                           String outputPath, String folder) {
        try {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new File(imagePath));
            int imgWidth = image.getWidth();
            int imgHeight = image.getHeight();
            
            int left = (int) ((leftPercent / 100) * imgWidth);
            int top = (int) ((topPercent / 100) * imgHeight);
            int width = (int) ((widthPercent / 100) * imgWidth);
            int height = (int) ((heightPercent / 100) * imgHeight);
            
            logger.info("Image size: {}x{}", imgWidth, imgHeight);
            logger.info("Cropping region: ({}, {}) with size {}x{} pixels", left, top, width, height);
            
            return cropImage(imagePath, left, top, width, height, outputPath, folder);
        } catch (Exception e) {
            logger.error("Error cropping image by percentage: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Get the current screen size in pixels.
     */
    public static Dimension getScreenSize() {
        return Toolkit.getDefaultToolkit().getScreenSize();
    }
}

