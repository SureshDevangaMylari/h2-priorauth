package com.WL;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.sikuli.script.App;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.WL.core.SikuliService;
import com.WL.util.PopUp;
import com.WL.util.ScreenshotService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class H2Service {
	SikuliService sk = new SikuliService();
//    https://ads.avhnh.org/portal/webclient/#/launchitems

	void loginApp() throws InterruptedException {
		SikuliService sk = new SikuliService();
		// login-btn-med

		if (!sk.isElementDisplayed("Omnissa.png")) {

			App.open("C:\\Program Files\\Omnissa\\Omnissa Horizon Client\\horizon-client.exe");
			sk.doubleClick("ads.avnh.png");

//	    sk.doubleClick("ads.avnh.png");

			Thread.sleep(2000); // keepUsingPass

//	    sk.doubleClick("logon.png");
//	    sk.doubleClick("keepUsingPass.png");
			Thread.sleep(3000);
			sk.doubleClick("login-btn-med.png", 3);
			Thread.sleep(3000);
			sk.doubleClick("GeneralPool.png",4);
//	SikuliService.doubleClick("meditechWeb.png");
			sk.click("Signon.png", 5);

			sk.click("fullScreen.png");
			Thread.sleep(1000);
			sk.click("maximize.png");
			Thread.sleep(5000);
			sk.click("meditechWeb.png");
		}
	}

	void singleMode(String num) throws InterruptedException {

		sk.doubleClick("singleMode.png");
		Thread.sleep(2000);

		SikuliService.anchorClickPercentage("patientIdentifier.png", 0, 5, 0, 0);
		SikuliService.typeText(num);
		Thread.sleep(2000);
		SikuliService.pressEnter();
	}

//    PlaywrightService ps = new PlaywrightService(page);
	// no need now we have to with the application

	// tejas.sagar@northcountryhealth.org $ocHoj1Fogoa
	// Adarsh.Sundarraj@northcountryhealth.org	5okwoharfOv"
	void login(Page page) throws Exception {
		PlaywrightService ps = new PlaywrightService(page);
		page.navigate("https://ads.avhnh.org/portal/webclient/#/desktop");

		ps.click(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("NCH Email Address")), "");

		ps.fill(null, null, null);
		page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("NCH Email Address"))
				.fill("tejas.sagar@northcountryhealth.org");
		page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Next")).click();
		page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Password")).fill("$ocHoj1Fogoa");
		page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Log in")).click();

		page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Skip for now")).click();

//		ps.fill(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("User Name")), "tejas.sagarrao",
//				"sending username");
//		ps.fill(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Password")), "QCS*K2@z",
//				"sending password ");
//		ps.click(page.locator("#RememberMe_S_D"), "clicking the remeber me");
//		ps.click(page.locator("span").filter(new Locator.FilterOptions().setHasText("Log On")), "cliciin gthe login");
	}

	// checks the provider expired or not

	void gotoWorklist() {

//       
	}

	/**
	 * Scroll through the worklist and click on each payer name if present on
	 * screen.
	 *
	 * This method will attempt to find the visible text node for each payer name by
	 * using Playwright's text locator. It scrolls the window gradually when the
	 * name is not found or not visible, because Ctrl+F is not available in this
	 * environment.
	 *
	 * @param page       Playwright Page instance
	 * @param payerNames list of payer names to search and click
	 * @throws InterruptedException if thread sleep is interrupted
	 */
	public Map<String, Boolean> clickPayerNames(List<String> payerNames) throws InterruptedException {
		// This implementation uses Sikuli (image-based) for finding and clicking payer
		// entries.
		// The 'page' parameter is unused but kept for API compatibility.
		Map<String, Boolean> results = new LinkedHashMap<>();

		if (payerNames == null || payerNames.isEmpty()) {
			System.out.println("No payer names provided.");
			return results;
		}

		for (String payer : payerNames) {
			System.out.println("Searching (image-based) for payer: " + payer);
			boolean clicked = false;
			int attempts = 0;

			// Convert payer display name to an expected image resource name.
			// e.g., "Aetna Inc" -> "Aetna_Inc" (Sikuli resolveImagePath will append .png)
			String imageKey = payer.trim().replaceAll("\\s+", "_");

			// Try multiple page-down attempts to find the image on screen
			while (!clicked && attempts < 60) {
				try {
					// Try a short click attempt (internal timeout)
					if (SikuliService.click(imageKey, 5)) {
						System.out.println("Clicked payer image: " + imageKey + " (for " + payer + ")");
						clicked = true;
						break;
					}
				} catch (Exception e) {
					// ignore and continue with scrolling
				}

				// If not found, scroll down the page using PAGE_DOWN via Robot
				try {
					SikuliService.pressHotkeyWithRobot(KeyEvent.VK_PAGE_DOWN);
					Thread.sleep(3000);
				} catch (Exception e) {
					// fallback: try a small mouse wheel using Playwright if available

				}

				Thread.sleep(300);
				attempts++;
			}

			if (!clicked) {
				System.out.println("Payer image not found after scrolling: " + payer + " (image: " + imageKey + ")");
			}
			if (clicked) {

			}

			results.put(payer, clicked);

			// Small pause between payers to allow UI to stabilize
			Thread.sleep(300);
		}

		return results;
	}

	private static final List<Map<String, String>> FACILITY_TABLE = new ArrayList<>();
	static {
		addFacility("UPPER CONNECTICUT VALLEY HOSPITAL", "UCVH", "1861489437", "20276210");
		addFacility("WEEKS MEDICAL CENTER", "WMC", "1265536718", "20222242");
		addFacility("ANDROSCOGGIN VALLEY HOSPITAL", "AVH", "1386680593", "20280367");
	}

	private static void addFacility(String name, String aliases, String npi, String tax) {
		Map<String, String> row = new LinkedHashMap<>();
		row.put("facility", name);
		row.put("aliases", aliases);
		row.put("npi", npi);
		row.put("tax", tax);
		FACILITY_TABLE.add(row);
	}

	// ── Core lookup ───────────────────────────────────────────────────────────

	@SuppressWarnings("unchecked")
	public static Map<String, String> lookupFacilityFromDetails(Map<String, Object> details) {
		Map<String, String> result = new LinkedHashMap<>();

		// Extract referred_to.location
		String location = "";
		Object referredTo = details.get("referred_to");
		if (referredTo instanceof Map) {
			Object loc = ((Map<String, Object>) referredTo).get("location");
			if (loc != null)
				location = loc.toString().trim();
		}
		result.put("location", location);

		System.out.println("Looking up facility for location: " + location);

		if (location.isEmpty()) {
			result.put("facility", "");
			result.put("npi", "");
			result.put("tax", "");
			System.out.println("Location is empty — no match possible.");
			return result;
		}

		String locationUpper = location.toUpperCase();

		for (Map<String, String> row : FACILITY_TABLE) {
			String facilityUpper = row.get("facility").toUpperCase();
			boolean matched = locationUpper.equals(facilityUpper) || locationUpper.contains(facilityUpper)
					|| facilityUpper.contains(locationUpper);

			if (!matched) {
				for (String alias : row.get("aliases").split(",")) {
					if (locationUpper.contains(alias.trim().toUpperCase())) {
						matched = true;
						break;
					}
				}
			}

			if (matched) {
				result.put("facility", row.get("facility"));
				result.put("npi", row.get("npi"));
				result.put("tax", row.get("tax"));
				System.out.println("==============================");
				System.out.println("Location : " + location);
				System.out.println("Facility : " + row.get("facility"));
				System.out.println("NPI      : " + row.get("npi"));
				System.out.println("TAX      : " + row.get("tax"));
				System.out.println("==============================");
				return result;
			}
		}

		// No match found
		result.put("facility", "");
		result.put("npi", "");
		result.put("tax", "");
		System.out.println("No facility match found for: " + location);
		return result;
	}

	Map<String, String> getNPiTax() {
		try {

			ScreenshotService screenshotService = new ScreenshotService();
			String screenshotclaim = screenshotService.takeScreenshot("details", 10, 30, 80, 40.67);

			LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
			Map<String, Object> details = ls.extractDetailsDataAndSave("screenshots/details.png",
					"resources/jsonfolder/details.json");

			Map<String, String> facilityInfo = lookupFacilityFromDetails(details);

			System.out.println("\n=== FULL DETAILS + FACILITY INFO ===");
			System.out.println("Insurance    : " + details.get("insurance"));
			System.out.println("Referral Type: " + details.get("referral_type"));
			System.out.println("Status       : " + details.get("status"));
			System.out.println("Tracking Num : " + details.get("tracking_num"));
			System.out.println("Location     : " + facilityInfo.get("location"));
			System.out.println("Facility     : " + facilityInfo.get("facility"));
			System.out.println("NPI          : " + facilityInfo.get("npi"));
			System.out.println("TAX          : " + facilityInfo.get("tax"));

			facilityInfo.put("pat_policy_number", details.get("pat_policy_number") + "");
			return facilityInfo;
		} catch (Exception e) {
			// TODO: handle exception
		}
		return null;
	}

	static void upload() throws InterruptedException {
		SikuliService sk = new SikuliService();

		sk.click("mediechTab.png");
		sk.doubleClick("scanning.png");
		Thread.sleep(2000);
		sk.doubleClick("upload/upload.png", 2);
		sk.anchorClickPercentage("/upload/document.png", 0, 5, 0, 0);
		Thread.sleep(1000);
		sk.typeText("-ins");
		Thread.sleep(1000);
		sk.pressEnter();

		Thread.sleep(1000);
		sk.doubleClick("upload/upload.png");

		sk.anchorDoubleClickPercentage("/upload/today.png", 0, 0, 0, 02);

		Thread.sleep(2000);
		sk.pressEnter();
		Thread.sleep(2000);
		sk.click("/upload/uploadBTN.png");
		Thread.sleep(1000);
		sk.click("/upload/ok.png", 5);
		Thread.sleep(2000);
		sk.click("/upload/back.png", 5);
	}

	static void postComments(Result AuthStatus, Map<String, Object> authInfo, Map<String, String> data)
			throws Exception {
		PopUp.showSnackbarOn(" Agent : Started posting Notes!!", PopUp.StatusType.WARNING);
		SikuliService.click("main.png", 5);
		String note = "";
		String status = "";
		SikuliService sk = new SikuliService();
		String comments = "As per the comment";
		LocalDate date = LocalDate.now();
		DateTimeFormatter formater = DateTimeFormatter.ofPattern("MM/dd/yyy");
		String today = formater.format(date);
		if (AuthStatus.equals(Result.NoAuthReq)) {
			note = "No Auth Required";
			status = "Not App";
			comments = "As per review in Meditech Auth was not initiated. Verified in Amerihealth Auth look up tool. Found "
					+ data.get("cpt1") + " and DX " + data.get("icd")
					+ " Auth is not required. Hence uploaded document in Meditech under scanning tab.";
		}

		else if (AuthStatus.equals(Result.NOAuthVerified)) {
			note = "No Auth Required";
			status = "Customer Service Urgent";
			comments = "As per Meditech, AmeriHealth listed as Primary. Checked eligibility in Navinet found policy is termed on "
					+ EvolentService.date
					+ " and no other insurance found. Hence moved to Customer Support Urgent to contact patient for active insurance.";

		} else

		{

			if (AuthStatus.equals(Result.Approved)) {
				note = "Auth Required";
				status = "Approved";
				comments = "As per Meditech auth was initiated under for CPT" + data.get("cpt1") + " and DX "
						+ data.get("icd") + " through Evolent portal & case got approved under Auth # "
						+ authInfo.get("auth_num") + " & valid from " + authInfo.get("validity_start") + " - "
						+ authInfo.get("validity_end") + " Hence uploaded document in chart.";
			} else if (AuthStatus.equals(Result.InProcess)) {
				note = "Auth Required";
				status = "Pending Auth under Review";
				comments = "Upon checking Meditech, found auth was initiated at " + today + " for the CPT code "
						+ data.get("cpt1") + " and Dx " + data.get("icd")
						+ " through Evolent portal, Checked in Evolent portal under the tracking# , found the auth is still in review. therefore need to allow some more time for processing the auth and follow up is required.";
			}

			sk.anchorDoubleClickPercentage("/post/authNum.png", 0, 5, 0, 0);
			Thread.sleep(1500);
			sk.typeText(authInfo.get("auth_num") + "");

			sk.anchorDoubleClickPercentage("/post/effectiveDate.png", 0, 5, 0, 0);
			Thread.sleep(1500);
			sk.typeText(authInfo.get("validity_start") + "");

			sk.anchorDoubleClickPercentage("/post/expirationDate.png", 0, 5, 0, 0);
			Thread.sleep(1500);
			sk.typeText(authInfo.get("validity_end") + "");

		}

		H2FLow.ExcelObj.put("Notes", comments);
//status
		sk.anchorDoubleClickPercentage("/post/status.png", 0, 10, 0, 0);
		Thread.sleep(2000);
		sk.anchorDoubleClickPercentage("/post/status.png", 0, 10, 0, 0);
		sk.typeText(status);
		Thread.sleep(2000);
		sk.pressEnter();
		Thread.sleep(1000);
		sk.pressEnter();
		Thread.sleep(3000);

		// status reason
		if (AuthStatus.equals(Result.NOAuthVerified)) {

			sk.anchorDoubleClickPercentage("/post/statusReason.png", 0, 10, 0, 0);
			Thread.sleep(2000);
			sk.typeText("customer service contact");
			Thread.sleep(2000);
			sk.pressEnter();
			Thread.sleep(1000);
			sk.pressEnter();
			Thread.sleep(3000);

		}

		sk.click("/post/notes.png");
		Thread.sleep(2000);
		sk.click("/post/newNote.png");
		sk.anchorClickPercentage("/post/subject.png", 0, 4, 0, 0);
		Thread.sleep(1000);
		sk.typeText(note);
		sk.pressEnter();
		sk.click("/post/cannedText.png");
		Thread.sleep(1000);
		sk.click("/post/generalCanned.png");
		Thread.sleep(2000);
		sk.anchorClickPercentage("/post/comments.png", 0, 4, 0, 0);

		// standard comment
		Thread.sleep(2000);

		sk.typeText(": ");
		sk.typeText(comments);

		sk.click("/post/ok.png", 5);

		sk.click("save.png", 5);
		PopUp.showSnackbarOn(" Agent : Completed", PopUp.StatusType.SUCCESS);

	}

	public static void main(String[] args) throws InterruptedException, IOException {
		Map<String, String> data = new LinkedHashMap<String, String>();
		SikuliService sk = new SikuliService();
		App.open("C:\\Program Files\\Omnissa\\Omnissa Horizon Client\\horizon-client.exe");
		try {
			Thread.sleep(3000);
//   	    upload();
//   	    postComments("notPrior");

		} catch (Exception e) {
			// TODO: handle exception
		}

	}

}
