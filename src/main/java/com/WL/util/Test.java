package com.WL.util;

import com.automation.ai.ClaimDataExtractor;
import com.automation.ai.SmartImageReader;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Test {

    public static void main(String[] args) throws InterruptedException, IOException {
	// Wait 3 seconds before starting
	Thread.sleep(3000);

	// Initialize services
	ScreenshotService screenshotService = new ScreenshotService();
	ObjectMapper objectMapper = new ObjectMapper();

	System.out.println("=".repeat(80));
	System.out.println("Starting Table Data Extraction Test");
	System.out.println("=".repeat(80));
	System.out.println();
	Thread.sleep(3000);
	try {
	    // Step 1: Take a screenshot
	    System.out.println("Step 1: Taking screenshot...");

//            path = crop_screenshot_percentage(0, 25, 100, 65, "quee")
//	    String screenshotPath = screenshotService.takeScreenshot("claimInfo", 14, 15, 30, 30);
//            System.out.println("Screenshot saved to: " + screenshotPath);
	    System.out.println();
//	    String screenshotclaim = screenshotService.takeScreenshot("testDemo", 10, 10, 71, 73);


//	    Map<String, Object> details = SmartImageReader.readImageToJson("screenshots/worklistQueue.png");
	    WorklistReaderService wl=new WorklistReaderService();
	    Map<String, Object> details = wl.readWorklist("screenshots/worklistQueue.png");
		   
	    
	    // Step 2: Read table data as object (easier approach)
	    System.out.println(details);

	    List<Object> fields = (List<Object>) details.get("fields");
	    Map<String, String> data = new LinkedHashMap<String, String>();

	    fields.forEach(e -> {
		Map<String, String> obj = (Map<String, String>) e;

		data.put(obj.get("label"), obj.get("value"));
	    });

	    System.out.println("======");
	    System.out.println(data);
	} catch (IllegalStateException e) {
	    System.err.println("\nError: " + e.getMessage());
	    System.err.println("Please set the ANTHROPIC_API_KEY in .env file or as environment variable.");
	} catch (Exception e) {
	    System.err.println("\nError occurred: " + e.getMessage());
	    e.printStackTrace();
	}
    }

    /**
     * Saves JSON response to a JSON file.
     * 
     * @param imagePath    Path to the original image file
     * @param jsonResponse The JSON response string
     * @return Path to the saved JSON file
     * @throws IOException If there's an error writing the file
     */
    private static String saveJsonToFile(String imagePath, String jsonResponse) throws IOException {
	// Extract image filename without extension
	String imageFileName = new java.io.File(imagePath).getName();
	String baseName;
	int lastDotIndex = imageFileName.lastIndexOf('.');
	if (lastDotIndex > 0) {
	    baseName = imageFileName.substring(0, lastDotIndex);
	} else {
	    baseName = imageFileName;
	}

	// Create JSON file with same base name
	String jsonFileName = baseName + "_table_data.json";
	String jsonFilePath = "screenshot_readings/" + jsonFileName;

	// Ensure directory exists
	java.io.File dir = new java.io.File("screenshot_readings");
	if (!dir.exists()) {
	    dir.mkdirs();
	}

	// Format JSON with proper indentation
	ObjectMapper mapper = new ObjectMapper();
	JsonNode jsonNode = mapper.readTree(jsonResponse);
	String formattedJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonNode);

	// Write to file
	try (PrintWriter writer = new PrintWriter(new FileWriter(jsonFilePath))) {
	    writer.print(formattedJson);
	}

	return jsonFilePath;
    }
}
