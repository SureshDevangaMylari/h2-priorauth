package com.WL;

import java.awt.AWTException;
import java.awt.Dimension;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.Map;

import org.sikuli.hotkey.Keys;
import org.sikuli.script.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.WL.core.SikuliService;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;

public class EvolentService {
    private static final Logger log = LoggerFactory.getLogger(EvolentService.class);

    public static void main(String[] args) throws InterruptedException {
	Thread.sleep(3000);
	isAuthRequired("54065");
	EvolentService evs = new EvolentService();

//	evs.saveFile();

//	RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_V);
    }

    static boolean isAuthRequired(String query) {
	try {
	    PopUp.showSnackbarOn(" Agent : Checking the Auth required/not", PopUp.StatusType.WARNING);

	    log.info("query {} ", query);
	    SikuliService sk = new SikuliService();
	    if (sk.isElementDisplayed("lookUpTab.png")) {

		log.info(" tab opened");
		sk.click("lookUpTab.png");

	    } else {
		Screen sc = new Screen();

		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_T);
		Thread.sleep(2000);
		sc.type("https://www.amerihealthcaritasla.com/provider/resources/prior-authorization-lookup");

		Thread.sleep(2000);
		SikuliService.pressEnter();
		Thread.sleep(4000);
		sk.click();
		Thread.sleep(2000);

		RobotUtil.hotKey(KeyEvent.VK_PAGE_DOWN);
	    }
	    sk.anchorDoubleClickPercentage("enterCPT.png", 0, 0, 0, 3.5);
	    Thread.sleep(2000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
	    Thread.sleep(1000);
	    RobotUtil.hotKey(KeyEvent.VK_DELETE);
	    sk.typeText(query);
	    Thread.sleep(2000);
	    SikuliService.pressEnter();
	    Thread.sleep(5000);
	    sk.anchorDoubleClickPercentage("enterCPT.png", 0, 0, 0, 10);

	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
	    try {
		Thread.sleep(500);
		// wait for select all
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C); // copy once is enough
		Thread.sleep(500); // wait for clipboard to be written
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C); // //
	    } catch (InterruptedException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	    }
	    String value;
	    sk.click();
	    Thread.sleep(1000);
	    Robot robot = new Robot();

	    Dimension d = Toolkit.getDefaultToolkit().getScreenSize();

	    // LEFT BOTTOM CORNER
	    robot.mouseMove(0, d.height - 1);

	    System.out.println("Moved to left bottom corner");
	    Thread.sleep(3000);
	    // ---------------- READ CLIPBOARD ----------------
	    Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

	    Transferable data1 = clipboard.getContents(null);

	    String copiedText = "";
	    try {

		if (data1 != null && data1.isDataFlavorSupported(DataFlavor.stringFlavor)) {

		    copiedText = (String) data1.getTransferData(DataFlavor.stringFlavor);
		}
	    } catch (Exception e) {
		// TODO: handle exception
	    }
	    // ---------------- PRINT ----------------
	    System.out.println("Copied Text = " + copiedText);
	    PopUp.showSnackbarOn(" Agent : Verified", PopUp.StatusType.SUCCESS);

	    if (copiedText.contains("No, prior authorization is not required ")) {
		log.info("aut not required");
		EvolentService evs = new EvolentService();
		evs.saveFile();
		return false;
	    } else {
		log.info("aut required");
		return true;
	    }

	} catch (Exception e) {
	    // TODO: handle exception
	}
	return false;
    }

    public static void clearClipboard() {

	StringSelection emptySelection = new StringSelection("");

	Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

	clipboard.setContents(emptySelection, null);

	System.out.println("Clipboard cleared");
    }

    static void login() throws InterruptedException {
	PopUp.showSnackbarOn(" Agent : logining evolent portal,,,", PopUp.StatusType.WARNING);

	Screen sc = new Screen();
	SikuliService sk = new SikuliService();
	clearClipboard();
//	sk.isElementDisplayed("2Tab.png");
	if (sk.isElementDisplayed("2Tab.png")) {

	    log.info(" tab opened");
//	    sk.click();
	} else {

	    Thread.sleep(2000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_T);
	    Thread.sleep(2000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_L);
	    Thread.sleep(2000);
	    sc.type("https://www1.radmd.com/");

	    Thread.sleep(2000);
	    SikuliService.pressEnter();

	    SikuliService.click("signin.png");
	    SikuliService.click("Exam.png", 3);

	    Thread.sleep(4000);
	    SikuliService.anchorClickPercentage("username.png", 0, 5, 0, 0);
	    Thread.sleep(2000);
	    SikuliService.typeText("Kiran0633");
	    Thread.sleep(2000);
	    SikuliService.anchorClickPercentage("password.png", 0, 5, 0, 0);
	    Thread.sleep(2000);
	    SikuliService.typeText("August@2026!");
	    Thread.sleep(2000);

	    SikuliService.click("login.png");
	    // Show a permanent snackbar icdCodes

	    try {
		SikuliService.click("login-ok");

	    } catch (Exception e) {
		// TODO: handle exception
		SikuliService.click("login-ok", 1);
	    }

	    sk.doubleClick("Exam.png");
	}
	PopUp.showSnackbarOff();

    }

    void saveFile() {

	try {

	    SikuliService.click();
	    Thread.sleep(1500);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_P);
	    Thread.sleep(4000);

	    SikuliService.click("saveChrome.png");
	    Thread.sleep(2000);
	    SikuliService.click("saveFile.png");

	    SikuliService.click("Yes.png", 3);
	} catch (InterruptedException e) {
	    // TODO Auto-generated catch block
	    e.printStackTrace();
	}

    }

    Map<String, Object> getAuthDetails() throws IOException, InterruptedException, AWTException {
	PopUp.showSnackbarOn(" Agent : extracting Auth Details", PopUp.StatusType.SUCCESS);

	ScreenshotService screenshotService = new ScreenshotService();
	String screenshotclaim = screenshotService.takeScreenshot("authInfomation", 5, 20, 80, 70.67);

	LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());

	Map<String, Object> auth = ls.getAuthInformationAndSave("screenshots/authInfomation.png",
		"resources/jsonfolder/authInfo.json");
	System.out.println(auth.get("current_status")); // Approved
	System.out.println(auth.get("validity_start")); // 5/11/2026
	System.out.println(auth.get("validity_end")); // 7/10/2026
	System.out.println(auth.get("auth_num")); // NIA26NH03630
	
	H2FLow.DataMap.put("", screenshotclaim);

	if (!auth.get("current_status").toString().equals("Approved")) {
	    SikuliService.click();
	    Thread.sleep(2000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
	    try {
		Thread.sleep(500);
		// wait for select all
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C); // copy once is enough
		Thread.sleep(500); // wait for clipboard to be written
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_C); // //
	    } catch (InterruptedException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	    }
	    String value;
	    SikuliService.click();
	    Thread.sleep(1000);
	    Robot robot = new Robot();

	    Dimension d = Toolkit.getDefaultToolkit().getScreenSize();

	    // LEFT BOTTOM CORNER
	    robot.mouseMove(0, d.height - 1);

	    System.out.println("Moved to left bottom corner");
	    Thread.sleep(3000);
	    // ---------------- READ CLIPBOARD ----------------
	    Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

	    Transferable data1 = clipboard.getContents(null);

	    String copiedText = "";
	    try {

		if (data1 != null && data1.isDataFlavorSupported(DataFlavor.stringFlavor)) {

		    copiedText = (String) data1.getTransferData(DataFlavor.stringFlavor);
		}
	    } catch (Exception e) {
		// TODO: handle exception
	    }
	    // ---------------- PRINT ----------------
	    System.out.println("Copied Text = " + copiedText);
	    Map<String, Object> result = ls.getTrackingId(copiedText);
	    auth.putAll(result);

	}
	PopUp.showSnackbarOff();
	return auth;

    }

}
