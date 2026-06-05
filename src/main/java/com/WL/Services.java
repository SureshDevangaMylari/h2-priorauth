package com.WL;

import java.awt.AWTException;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.sikuli.script.Location;

import com.WL.core.SikuliService;
import com.WL.util.BillingNotesActionService;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;
import com.automation.ai.ClinicalQAFlowService;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Services {

    public static boolean dotask(Map<String, String> data) {
	PopUp.showSnackbarOn(" Agent : Auth submission started", PopUp.StatusType.WARNING);

	SikuliService sk = new SikuliService();
	ScreenshotService screenshot = new ScreenshotService();
	OCRService os = new OCRService();
	try {

	    String lname = data.get("patient_name").split(",")[0];
	    String fname = data.get("patient_name").split(",")[1].split(" ")[0];
	    String dobArr[] = data.get("dob").split("/");

	    Thread.sleep(3000);

//		    SikuliService.anchorClick("insurance.png",0,0,0,0);
	    SikuliService.anchorClickPercentage("lastname.png", 0, 0, 0, 2);
	    Thread.sleep(1000);
	    SikuliService.typeText(lname.substring(0, 2));

	    Thread.sleep(2000);
	    SikuliService.anchorClickPercentage("firstname.png", 0, 0, 0, 2);
	    Thread.sleep(1000);
	    SikuliService.typeText(fname.substring(0, 1));
	    Thread.sleep(2000);

	    RobotUtil.hotKey(KeyEvent.VK_TAB);
	    Thread.sleep(1000);
	    SikuliService.typeText(dobArr[0]);
	    Thread.sleep(2000);

	    RobotUtil.hotKey(KeyEvent.VK_TAB);
	    Thread.sleep(1000);
	    SikuliService.typeText(dobArr[1]);

	    Thread.sleep(2000);

	    RobotUtil.hotKey(KeyEvent.VK_TAB);
	    Thread.sleep(1000);
	    SikuliService.typeText(dobArr[2]);
	    Thread.sleep(1500);
	    SikuliService.anchorClickPercentage("healthPlan.png", 0, 0, 0, 2);
	    Thread.sleep(1500);
	    SikuliService.typeText("Amerihealth caritas new ham");
	    Thread.sleep(1500);
	    SikuliService.pressEnter();
	    Thread.sleep(1000);
	    SikuliService.click("saveAndContinue.png");
	    Thread.sleep(1000);
	    SikuliService.anchorClickPercentage("npi.png", 0, 8, 0, 0);
	    Thread.sleep(1000);

	    // npi search physician
	    SikuliService.typeText(data.get("npi"));

	    Thread.sleep(1000);
	    SikuliService.anchorClickPercentage("address.png", 0, 8, 0, 0);
	    Thread.sleep(1000);

	    String address = data.get("address");
	    Pattern pattern = Pattern.compile("(\\d+)\\s+([A-Za-z]+)");
	    Matcher matcher = pattern.matcher(address);
	    String result = "";
	    if (matcher.find()) {
		result = matcher.group(1) + " " + matcher.group(2);
	    }
	    System.out.println(result);
	    SikuliService.typeText(result);
	    SikuliService.click("search.png");

	    Thread.sleep(5000);
	    SikuliService.anchorClickPercentage("name.png", 0, 0, 0, 3.5);
	    Thread.sleep(2000);
	    //

	    // cpt
	    SikuliService.anchorClickPercentage("filter.png", 0, 8, 0, 0);
	    Thread.sleep(1000);
	    SikuliService.typeText(data.get("cpt1"));
	    Thread.sleep(2000);

	    SikuliService.anchorClickPercentage("availableCPT.png", 0, 0, 0, 2);
	    Thread.sleep(2000);
	    SikuliService.click("cptAdd.png");
	    Thread.sleep(5000);
	    SikuliService.click("saveAndContinueCPT.png");
	    Thread.sleep(2000);
	    //
	    // npi req
	    SikuliService.anchorClickPercentage("npi.png", 0, 8, 0, 0);
	    Thread.sleep(1000);
	    SikuliService.typeText(data.get("provNpi"));

	    Thread.sleep(1000);
	    SikuliService.click("search.png");

	    Thread.sleep(4000);
	    SikuliService.anchorClickPercentage("search.png", 0, 0, 0, 9);

	    Thread.sleep(2000);
	    SikuliService.click("saveAndContinueCPT.png");
	    Thread.sleep(1000);
	    SikuliService.anchorClickPercentage("Icd.png", 0, 9, 0, 0);
	    Thread.sleep(1000);
	    SikuliService.typeText(data.get("icd"));

	    SikuliService.anchorClickPercentage("Icd.png", 0, 0, 0, 9);
	    Thread.sleep(1000);
	    SikuliService.typeText(data.get("icdDescription"));

	    LocalDate date = LocalDate.now();
	    DateTimeFormatter formater = DateTimeFormatter.ofPattern("MM/dd/yyy");
	    String today = formater.format(date);
	    System.out.println(today);
	    SikuliService.anchorDoubleClickPercentage("dateOfService.png", 0, 0, 0, 2);

	    Thread.sleep(1000);

	    SikuliService.typeText(today);

	    SikuliService.anchorClickPercentage("hasThisStudy.png", 0, 0, 0, 1.8);

	    Thread.sleep(1000);
	    if (data.get("Scheduledstatus").equals("Pending")) {

		SikuliService.click("haveStudyNo.png");
	    } else {
		SikuliService.click("haveStudyYes.png");
	    }
	    //
	    SikuliService.click("saveAndContinueCPT.png");
	    Thread.sleep(2000);
	    sk.anchorDoubleClickPercentage("wereTheRequested.png", 1.5, 0, 0, 1.9, 4);

	    Thread.sleep(1000);

	    SikuliService.click("saveAndContinueCPT.png");

	    // questions code here

	    ClinicalQAFlowService service = ClinicalQAFlowService.builder().lookupPath("resources/clinical_qa.csv")
		    .doneImageName("print.png").maxQuestions(5).screenshotRegion(5, 20, 80, 80.67).liveMode(true)
		    .nextButtonImage("Next.png").build();

	    ClinicalQAFlowService.ClinicalQAFlowResult flow = service.run();
	    printFlowResult(flow);
	    Thread.sleep(3000);

	    SikuliService.waitUntilLoad("print.png");

	    EvolentService evs = new EvolentService();
	    H2Service h2 = new H2Service();

	    Map<String, Object> authInfo = evs.getAuthDetails();
	    h2.upload();
	    Thread.sleep(1000);
	    Result status = (authInfo.get("current_status").toString().equals("Approved") ? Result.Approved
		    : Result.Rejected);
	    PopUp.showSnackbarOf(" Agent : completed Auth", PopUp.StatusType.SUCCESS);

	    h2.postComments(status, authInfo, data);

	    sk.click("save.png", 5);

	} catch (Exception e) {
	    // TODO: handle exception
	    e.printStackTrace();
	}

	return false;
    }

    public static void find(String target) throws AWTException, InterruptedException {
	Robot robot = new Robot();
	robot.setAutoDelay(50);

	// Press keys
	robot.keyPress(KeyEvent.VK_CONTROL);
	robot.keyPress(KeyEvent.VK_F);

	// Release keys
	robot.keyRelease(KeyEvent.VK_F);
	robot.keyRelease(KeyEvent.VK_CONTROL);
	Thread.sleep(1000);
	SikuliService.typeText(target);
	for (int i = 0; i < 1; i++) {
	    SikuliService.pressEnter();
	    Thread.sleep(1000);
	}
	Thread.sleep(2000);
	SikuliService.typeText("123");
	RobotUtil.hotKey(KeyEvent.VK_ESCAPE);
	Thread.sleep(2000);

    }

    static SikuliService sikuli = new SikuliService();

    public static void criteria() throws InterruptedException {
	PopUp.showSnackbarOn("Agent : search criteria.", PopUp.StatusType.WARNING);
	Thread.sleep(1000);
	PopUp.showSnackbarOff();
	SikuliService.click("criteria.png");

	SikuliService.anchorClickPercentage("fromDate.png", 0, 3, 0, 0);

	Thread.sleep(2000);

	RobotUtil.hotKey(KeyEvent.VK_CONTROL, KeyEvent.VK_A);
	Thread.sleep(1000);
	SikuliService.typeText("01/17/26");
	Thread.sleep(1000);
	SikuliService.pressEnter();
	Thread.sleep(2000);
	try {
	    SikuliService.click("ok.png", 2);
	} catch (Exception e) {

	}
	RobotUtil.hotKey(KeyEvent.VK_TAB);
	Thread.sleep(1500);
	PopUp.showSnackbarOff();
	SikuliService.typeText("03/15/26");
	SikuliService.pressEnter();
	Thread.sleep(2000);
	try {
	    SikuliService.click("ok.png", 2);
	} catch (Exception e) {

	}
	Thread.sleep(5000);
	RobotUtil.pressEnter();
	SikuliService.anchorClickPercentage("criteriaInsurance.png", 0, 25, 0, 0);

	Thread.sleep(1500);
	sikuli.typeText("Include");
	Thread.sleep(1000);
	sikuli.pressEnter();
	Thread.sleep(1000);

	sikuli.typeText("AMERIHEALTH CARITAS");
	Thread.sleep(1000);
	sikuli.pressEnter();
	Thread.sleep(1000);

	SikuliService.anchorClickPercentage("Status_criteria.png", 0, 25, 0, 0);
	Thread.sleep(2000);
	sikuli.typeText("Include");
	Thread.sleep(1000);
	sikuli.pressEnter();
	Thread.sleep(1000);

	sikuli.typeText("Open");
	Thread.sleep(1000);
	sikuli.pressEnter();
	Thread.sleep(1000);

	sikuli.typeText("Reopened");
	Thread.sleep(1000);
	sikuli.pressEnter();

	Thread.sleep(1000);
	sikuli.click("compile.png");

	Thread.sleep(2000);

	SikuliService.anchorClickPercentage("NameDOB.png", 0, 0, 0, 3);
//	SikuliService.anchorClickPercentage("procedureSurg.png", 0, 0, 0, 15);
	Thread.sleep(2000);
	sikuli.click("ManageaAuth.png");
	Thread.sleep(2000);
	PopUp.showSnackbarOn("Agent: searchng for the AMERIHEALTH CARITAS .", PopUp.StatusType.WARNING);
	Point point = TextService.findTextLocation("AMERIHEALTH CARITAS", 48, 62, 28, 13);
	Point anchorPoint = TextService.getAnchorPercent(point, 0, 0, 0, 0);
	if (anchorPoint != null) {
	    System.out.println("Text found at: (" + point.getX() + ", " + point.getY() + ")");

	    // Convert Point to Location for clicking
	    Location location = new Location(anchorPoint.getX(), anchorPoint.getY());
	    System.out.println("Clicking at location: (" + location.x + ", " + location.y + ")");
	    TextService.clickAtLocation(location);

	    Thread.sleep(2000);

	} else {
	    System.out.println("Text  not found in the specified region!");

	}

	PopUp.showSnackbarOff();
	sikuli.click("edit.png");

    }

    private static void printFlowResult(ClinicalQAFlowService.ClinicalQAFlowResult flow) throws Exception {
	ObjectMapper pretty = new ObjectMapper();
	System.out.println("=".repeat(70));
	System.out.println("Questions answered : " + flow.questionsAnswered());
	System.out.println("Completed by print : " + flow.completedByPrintImage());
	System.out.println("=".repeat(70));

	int i = 1;
	for (Map<String, Object> answer : flow.answers()) {
	    System.out.println("--- Question " + i++ + " ---");
	    System.out.println(pretty.writerWithDefaultPrettyPrinter().writeValueAsString(answer));
	}
	System.out.println("=".repeat(70));
    }
}
