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

public class Test6 {

    public static void main(String[] args) throws Exception {

	Thread.sleep(3000);
	// WAIT FOR CLIPBOARD UPDATE

	Map<String, String> data = new HashMap<String, String>();
	data.put("cpt1", "71271");
	data.put("icd", "F17.210");
	SikuliService.waitUntilLoad("print.png");

	EvolentService evs = new EvolentService();
	H2Service h2 = new H2Service();

	Map<String, Object> authInfo = evs.getAuthDetails();
	SikuliService.click("mediechTab.png");
	Thread.sleep(1000);
	h2.upload();
	Thread.sleep(1000);
	Result status = (authInfo.get("current_status").toString().equals("Approved") ? Result.Approved
		: Result.Rejected);
	PopUp.showSnackbarOf(" Agent : completed Auth", PopUp.StatusType.SUCCESS);

	System.out.println(authInfo);
	h2.postComments(status, authInfo, data);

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
