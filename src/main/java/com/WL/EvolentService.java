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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

		EvolentService evs = new EvolentService();
		isAuthVerified("91494901");
//	evs.saveFile();

//	RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_V);
	}

	public static String date = "";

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
			Thread.sleep(5000);
			RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_L);
			Thread.sleep(5000);
			sc.type("https://www.radmd.com/RadMD/Common/Login.aspx");

			Thread.sleep(2000);
			SikuliService.pressEnter();

//	    SikuliService.click("signin.png");
//	    SikuliService.click("Exam.png", 3);

			Thread.sleep(4000);
			SikuliService.anchorClickPercentage("username.png", 0, 5, 0, 0);
			Thread.sleep(2000);
			SikuliService.typeText("v_chapa1543");
			Thread.sleep(2000);
			SikuliService.anchorClickPercentage("password.png", 0, 5, 0, 0);
			Thread.sleep(2000);
			SikuliService.typeText("Welcome@2027");
			Thread.sleep(2000);

			SikuliService.click("login.png");
			// Show a permanent snackbar icdCodes
Ke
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
			SikuliService.click("printDumy.png");
			SikuliService.click("saveChrome.png");
			Thread.sleep(5000);
			SikuliService.pressEnter();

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

	static boolean verify(String memid) throws InterruptedException, IOException {
		SikuliService sk = new SikuliService();
		Thread.sleep(3000);
		sk.click("navinet/healthplan.png");
		Thread.sleep(6000);
		SikuliService.anchorClickPercentage("myplans.png", 0, 0, 0, 8);
		Thread.sleep(2000);
		sk.click("navinet/eligibility.png");
		Thread.sleep(3000);
		sk.typeText(memid);

		Thread.sleep(2000);
		sk.pressEnter();

		Thread.sleep(4000);

		if (sk.click("navinet/active.png", 5)) {
			System.out.println(" active");
			return true;
		} else {

			ScreenshotService screenshotService = new ScreenshotService();
			String screenshotclaim = screenshotService.takeScreenshot("active", 1, 42, 20, 4.67);

			LLMService lm = new LLMService();

			LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
			Map<String, Object> rowdetails = ls.readImageToJson("screenshots/active.png");
			System.out.println(rowdetails);

			System.out.println(rowdetails);
			System.out.println("=================================");

			System.out.println(rowdetails.get("text_elements"));
			Map<String, String> str = (Map<String, String>) rowdetails.get("text_elements");

			System.out.println(str.get("text"));

			Pattern pattern = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
			Matcher matcher = pattern.matcher(str.get("text"));

			// Find and print the date
			if (matcher.find()) {
				date = matcher.group();

				System.out.println("Extracted Date: " + date);
			} else {
				System.out.println("No date found.");
			}
			return false;
		}

	}

	public static boolean isAuthVerified(String query) {
		try {
			date = "";
			PopUp.showSnackbarOn(" Agent : Checking the Auth required/not", PopUp.StatusType.WARNING);

			log.info("query {} ", query);
			SikuliService sk = new SikuliService();
			if (sk.isElementDisplayed("navinettab.png")) {

				log.info(" tab opened");
				sk.click("navinettab.png");

			} else {
				Screen sc = new Screen();

				RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_T);
				Thread.sleep(5000);
				sc.type("https://identity.navinet.net/Account/Login");

				Thread.sleep(2000);
				SikuliService.pressEnter();
				Thread.sleep(4000);
//				sk.typeText("kvenkatesh57");
				Thread.sleep(2000);

				RobotUtil.hotKey(KeyEvent.VK_TAB);
				Thread.sleep(2000);
//				sk.typeText("Demonslayer@2027!");
				Thread.sleep(2000);
				SikuliService.pressEnter();

			}

			return verify(query);

		} catch (Exception e) {
			// TODO: handle exception
		}
		return false;
	}
}
