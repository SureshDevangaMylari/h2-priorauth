package com.WL;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.sikuli.script.Screen;

import com.WL.core.SikuliService;
import com.WL.util.NotepadService;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.SikuliUtil;
import com.WL.util.TextService;
import com.automation.ai.EligibilityReader;
import com.automation.ai.SmartImageReader;

public class OneSourceService {
    static SikuliService sikuli = new SikuliService();
    static SikuliUtil sk = new SikuliUtil();

    public static void main(String[] args) throws InterruptedException {
	try {
	    Thread.sleep(3000);
	} catch (Exception e) {
	    // TODO: handle exception
	}

	// TODO Auto-generated method stub
	String[] insurInfo = getInsurance("Aetna Life Insurance Company");
	System.out.println(insurInfo[0]);
	System.out.println(insurInfo[1]);
//{claimNo=63589, subscriberNo=3030441950Z, dob=02/23/2002, name=Hunt, Douglas, insuranceName=UNITED HEALTH CARE}
//{claimNo=5671, subscriberNo=W231572252, dob=05/22/1969, name=YATTEAU, Rachel, insuranceName=Aetna Life Insurance Company}
// {claimNo=63584, subscriberNo=STHB080W1019, dob=07/15/1982, name=Peer, Geoffrey, insuranceName=Blue Cross and Blue Shield of GA}

	HashMap<String, String> data = new HashMap<String, String>();
//	data.put("dob", "05/22/1969");
//	data.put("name", "YATTEAU, Rachel");
//	data.put("insuranceName", "Aetna Life Insurance Company");
//	data.put("subscriberNo", "W231572252");

	data.put("dob", "09/29/1994");
	data.put("name", "HAIGLER, DIAMOND");
	data.put("insuranceName", "Ambetter");
	data.put("subscriberNo", "U7182358801");
	Map<String, Object> eligible = checkEligibile(data);

    }

    public static void login() {
	try {
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
	    Thread.sleep(2000);
	    String url = "https://onesource.passporthealth.com/_members/Home/Login.aspx";

	    sikuli.clickType("onesourceLogin.png", "BPulaganti");
	    Thread.sleep(2000);

	    sikuli.click("oneSourceNext.png");

	    Thread.sleep(2000);
	    sikuli.clickType("onesourceLogin.png", "Waterlabs@2025");
	    sikuli.click("onesource_signin.png");
	    Thread.sleep(2000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
	    Thread.sleep(2000);

//	Waterlabs@2025	
	} catch (Exception e) {
	    // TODO: handle exception
	}

    }

    public static Map<String, Object> checkEligibile(HashMap<String, String> data) {
	System.out.println(" data " + data);
	try {
	    String[] insurInfo = getInsurance(data.get("insuranceName"));

	    String searchKeywod = data.get("insuranceName");
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
	    Thread.sleep(2000);
	    ScreenshotService screenshotService = new ScreenshotService();
	    sikuli.click("onesource_eligibility.png");
	    Thread.sleep(2000);
	    try {
		sikuli.clickType("aetnaSearch.png", insurInfo[0]);
	    } catch (Exception e) {
		// TODO: handle exception
		NotepadService.storeMessage("Agent : no cross walk for the " + data.get("insuranceName"));
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
		return null;
	    }
	    Thread.sleep(1000);
	    sikuli.pressEnter();
	    Thread.sleep(1000);

	    sikuli.click(insurInfo[1]);
	    Thread.sleep(2000);

	    try {

		sikuli.anchorClickPercentage("npi.png", 0, 15, 0, 0, 5);
		Thread.sleep(1000);
		sikuli.typeText("met");
		Thread.sleep(1000);
		sikuli.pressEnter();
		Thread.sleep(1000);

	    } catch (Exception e) {
		// TODO: handle exception
	    }
	    Thread.sleep(1000);
	    if (sikuli.isElementDisplayed("onesource_subId.png")) {
		sikuli.anchorClickPercentage("onesource_subId.png", 0, 10, 0, 0);

		Thread.sleep(1000);
		sikuli.typeText(data.get("subscriberNo"));
		Thread.sleep(1000);

	    } else {
		sikuli.anchorClickPercentage("memberID.png", 0, 10, 0, 0);
		Thread.sleep(1000);
		sikuli.typeText(data.get("subscriberNo"));
		Thread.sleep(1000);
	    }
	    String lname = data.get("name").split(",")[0].trim();
	    String fname = data.get("name").split(",")[1].trim();

	    if (sikuli.isElementDisplayed("onesource_lastname.png")) {
		Thread.sleep(1000);
		sikuli.anchorClickPercentage("onesource_lastname.png", 0, 10, 0, 0, 5);
		Thread.sleep(1000);
		sikuli.typeText(lname);
		Thread.sleep(1000);
		sikuli.anchorClickPercentage("onesource_firstname.png", 0, 10, 0, 0, 5);
		Thread.sleep(1000);
		sikuli.typeText(fname);
		Thread.sleep(2000);
		sikuli.anchorClickPercentage("onesource_patientDOB.png", 0, 10, 0, 0);
		Thread.sleep(1000);
		String dob = "";
//		if (insurInfo[0].equals("anthem")) {

//		    dob = "07/15/1982";
//		} else {
		dob = data.get("dob");
//		}
		sikuli.typeText(dob);
		Thread.sleep(2000);

	    } else {
		Thread.sleep(1000);
		sikuli.anchorClickPercentage("onesource_dob.png", 0, 15, 0, 0);
		Thread.sleep(1000);
		sikuli.typeText(data.get("dob"));
		Thread.sleep(1000);
		RobotUtil.hotKey(KeyEvent.VK_TAB);
	    }
	    if (sikuli.isElementDisplayed("onesource_relation.png")) {
		sikuli.anchorClickPercentage("onesource_relation.png", 0, 10, 0, 0);
		sikuli.typeText("self");
		RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
	    }
	    try {

	    } catch (Exception e) {
		// TODO: handle exception

	    }

	    try {

		TextService.anchorClick("Eligibility Coverage Type", 0, 10, 0, 0, 2);
		Thread.sleep(1000);
		sikuli.typeText("medical ");
		Thread.sleep(1000);
		RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
//		sikuli.pressEnter();
		Thread.sleep(1000);

	    } catch (Exception e) {
		// TODO: handle exception
	    }
	    Thread.sleep(1000);

	    System.out.println(" ================== " + sk.exists("BeginningDOS.png"));

//	 EndingDOS  //BeginningDOS
	    if (sk.click("BeginningDOS.png")) {
		System.out.println(" beginign is there");
//		 EndingDOS  //BeginningDOS
		SikuliService.anchorClickPercentage("BeginningDOS.png", 0, 10, 0, 0);
		Thread.sleep(1000);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
		Thread.sleep(1000);
		SikuliService.typeText(data.get("serviceDate") + "");
		SikuliService.anchorClickPercentage("EndingDOS.png", 0, 10, 0, 0);
		Thread.sleep(1000);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
		Thread.sleep(1000);
		SikuliService.typeText(data.get("serviceDate") + "");
	    } else {
		SikuliService.anchorClickPercentage("DOS.png", 0, 10, 0, 0);
		Thread.sleep(1000);
		RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
		Thread.sleep(1000);
		SikuliService.typeText(data.get("serviceDate") + "");
	    }
	    Thread.sleep(2000);
	    // onesource_firstname
	    sikuli.click("onesource_go.png");

	    Thread.sleep(2000);
	    Screen sc = new Screen();
	    sikuli.click("full.png");
	    Thread.sleep(1000);

	    PopUp.showSnackbarOn("Agent :analyzing the eligibility ...", PopUp.StatusType.WARNING);

	    Thread.sleep(1000);
	    String screenshot = screenshotService.takeScreenshot("eligibility", 37, 20, 40, 70);
	    Map<String, Object> result = SmartImageReader.readImageToJson(screenshot);
	    System.out.println(result);
	    // Step 2: Read table data as object (easier approach)
	    PopUp.showSnackbarOn("Agent :completed analysis ...", PopUp.StatusType.SUCCESS);
	    SikuliService.click("update\\mini.png");
	    String insrurance_type = TextService.readTextFromImage("update\\insuranceType.png", "right", 1, 350, 20);
	    result.put("insrurance_type", insrurance_type);
	    if (insrurance_type.isBlank()) {
		insrurance_type = TextService.readTextFromImage("update\\insuranceType2.png", "right", 1, 350, 20);
		result.put("insrurance_type", insrurance_type);

	    }
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
	    System.out.println(result);
	    PopUp.showSnackbarOff();
	    return result;

	} catch (Exception e) {
	    e.printStackTrace();
	    // TODO: handle exception
	}
	// onesource_print
	RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_TAB);
	return null;

    }

    public static String[] getInsurance(String ins) {

	Map<String, String[]> data = new HashMap<String, String[]>();
	data.put("Aetna Life Insurance Company", new String[] { "aetna", "aetnaTX.png" });
	data.put("UNITED HEALTH CARE", new String[] { "united", "onesource_united.png" });
	data.put("Blue Cross and Blue Shield of GA", new String[] { "anthem", "anthem.png" });
	data.put("BCBS OF TEXAS", new String[] { "anthem", "anthem.png" });
	data.put("AARP MEDICARE SUPPLEMENT PLAN", new String[] { "AARP", "AARP.png" });
	data.put("AETNA", new String[] { "AETNA", "aetna.png" });

	data.put("Aetna Medicare", new String[] { "AETNA", "aetna.png" });
	data.put("Alliant Health Plans Inc", new String[] { "Alliant Health Plans Inc", "Alliant Health Plans.png" });
	data.put("Allied Benefit Systems", new String[] { "Allied Benefit Systems", "Allied Benefit Systems.png" });
	data.put("Ambetter", new String[] { "Ambetter of Georgia", "Ambetter of Georgia" });
	data.put("AMERIGROUP", new String[] { "Amerigroup", "Amerigroup.png" });
	data.put("", new String[] { "", "" });
	data.put("caresource", new String[] { "CareSource", "CareSource.png" });
	data.put("CHAMPVA/VA-HAC", new String[] { "CHAMPVA", "CHAMPVA.png" });
	data.put("Clover Health", new String[] { "Clover Health", "Clover Health.png" });

	data.put("First Health", new String[] { "", "" });
	data.put("Georgia MedicaidGeorgia", new String[] { "Georgia", "georgia" });

	data.put("Golden Rule", new String[] { "Golden Rule", "Goldenrule" });

	data.put("Humana", new String[] { "Humana", "Humana" });
	data.put("Kaiser Health Plan", new String[] { "Kaiser Permanente of Georgia", "kaiserPermanenteof" });

	data.put("Medicare of Georgia  J10", new String[] { "Medicare A and B", "MedicareAandB" });
	data.put("Meritain Health", new String[] { "Meritain Health", "MeritainHealth" });

	data.put("oscar", new String[] { "oscar", "Oscar" });
	data.put("Peach State Health Plan", new String[] { "Peach State Health Plan", "PeachState Healthplan" });
	data.put("Surest", new String[] { "Surest", "Surest" });
	data.put("Tricare East", new String[] { "Tricare East", "Tricare East" });
	data.put("Tricare for Life", new String[] { "Tricare for Life", "Tricare for Life" });
	data.put("UMR", new String[] { "UMR Wausau", "UMR Wausau" });
	data.put("WebTPA", new String[] { "WEB-TPA", "WEB-TPA" });
	data.put("WELLCARE", new String[] { "WellCare", "WellCare" });
	data.put("", new String[] { "", "" });
	data.put("ANTHEM BCBS", new String[] { "anthem", "anthem.png" });

	data.put("", new String[] { "", "" });
//Aetna Better Health (TX)

//	return data.get(ins);

	return data.entrySet().stream()
		.filter(e -> e.getKey().replaceAll("\\s+", "").equalsIgnoreCase(ins.replaceAll("\\s+", "")))
		.map(Map.Entry::getValue).findFirst().orElse(null);
    }

    public static void updateInfo(Map<String, Object> eligible, HashMap<String, String> data)
	    throws InterruptedException {
	Map<String, String> searchCriteria = (Map<String, String>) eligible.get("searchCriteria");
	Map<String, String> subscriber = (Map<String, String>) eligible.get("subscriber");

	Map<String, String> dependent = null;
	Map<String, String> validateObj = new HashMap<String, String>();
	if (eligible.get("dependent") != null) {
	    dependent = (Map<String, String>) eligible.get("dependent");
	    System.out.println(dependent.get("name"));
	}
//	List<Map<String, String>> activeCoverage = (List<Map<String, String>>) eligible.get("activeCoverage");
	String insurance_type = eligible.get("insrurance_type") + "";
	System.out.println(subscriber.get("name"));

	validateObj.put("member_id_number", subscriber.get("member_id_number"));
	if (eligible.get("dependent") == null) {

	    System.out.println("claim is for subscriber ");
	    validateObj.put("name", subscriber.get("name"));
	    validateObj.put("group_number", subscriber.get("group_number"));
	    validateObj.put("date_of_birth", subscriber.get("date_of_birth"));
	    validateObj.put("sex", subscriber.get("sex"));
	    validateObj.put("relationship", subscriber.get("relationship"));
	} else {
	    try {
		System.out.println(" claim is for the dependendent");
		validateObj.put("name", dependent.get("name"));

		validateObj.put("group_number", dependent.get("group_number"));
		validateObj.put("date_of_birth", dependent.get("date_of_birth"));
		validateObj.put("sex", dependent.get("sex"));
		validateObj.put("relationship", dependent.get("relationship"));

	    } catch (Exception e) {
		validateObj.put("name", subscriber.get("name"));
		validateObj.put("group_number", subscriber.get("group_number"));
		validateObj.put("date_of_birth", subscriber.get("date_of_birth"));
		validateObj.put("sex", subscriber.get("sex"));
		validateObj.put("relationship", subscriber.get("relationship"));
		// TODO: handle exception

	    }

	}

	System.out.println("=================================\n" + validateObj);
//// validating 	

	TextService.doubleClickText(data.get("insuranceName"));
	Thread.sleep(3000);
	String text = TextService.readTextFromImage("update\\groupno.png", "right", 2.0, 200, 20);

	if (!text.equalsIgnoreCase(validateObj.get("group_number"))) {
	    System.out.println("update group number");
	    SikuliService.anchorClickPercentage("update\\groupno.png", 0, 10, 0, 0);
	    RobotUtil.hotKey(KeyEvent.VK_BACK_SPACE);
	    Thread.sleep(1000);
	    SikuliService.typeText(validateObj.get("group_number"));
	}
	String subid = validateObj.get("member_id_number");
	if (!subid.equalsIgnoreCase(data.get("subscriberNo"))) {
//	    subnos
	    System.out.println(" update");
	    System.out.println("update member_id_number");
	    SikuliService.anchorClickPercentage("update\\subno.png", 0, 10, 0, 0);
	    RobotUtil.hotKey(KeyEvent.VK_BACK_SPACE);
	    Thread.sleep(1000);
	    SikuliService.typeText(validateObj.get("member_id_number"));
	}

	String relation = TextService.readTextFromImage("update\\relationship.png", "right", 5.0, 200, 20).trim();
	System.out.println("relation " + relation);
	if (validateObj.get("relationship") != null && !relation.contains(validateObj.get("relationship"))) {

	    SikuliService.anchorClickPercentage("update\\relationship.png", 0, 7, 0, 0);
	    Thread.sleep(1000);
	    TextService.doubleClickText(validateObj.get("relationship"));
	    SikuliService.click("update\\ok.png");
	    Thread.sleep(1000);
	    SikuliService.click("update\\yes.png", 5);

	}

	Thread.sleep(1000);
	String sourceofpayment = TextService.readTextFromImage("update\\sourcepayment.png", "right", 7.0, 300, 20)
		.trim();
	System.out.println(sourceofpayment);
	System.out.println(" insurcance from one \n" + insurance_type);
//	SikuliService.click("update\\info.png");
	if (!sourceofpayment.contains(insurance_type)) {
	    try {

		Map<String, String> nameToCodeMap = new HashMap<>();

		nameToCodeMap.put("ANSI-Central Certification", "10");
		nameToCodeMap.put("ANSI-Other Non-Federal Programs", "11");
		nameToCodeMap.put("ANSI-Preferred Provider Organization (PPO)", "12");
		nameToCodeMap.put("ANSI-Point of Service (POS)", "13");
		nameToCodeMap.put("ANSI-Exclusive Provider Organization (EPO)", "14");
		nameToCodeMap.put("ANSI-Indemnity Insurance", "15");
		nameToCodeMap.put("ANSI-Health Maintenance Organization (HMO)", "16");
		nameToCodeMap.put("ANSI 5010-Dental Maintenance Organization", "17");
		nameToCodeMap.put("ANSI_Self-pay", "09");

		nameToCodeMap.put("ANSI-Automobile Medical", "AM");
		nameToCodeMap.put("ANSI-Blue Cross/Blue Shield", "BL");
		nameToCodeMap.put("ANSI-Champus", "CH");
		nameToCodeMap.put("ANSI-Commercial Insurance Co.", "CI");
		nameToCodeMap.put("ANSI-Disability", "DS");
		nameToCodeMap.put("ANSI 5010-Federal Employees Program", "FI");
		nameToCodeMap.put("ANSI-Health Maintenance Organization", "HM");
		nameToCodeMap.put("ANSI-Liability", "LI");
		nameToCodeMap.put("ANSI-Liability Medical", "LM");
		nameToCodeMap.put("ANSI-Medicare Part A", "MA");
		nameToCodeMap.put("ANSI-Medicare Part B", "MB");
		nameToCodeMap.put("ANSI-Medicaid", "MC");
		nameToCodeMap.put("ANSI-Other Federal Program", "OF");
		nameToCodeMap.put("ANSI-Title V", "TV");
		nameToCodeMap.put("ANSI-Veteran Administration Plan", "VA");
		nameToCodeMap.put("ANSI-Worker’s Compensation Health", "WC");
		nameToCodeMap.put("ANSI-Mutually Defined", "ZZ");
		String search = insurance_type;
		Optional<String> value = nameToCodeMap.entrySet().stream()
			.filter(e -> e.getKey().toLowerCase().contains(search.toLowerCase())).map(Map.Entry::getValue)
			.findFirst();

		value.ifPresent(System.out::println);

		SikuliService.anchorClickPercentage("update\\sourcepayment.png", 0, 7, 0, 0);
		Thread.sleep(1000);
		SikuliService.typeText(value.get());
//	    SikuliService.pressEnter();
		Thread.sleep(1000);
//		SikuliService.click("update\\yes.png");
	    } catch (Exception e) {
		// TODO: handle exception
	    }
	}
	Thread.sleep(2000);
	SikuliService.click("update\\ok.png");

	SikuliService.click("update\\info.png");

	Thread.sleep(3000);
	SikuliService.waitUntilLoad("update\\firstName.png");
	Thread.sleep(1000);
	RobotUtil.hotKey(KeyEvent.VK_TAB);
	Thread.sleep(1000);
	String fname = TextService.readTextFromImage("update\\firstName.png", "right", 0.8, 100, 20).trim();
	System.out.println("++++\n fname" + fname);
	String lname = TextService.readTextFromImage("update\\lastName.png", "right", 0.8, 100, 20).trim();
	System.out.println("++++\n lname " + lname);
//	String dob = TextService.readDateOfBirthFromImage("update\\DOB.png", "right", 1, 100, 30).trim();
//	System.out.println("++++\n dob " + dob);

//	String lname = data.get("name").split(",")[0].trim();
//	String fname = data.get("name").split(",")[1].trim();
	String dob = data.get("dob").trim();
	String fullname[] = validateObj.get("name").trim().split(",");

	if (!fullname[0].trim().equalsIgnoreCase(lname)) {

	    System.out.println(" update lname");
	    SikuliService.anchorClickPercentage("update\\lastName.png", 0, 5, 0, 0);
	    Thread.sleep(1000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A, KeyEvent.VK_DELETE);
	    Thread.sleep(1000);
	    SikuliService.typeText(fullname[0]);
	    Thread.sleep(1000);
//	    SikuliService.anchorClickPercentage("update\\yes.png", 0, 5, 0, 0);
	    SikuliService.click("update\\yes.png", 5);
//	    SikuliService.pressEnter();
	}
	System.out.println(" fname from one source " + fullname[1]);
	System.out.println(" fname  " + fname);
	String fnametext = fullname[1].trim();

	String result = fnametext.trim().split(" ")[0];
	System.out.println("res " + result);

	if (!result.trim().equalsIgnoreCase(fname)) {

	    System.out.println(" update fname");
	    SikuliService.anchorClickPercentage("update\\firstName.png", 0, 5, 0, 0);
	    Thread.sleep(1000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A, KeyEvent.VK_DELETE);
	    Thread.sleep(1000);
	    SikuliService.typeText(result);
//	    SikuliService.pressEnter();
	    SikuliService.click("update\\yes.png", 5);
//	    SikuliService.anchorClickPercentage("update\\yes.png", 0, 5, 0, 0);
	    Thread.sleep(1000);
	}
	if (!validateObj.get("date_of_birth").toString().trim().equalsIgnoreCase(dob)) {

	    System.out.println(" update date of birth");
	    SikuliService.anchorClickPercentage("update\\DOB.png", 0, 5, 0, 0);
	    Thread.sleep(1000);
	    RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A, KeyEvent.VK_DELETE);
	    Thread.sleep(1000);
	    SikuliService.typeText(validateObj.get("date_of_birth"));
	    Thread.sleep(1000);
//	    SikuliService.anchorClickPercentage("update\\yes.png", 0, 5, 0, 0);
	    SikuliService.click("update\\yes.png", 5);
//	    SikuliService.pressEnter();
	}
	SikuliService.click("update\\save.png");

    }
}
