package com.WL;

import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.sikuli.script.Key;
import org.sikuli.script.Location;

import com.WL.core.SikuliService;
import com.WL.util.BillingNotesImpl;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;
import com.automation.ai.SmartImageReader;

import gnu.cajo.Cajo.Searchable;

public class Test3 {
	static SikuliService sikuli = new SikuliService();

	static void search(String claimNum) throws InterruptedException {

		TextService.findTextLocation(claimNum, 0, 0, 0, 0);

	}

	public static void main(String[] args) throws Exception {
		SikuliService sk = new SikuliService();
		Thread.sleep(3000);
		ScreenshotService screenshotService = new ScreenshotService();
//		String screenshotclaim = screenshotService.takeScreenshot("rowcount2", 3, 25, 50, 8.67);
// 

		sk.click("EMR.png");
		sk.click("providerNotes.png",3);
		sk.click("subcategory.png",3);
		sk.click("date.png",3);
		
		//Essig,Samuel
	}
}
