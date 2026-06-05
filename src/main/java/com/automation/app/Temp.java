package com.automation.app;

import com.WL.core.Point;
import com.WL.core.SikuliService;
import com.automation.ai.ClaudeTextReader;
import com.automation.screenshot.Screenshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;

/**
 * Simple example: Read image/screenshot and convert to JSON Automatically
 * detects if it's a table, form, document, or text
 */
public class Temp {
    private static final Logger logger = LoggerFactory.getLogger(Temp.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {
	try {
		logger.info("hello");
	    // Find text coordinates with percentage-based region
	    int[] region = { 17, 35, 28, 15 }; // left, top, width, height in percentages
	List<Point> coords = SikuliService.findTextCoordinates("Z13.228", false, region, false);
	    logger.info("Found coordinates: {}", coords);

	    Thread.sleep(5000);
	    // Click on text
//            com.automation.core.PyAutoFunctions.clickText("Run");

	    // Take screenshot and process
	    String path = Screenshot.cropScreenshotPercentage(17, 35, 28, 15, "top_left");
	    logger.info("Screenshot saved to: {}", path);
	    
	    // Check if API key is available
	    String apiKey = System.getenv("ANTHROPIC_API_KEY");
	    if (apiKey == null || apiKey.isEmpty()) {
	        logger.warn("ANTHROPIC_API_KEY not set. Skipping Claude API call.");
	        logger.info("To use Claude API, set ANTHROPIC_API_KEY environment variable");
	    } else {
	        try {
	            ClaudeTextReader reader = new ClaudeTextReader(null); // Uses ANTHROPIC_API_KEY env var
	            var result = reader.readImageSmartJson(path);
	            objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File("output.json"), result);
	            logger.info("\nResult saved to output.json");
	        } catch (Exception e) {
	            logger.error("Error calling Claude API: {}", e.getMessage());
	        }
	    }

	} catch (Exception e) {
	    logger.error("Error in Temp: {}", e.getMessage(), e);
	}
    }
}
