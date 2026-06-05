package com.automation.screenshot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Screenshot and Cropping Utilities
 * Contains functions for taking screenshots and cropping images
 */
public class ScreenshotUtils {
    private static final Logger logger = LoggerFactory.getLogger(ScreenshotUtils.class);
    private static final String BASE_DIR = System.getProperty("user.dir");
    private static final String SCREENSHOT_DIR = BASE_DIR + File.separator + "screenshots";
    private static final String CROPPED_DIR = BASE_DIR + File.separator + "cropped_regions";
    private static Robot robot;

    static {
        try {
            robot = new Robot();
            Files.createDirectories(Paths.get(SCREENSHOT_DIR));
            Files.createDirectories(Paths.get(CROPPED_DIR));
        } catch (Exception e) {
            logger.error("Failed to initialize ScreenshotUtils", e);
        }
    }

    /**
     * Take a screenshot of the entire screen.
     */
    public static String takeScreenshot(String filename) {
        try {
            if (filename == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
                filename = "screen_" + sdf.format(new Date()) + ".png";
            }
            
            String savePath = SCREENSHOT_DIR + File.separator + filename;
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            Rectangle rect = new Rectangle(0, 0, screenSize.width, screenSize.height);
            BufferedImage screenshot = robot.createScreenCapture(rect);
            
            ImageIO.write(screenshot, "png", new File(savePath));
            logger.info("Screenshot saved: {}", savePath);
            return savePath;
        } catch (Exception e) {
            logger.error("Error taking screenshot: {}", e.getMessage());
            return null;
        }
    }

    public static String takeScreenshot() {
        return takeScreenshot(null);
    }

    /**
     * Take a screenshot of a specific region of the screen.
     */
    public static String takeScreenshotRegion(int x, int y, int width, int height, String filename) {
        try {
            if (filename == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
                filename = "screen_region_" + sdf.format(new Date()) + ".png";
            }
            
            String savePath = SCREENSHOT_DIR + File.separator + filename;
            Rectangle rect = new Rectangle(x, y, width, height);
            BufferedImage screenshot = robot.createScreenCapture(rect);
            
            ImageIO.write(screenshot, "png", new File(savePath));
            logger.info("Region screenshot saved: {} (x={}, y={}, w={}, h={})", 
                       savePath, x, y, width, height);
            return savePath;
        } catch (Exception e) {
            logger.error("Error taking region screenshot: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Crop an image to a specific region.
     */
    public static String cropImage(String imagePath, int x, int y, int width, int height, 
                                   String outputFilename) {
        try {
            BufferedImage image = ImageIO.read(new File(imagePath));
            int imgWidth = image.getWidth();
            int imgHeight = image.getHeight();
            
            // Validate crop coordinates
            x = Math.max(0, Math.min(x, imgWidth - 1));
            y = Math.max(0, Math.min(y, imgHeight - 1));
            width = Math.min(width, imgWidth - x);
            height = Math.min(height, imgHeight - y);
            
            // Crop the image
            BufferedImage croppedImage = image.getSubimage(x, y, width, height);
            
            // Generate output path
            if (outputFilename == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");
                outputFilename = "cropped_" + sdf.format(new Date()) + ".png";
            }
            String outputPath = CROPPED_DIR + File.separator + outputFilename;
            
            // Save the cropped image
            ImageIO.write(croppedImage, "png", new File(outputPath));
            logger.info("Image cropped and saved: {} (x={}, y={}, w={}, h={})", 
                       outputPath, x, y, width, height);
            return outputPath;
        } catch (Exception e) {
            logger.error("Error cropping image: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Take a screenshot and immediately crop a region from it.
     */
    public static String[] cropFromScreenshot(int x, int y, int width, int height, 
                                             String screenshotFilename, String croppedFilename) {
        String screenshotPath = takeScreenshot(screenshotFilename);
        if (screenshotPath == null) {
            return new String[]{null, null};
        }
        
        String croppedPath = cropImage(screenshotPath, x, y, width, height, croppedFilename);
        return new String[]{screenshotPath, croppedPath};
    }

    /**
     * Crop an image around a center point.
     */
    public static String cropAroundPoint(String imagePath, int centerX, int centerY, 
                                        int width, int height, String outputFilename) {
        int x = centerX - (width / 2);
        int y = centerY - (height / 2);
        return cropImage(imagePath, x, y, width, height, outputFilename);
    }

    /**
     * Get the current screen size.
     */
    public static Dimension getScreenSize() {
        return Toolkit.getDefaultToolkit().getScreenSize();
    }
}

