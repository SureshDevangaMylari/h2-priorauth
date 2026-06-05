package com.WL;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyEvent;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.sikuli.basics.Settings;
import org.sikuli.script.Key;
import org.sikuli.script.Match;
import org.sikuli.script.Screen;

import com.WL.core.SikuliService;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.ScreenshotToClaudeService;

public class Test {

    public static void main(String[] args) throws Exception {

	Thread.sleep(3000);
	ScreenshotService screenshotService = new ScreenshotService();
//	String screenshotPath = screenshotService.takeScreenshot("queue", 0, 25, 100, 65);
//	System.out.println("Screenshot saved to: " + screenshotPath);
	System.out.println();
	SikuliService sikuli = null;

	List<String> payors = new ArrayList<String>(Arrays.asList("sleepStudies-Excludes", "sleepStudies-pending"));

	H2Service h2 = new H2Service();
//	SikuliService.click("sleepStudies-Excludes");
//	h2.clickPayerNames(payors);
	// sleepStudies-Excludes

	H2FLow flow = new H2FLow();
//	flow.executeFlow();

	Screen screen = new Screen();

	screen.click();
	Thread.sleep(1000);
	String text = screen.text();

	System.out.println(text);
	screen.type("a", Key.CTRL);

        Thread.sleep(1000);

        // COPY
        screen.type("c", Key.CTRL);

        // WAIT FOR CLIPBOARD UPDATE
        Thread.sleep(2000);

        // GET CLIPBOARD
        Clipboard clipboard =
                Toolkit.getDefaultToolkit().getSystemClipboard();

        String copiedText = (String) clipboard
                .getData(DataFlavor.stringFlavor);

        // STORE IN VARIABLE
        String value = copiedText;

        System.out.println("Copied Value = " + value);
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
