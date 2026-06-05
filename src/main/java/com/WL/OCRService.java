package com.WL;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Service class with OCR reader functionality
 */
public class OCRService {
    private static final Logger logger = LoggerFactory.getLogger(OCRService.class);
    private static Tesseract tesseract;
    private static boolean tesseractAvailable = false;
    
    static {
        initializeTesseract();
    }
    
    /**
     * Initialize Tesseract OCR engine
     */
    private static void initializeTesseract() {
        try {
            tesseract = new Tesseract();
            // Configure Tesseract path for Windows
            String[] tesseractPaths = { 
                "C:\\Program Files\\Tesseract-OCR\\tesseract.exe",
                "C:\\Program Files (x86)\\Tesseract-OCR\\tesseract.exe" 
            };
            
            for (String path : tesseractPaths) {
                if (Files.exists(Paths.get(path))) {
                    tesseract.setDatapath(path.replace("tesseract.exe", "tessdata"));
                    tesseractAvailable = true;
                    logger.info("Tesseract initialized from: {}", path);
                    break;
                }
            }
            
            if (!tesseractAvailable) {
                logger.error("Tesseract not available. OCR functions will not work.");
            }
        } catch (Exception e) {
            logger.error("Failed to initialize Tesseract: {}", e.getMessage(), e);
            tesseractAvailable = false;
        }
    }
    
    /**
     * Reads text from an image file using OCR.
     * 
     * @param imagePath Path to the image file (can be relative or absolute)
     * @return Extracted text from the image, or null if error occurs
     */
    public static String readTextFromImage(String imagePath) {
        if (!tesseractAvailable) {
            logger.error("Tesseract is not available. Cannot read text from image.");
            return null;
        }
        
        if (imagePath == null || imagePath.trim().isEmpty()) {
            logger.error("Image path cannot be null or empty");
            return null;
        }
        
        try {
            // Check if file exists
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                logger.error("Image file does not exist: {}", imagePath);
                return null;
            }
            
            // Read the image
            BufferedImage image = ImageIO.read(imageFile);
            if (image == null) {
                logger.error("Failed to read image file: {}", imagePath);
                return null;
            }
            
            logger.info("Reading text from image: {}", imagePath);
            
            // Perform OCR
            String extractedText = tesseract.doOCR(image);
            
            if (extractedText != null) {
                // Clean up the text (remove extra whitespace)
                extractedText = extractedText.trim();
                logger.info("Successfully extracted text from image ({} characters)", extractedText.length());
                logger.debug("Extracted text: {}", extractedText);
            } else {
                logger.warn("No text extracted from image: {}", imagePath);
            }
            
            return extractedText;
            
        } catch (TesseractException e) {
            logger.error("Tesseract OCR error while reading image {}: {}", imagePath, e.getMessage(), e);
            return null;
        } catch (Exception e) {
            logger.error("Error reading text from image {}: {}", imagePath, e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Reads text from an image file using OCR with custom language.
     * 
     * @param imagePath Path to the image file (can be relative or absolute)
     * @param language Language code for OCR (e.g., "eng", "fra", "spa"). Default is "eng"
     * @return Extracted text from the image, or null if error occurs
     */
    public static String readTextFromImage(String imagePath, String language) {
        if (!tesseractAvailable) {
            logger.error("Tesseract is not available. Cannot read text from image.");
            return null;
        }
        
        if (imagePath == null || imagePath.trim().isEmpty()) {
            logger.error("Image path cannot be null or empty");
            return null;
        }
        
        try {
            // Check if file exists
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                logger.error("Image file does not exist: {}", imagePath);
                return null;
            }
            
            // Read the image
            BufferedImage image = ImageIO.read(imageFile);
            if (image == null) {
                logger.error("Failed to read image file: {}", imagePath);
                return null;
            }
            
            // Set language if provided
            if (language != null && !language.trim().isEmpty()) {
                tesseract.setLanguage(language);
                logger.info("Reading text from image: {} (language: {})", imagePath, language);
            } else {
                logger.info("Reading text from image: {} (default language)", imagePath);
            }
            
            // Perform OCR
            String extractedText = tesseract.doOCR(image);
            
            if (extractedText != null) {
                // Clean up the text (remove extra whitespace)
                extractedText = extractedText.trim();
                logger.info("Successfully extracted text from image ({} characters)", extractedText.length());
                logger.debug("Extracted text: {}", extractedText);
            } else {
                logger.warn("No text extracted from image: {}", imagePath);
            }
            
            return extractedText;
            
        } catch (TesseractException e) {
            logger.error("Tesseract OCR error while reading image {}: {}", imagePath, e.getMessage(), e);
            return null;
        } catch (Exception e) {
            logger.error("Error reading text from image {}: {}", imagePath, e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Check if Tesseract OCR is available and initialized.
     * 
     * @return true if Tesseract is available, false otherwise
     */
    public static boolean isOCRAvailable() {
        return tesseractAvailable;
    }
}
