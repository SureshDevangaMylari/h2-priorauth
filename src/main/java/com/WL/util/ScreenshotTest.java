package com.WL.util;

import java.io.IOException;

/**
 * Example usage of ScreenshotToClaudeService. This demonstrates how to read
 * images with Claude AI.
 * 
 * Make sure to set the ANTHROPIC_API_KEY in .env file or environment variable
 * before running.
 */
public class ScreenshotTest {

    public static void main(String[] args) {

	ScreenshotService screenshotService = new ScreenshotService();
	try {
	    Thread.sleep(3000);
	    // Initialize the service (reads ANTHROPIC_API_KEY from .env or environment)17, 55, 35, 15
	    String screenshotclaim = screenshotService.takeScreenshot("editAuth", 0, 19, 91, 8.67);
	    
	    
	    PopUp.showSnackbarOn("finished.", PopUp.StatusType.WARNING);
		Thread.sleep(1000);
		PopUp.showSnackbarOff();
	} catch (IllegalStateException e) {
	    System.err.println("Error: " + e.getMessage());
	    System.err.println("Please set the ANTHROPIC_API_KEY in .env file or as environment variable.");
	} catch (Exception e) {
	    System.err.println("Error: " + e.getMessage());
	    e.printStackTrace();
	}
    }
}
