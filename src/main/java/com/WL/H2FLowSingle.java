package com.WL;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.formula.functions.Today;
import org.sikuli.script.Location;
import org.sikuli.script.Mouse;
import org.sikuli.script.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.WL.core.SikuliService;
import com.WL.util.FileUtil;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.SendEmail;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;

public class H2FLowSingle {
	public static LinkedHashMap<String, String> ExcelObj = new LinkedHashMap<String, String>();

	private static final Logger log = LoggerFactory.getLogger(EvolentService.class);
	public static Map<String, String> DataMap = new HashMap<String, String>();
	static Date d = new Date();
	static SimpleDateFormat f = new SimpleDateFormat("MM-dd-yyyy");
	static String date = f.format(d);
	static String fileName = "H2-" + date;

	public static void main(String[] args) throws IOException, Exception {
		// TODO Auto-generated method stub
		Map<String, String> data = new LinkedHashMap<String, String>();
//	data.put("Patient Name", "Tinti,Matthew");
//	data.put("DOB", "06/11/1971");
//	data.put("address", "173 Middle Street");
//	data.put("cpt1", "73718");
//	data.put("npi", "1689026023");
//	data.put("provNpi", "1386680593");
//	data.put("icd", "M25.561");
//	data.put("description", "Pain in right knee");

		data.put("Patient Name", "Wythe,Charity");
		data.put("DOB", "02/02/1978");
		data.put("address", "173 Middle Street");
		data.put("cpt1", "45378");
		data.put("npi", "1710942354");
		data.put("provNpi", "1386680593");
		data.put("icd", "Z12.11");
		data.put("description", "Pain in right knee");
		H2FLowSingle flow = new H2FLowSingle();
		try {
			Thread.sleep(3000);
//	    login();L1-B20261006154604875L1-B20261006154604875

//	    https://www1.radmd.com/
//	    Services.dotask(data);
//	    flow.executeFlow();
		} catch (InterruptedException e) {
			System.err.println("Flow interrupted: " + e.getMessage());
			e.printStackTrace();
		}
	}

	void goforInventory() throws InterruptedException {
		SikuliService sk = new SikuliService();
		sk.click("meditechWeb.png", 3);
		sk.click("mediechTab");
		EvolentService.login();
		sk.click("mediechTab");

		sk.waitUntilLoad("Signon.png");
		sk.anchorDoubleClickPercentage("/job.png", 0, 10, 0, 0);
		Thread.sleep(2000);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
		sk.typeText("h2 auth");
		Thread.sleep(2000);
		RobotUtil.pressTab();

		try {
			sk.click("Signon.png", 2);
		} catch (Exception e) {
			// TODO: handle exception
		}

		Thread.sleep(2000);
		sk.click("plus.png", 3);

		Thread.sleep(2000);

		sk.click("wmcimaging.png");

//		SikuliService.waitUntilLoad("insurance.png");
		Thread.sleep(2000);

		Thread.sleep(3000);
	}

	public void executeFlow(H2HandlerThread2 thread2) throws InterruptedException, Exception, IOException {
		System.out.println(" started");
		LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
//	SendEmail.StartMail("started");
		ScreenshotService screenshotService = new ScreenshotService();

		SikuliService sk = new SikuliService();
		if (!sk.isElementDisplayed("mediechTab.png")) {

			sk.click("mediechTab", 5);
		}
		sk.click("mediechTab");
		EvolentService.login();
		sk.click("mediechTab");
//	SikuliService.click("insurance.png");

//	Services.criteria();

//	SikuliService.waitUntilLoad("NameDOB.png");

//		goforInventory();
		H2Service h2 = new H2Service();

		List<String> trackingNums = List.of("L1-B20261012105623206", "L0-B20261012105726678", "L1-B20261013110120060",
				"L1-B20261013122452219");
		for (String trackNum : trackingNums) {

			sk.click("editauth.png");

			ExcelObj = new LinkedHashMap<String, String>();
			DataMap = new HashMap<String, String>();

//		DataMap.put("trackNum", trackNum);

//	    SikuliService.click("Authorizaton&referral.png");
			h2.singleMode(trackNum);

			screenshotService.takeScreenshot("editAuth", 0, 19, 91, 8.67);
			Thread.sleep(3000);
			PopUp.showSnackbarOn(" Agent : extracting patient details.", PopUp.StatusType.WARNING);
			Map<String, Object> details = ls.extractEditAuthDataAndSave("screenshots/editAuth.png",
					"resources/jsonfolder/editAuth.json");
			// Step 2: Read table data as object (easier approach)
			System.out.println(details);
			ExcelObj.put("Patient Name", details.get("patient_name") + "");
			ExcelObj.put("DOB", details.get("dob") + "");
			ExcelObj.put("Current Status", details.get("status") + "");
			ExcelObj.put("Auth/Referral Type", details.get("auth_type") + "");
			// Step 2: Read table data as object (easier approach)
			System.out.println(details);
			Map<String, Object> data = new LinkedHashMap<String, Object>();

			data.putAll(details);

			Map<String, String> facility = h2.getNPiTax();
			log.info("facility", facility);
			ExcelObj.put("Ref Location", facility.get("location"));
//	    data.putAll(facility);
			data.put("provNpi", facility.get("npi"));
			System.out.println("======");
			System.out.println(data);

			// SikuliService.anchorClickPercentage("provider.png", 0, 25.5, 0, 0);
			SikuliService.anchorClickPercentage("referedTo.png", 0, 14, 0, 11);
			SikuliService.anchorClickPercentage("referedTo.png", 0, 14, 0, 11);

			Thread.sleep(3000);
			SikuliService.click("downArrow.png");
			SikuliService.waitUntilLoad("MISProviderLookup.png");
			// diagnosisData
			Thread.sleep(2000);
			PopUp.showSnackbarOn(" Agent : extracting details.", PopUp.StatusType.WARNING);

			screenshotService.takeScreenshot("providerInfo", 21, 21, 63, 59);

			Map<String, Object> providerInfo = ls.extractProviderInfoAndSave("screenshots/providerInfo.png",
					"resources/jsonfolder/providerInfo.json");
			// Step 2: Read table data as object (easier approach)
			System.out.println(details);

//	Map<String, String> proivider = new LinkedHashMap<String, String>();
			ExcelObj.put("Attending Provider", providerInfo.get("name") + "");
			ExcelObj.put("Worked Date", date);
			PopUp.showSnackbarOff();
			data.put("npi", providerInfo.get("npi_number"));
			data.put("address", providerInfo.get("address_line"));

			SikuliService.click("cancel.png");
			Thread.sleep(2000);
			sk.doubleClick("detailsTab.png");
			Thread.sleep(3000);

			String screenshotclaim = screenshotService.takeScreenshot("detailsTab", 5, 40, 80, 20.67);

			// just get map
			Map<String, Object> tab = ls.getDetailsTabAndSave("screenshots/detailsTab.png",
					"resources/jsonfolder/detailsTab.json");

			// print + save

			// access the pending row
			try {
				List<Map<String, Object>> scheduled = (List) tab.get("scheduled");
				data.put("Scheduledstatus", scheduled.get(0).get("status"));

			} catch (Exception e) {
				// TODO: handle exception
			}

			SikuliService.click("codes.png");

			SikuliService.waitUntilLoad("diagnosisData.png");
			Thread.sleep(2000);
			screenshotService.takeScreenshot("codes", 7, 25, 77, 56);

			PopUp.showSnackbarOn(" Agent : extracting codes.", PopUp.StatusType.WARNING);

			Map<String, Object> codesdetails = ls.extractCodesDataAndSave("screenshots/codes.png",
					"resources/jsonfolder/codes.json");

			// Step 2: Read table data as object (easier approach)
			System.out.println(details);

			Map<String, Object> diagnosis_data = (Map<String, Object>) codesdetails.get("diagnosis_data");
			List<Object> icdList = (List<Object>) diagnosis_data.get("codes");

			Map<String, String> icdmap = (Map<String, String>) icdList.get(0);
			System.out.println(icdmap.get("code"));
			data.put("icd", icdmap.get("code"));
			data.put("icdDescription", icdmap.get("description"));
			List<Object> cptList = (List<Object>) codesdetails.get("hcpcs_cpt_codes");
			Map<String, String> cptmap = (Map<String, String>) cptList.get(0);
			System.out.println(cptmap.get("code"));
			String cpt = cptmap.get("code");

			PopUp.showSnackbarOff();

			data.put("cpt1", cptmap.get("code"));

//	SikuliService.click("cancel.png");

//	SikuliService.click("secondPortal.png");

			Thread.sleep(2000);
//	login();
//	    data.put("provNpi", npi);

			for (Map.Entry<String, Object> entry : data.entrySet()) {
				DataMap.put(entry.getKey(), String.valueOf(entry.getValue()));
			}

			System.out.println(data);
			System.out.println(DataMap);
			log.info(DataMap.toString());
			try {
				thread2.stopThread();
				System.out.println(" interrupted ");
			} catch (Exception e) {
				e.printStackTrace();
				// TODO: handle exception
			}
			boolean isAuthVerified = EvolentService.isAuthVerified(facility.get("pat_policy_number"));
			DataMap.put("pat_policy_number", facility.get("pat_policy_number"));

			if (!isAuthVerified) {

				h2.postComments(Result.NOAuthVerified, new HashMap<String, Object>(), DataMap);
				log.info("Auth not required  do upload");
				FileUtil.addRow(DataMap, "H2Output");
				continue;
			}

			boolean isAuthReq = EvolentService.isAuthRequired(cpt);
			if (isAuthReq) {
				SikuliService.click("2Tab.png");
				Services.dotask(DataMap);
			}

			else {
				SikuliService.click("2Tab.png");
				h2.upload();

				h2.postComments(Result.NoAuthReq, new HashMap<String, Object>(), DataMap);
				log.info("Auth not required  do upload");
				DataMap.put("status", "NoAuthReq");

			}

		}

	}

	static void createOrder() {
		ExcelObj.put("Patient Name", "");
		ExcelObj.put("DOB", "");
		ExcelObj.put("Current Status", "");
		ExcelObj.put("Auth/Referral Type", "");
		ExcelObj.put("Ref Location", "");
		ExcelObj.put("Attending Provider", "");
		ExcelObj.put("Eff Date", "");
		ExcelObj.put("Insurance", "");
		ExcelObj.put("Tracking_No", "");
		ExcelObj.put("Agent Name", "");
		ExcelObj.put("Notes", "");
		ExcelObj.put("Worked Date", "");
		ExcelObj.put("Login Details", "");
		ExcelObj.put("Action Taken", "");

	}

	static void saveFile() throws Exception {

		String[] headers = { "Patient Name", "DOB", "Current Status", "Auth/Referral Type", "Ref Location",
				"Attending Provider", "Eff Date", "Insurance", "Tracking_No", "Agent Name", "Notes", "Worked Date",
				"Login Details", "Action Taken" };

		FileUtil.create(fileName, headers);
		log.info("{}", ExcelObj);

		FileUtil.addRow(ExcelObj, fileName);

		FileUtil.PrintJson(ExcelObj, ExcelObj.get("Patient Name") + "_" + ExcelObj.get("DOS"));
		// PopUp.showSnackbarOn("Agent: " + fullName + "->" + ExcelObj.get("Work
		// Status"), PopUp.StatusType.WARNING);
		// Thread.sleep(1000);
		// PopUp.showSnackbarOff();
		String username = System.getProperty("user.name");
		System.out.println(username);

		Thread.sleep(1000);
	}

//	@Override
//	public void run() {
//		// TODO Auto-generated method stub
//		H2FLow flow = new H2FLow();
//		try {
//			flow.executeFlow();
//		} catch (Exception e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//	}
}
