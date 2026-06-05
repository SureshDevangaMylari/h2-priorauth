package com.WL.util;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.sikuli.script.Location;

import com.WL.core.SikuliService;
import com.automation.ai.ClaimDataExtractor;
import com.automation.ai.SmartImageReader;

public class TesxServiceTest {

    public static void main(String[] args) throws Exception {
	// Wait for screen to be ready
	Thread.sleep(3000);
	// firstName
	// DOB Ge0ffrey
	String s = "Ge0ffrey";
	ScreenshotService screenshotService = new ScreenshotService();
	// Read text 10% to the right of an image, with region size 200x50 pixels
//	TextService.clickText("173 MIDDLE");
//	 EndingDOS  //BeginningDOS
	SikuliService sikuli = new SikuliService();
	boolean nextClicked = TextService.clickText("Help");
	PopUp.showSnackbarOff();
	
    }
}
