package com.WL;

import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.sikuli.script.Key;
import org.sikuli.script.Location;

import com.WL.core.SikuliService;
import com.WL.util.BillingNotesImpl;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;
import com.automation.ai.SmartImageReader;

import gnu.cajo.Cajo.Searchable;

public class Test3 {
    static SikuliService sikuli = new SikuliService();

    static void search(String claimNum) throws InterruptedException {

	TextService.findTextLocation(claimNum, 0, 0, 0, 0);

    }

    public static void main(String[] args) throws Exception {
	Map<String, String> data = new HashMap<String, String>();
	data.put("cpt1", "71271");
	data.put("icd", "F17.210");

	H2Service h2 = new H2Service();
	Map<String, Object> authInfo = new HashMap<String, Object>();
	SikuliService.click("mediechTab.png");
	Thread.sleep(1000);
//	h2.upload();
	Thread.sleep(1000);
	Result status = Result.NoAuthReq;
	h2.postComments(status, authInfo, data);
    }
}
