package com.WL;

import java.awt.AWTException;
import java.awt.Dimension;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyEvent;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.sikuli.basics.Settings;
import org.sikuli.script.Key;
import org.sikuli.script.Match;
import org.sikuli.script.Screen;

import com.WL.core.SikuliService;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.ScreenshotToClaudeService;
import com.automation.screenshot.TEst;

public class Test6 {

	public static void main(String[] args) throws Exception {

		Thread.sleep(3000);
		H2FLow flow = new H2FLow();

//		SikuliService sk = new SikuliService();
//		H2HandlerThread2 handler = new H2HandlerThread2();
//        handler.startThread();
//		TEst t=new TEst();
		 
		Services.criteria();
	}

	 
	static void enterLocation() throws InterruptedException {
		SikuliService sikuli = new SikuliService();

		SikuliService.anchorClickPercentage("PROBLEM.png", 0, 25, 0, 0);
		Thread.sleep(2000);

		sikuli.typeText("Include");
		Thread.sleep(1000);
		sikuli.pressEnter();
		Thread.sleep(1000);

		sikuli.click("downArrow.png");

		Thread.sleep(3000);

		List<String> locations = List.of("WMC_Sleep", "WMC_Surgical_Services", "WMC_Cardiology",
				"UCVH_Imaging_Services", "UCVH_Surgical_Services", "UCVH_Ambulatory_Nursing", "UCVH_Nutrition_Therapy",
				"AVH_Imaging_Services", "AVH_Surgical", "AVH_Sleep");
		for (String loc : locations) {

			RobotUtil.pressTab();
			Thread.sleep(2000);

			sikuli.typeText(loc.replace("_", " "));
			sikuli.pressEnter();

			Thread.sleep(2000);
			SikuliService.anchorClickPercentage("rightMark.png", 0, 0, 0, 1.5);
		}
		sikuli.click("ok2.png");

	}

	static boolean verify(String memid) throws InterruptedException {
		SikuliService sk = new SikuliService();
		sk.click("navinet/healthplan.png");

		sk.click("navinet/amerihealth.png");

		sk.click("navinet/eligibility.png");
		Thread.sleep(3000);
		sk.typeText(memid);

		Thread.sleep(2000);
		sk.pressEnter();

		Thread.sleep(4000);

		if (sk.click("navinet/active.png", 3)) {
			System.out.println(" active");
			return true;
		}

		return false;
	}
	// TODO Auto-generated method stub

	public static void hotkey(int... keys) throws AWTException {
		Robot robot = new Robot();
		for (int key : keys) {
			robot.keyPress(key);
		}
		for (int i = keys.length - 1; i >= 0; i--) {
			robot.keyRelease(keys[i]);
		}

	}
}
