package com.WL;

import com.WL.core.SikuliService;
import com.WL.util.SikuliUtil;

import org.sikuli.hotkey.Keys;
import org.sikuli.script.FindFailed;
import org.sikuli.script.Key;
import org.sikuli.script.Location;
import org.sikuli.script.Screen;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;

/**
 * Flow automation script - Java equivalent of Python Sikuli automation. This
 * script automates various UI interactions including remote desktop login,
 * Chrome navigation, and ECW claim management.
 */
public class Flow2 {

    private static SikuliService sikuli;

    public Flow2() {
	this.sikuli = new SikuliService();
    }

    public static void main(String[] args) throws AWTException, FindFailed {
	Flow2 flow = new Flow2();
	try {
	    Thread.sleep(3000);
	    sikuli.anchorClick("cpt-hcpcs.png", 0, 100, 0, 0);
//	    cpt-hcpcs
 	} catch (Exception e) {
	    System.err.println("Flow interrupted: " + e.getMessage());
	    e.printStackTrace();
	}
    }

    /**
     * Main flow execution method.
     * 
     * @throws AWTException
     */
    public void executeFlow() throws InterruptedException, AWTException {
    }

    /**
     * Presses Windows key combination using Robot class.
     * 
     * @param key The key to press with Windows key (e.g., "d" for Win+D)
     */
    private void pressWindowsKey(String key) {
	try {
	    Robot robot = new Robot();
	    int keyCode = KeyEvent.getExtendedKeyCodeForChar(Character.toUpperCase(key.charAt(0)));
	    robot.keyPress(KeyEvent.VK_WINDOWS);
	    robot.keyPress(keyCode);
	    robot.keyRelease(keyCode);
	    robot.keyRelease(KeyEvent.VK_WINDOWS);
	} catch (Exception e) {
	    System.err.println("Failed to press Windows key combination: " + e.getMessage());
	}
    }

    /**
     * Login to ECW system.
     * 
     * @throws InterruptedException
     * @throws AWTException
     */
    private void loginEcw() throws InterruptedException, AWTException {

	String user = "Pulaganti1";
	// press_hotkey('ctrl','l')
	Robot robot = new Robot();
	Screen screen = new Screen();

	// Press keys
	robot.keyPress(KeyEvent.VK_BACK_SPACE);
	robot.keyPress(KeyEvent.VK_BACK_SPACE);
	screen.type(
		"https://gancmdapp.ecwcloud.com/mobiledoc/jsp/webemr/index.jsp#/mobiledoc/jsp/webemr/webpm/claimLookup.jsp");

	sikuli.pressEnter();
	Thread.sleep(2000);
	System.out.println("Logging into ECW...");

	sikuli.clickType("username_ecw.png", user);
	Thread.sleep(2000);
	sikuli.click("ecw_login.png");
	sikuli.clickType("ecw_pass.png", "Bhar@2468");
	Thread.sleep(2000);

	sikuli.click("verifyHuman.png");
	Thread.sleep(1500);
	sikuli.click("ecw_login.png");
    }

    private void ctrLVC() throws AWTException {
	Robot robot = new Robot();
	robot.setAutoDelay(50);

	// Press keys
	robot.keyPress(KeyEvent.VK_CONTROL);
	robot.keyPress(KeyEvent.VK_ALT);
	robot.keyPress(KeyEvent.VK_V);
	robot.keyPress(KeyEvent.VK_C);

	// Release keys
	robot.keyRelease(KeyEvent.VK_C);
	robot.keyRelease(KeyEvent.VK_V);
	robot.keyRelease(KeyEvent.VK_ALT);
	robot.keyRelease(KeyEvent.VK_CONTROL);
    }
}
