package com.WL;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;

public class Testing {

    public static void main(String args[]) throws IOException {
	// TODO Auto-generated method stub

//	

//	SikuliService.waitUntilLoad("print.png");
//	SikuliService sk = new SikuliService();
//	sk.anchorDoubleClickPercentage("/upload/today.png", 0, 0, 0, 02);
//	ScreenshotService screenshotService = new ScreenshotService();

//	String screenshotclaim = screenshotService.takeScreenshot("authInfomation", 5, 20, 80, 70.67);

	LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
	Map<String, Object> details = ls.extractEditAuthDataAndSave("screenshots/editAuth.png",
		"resources/jsonfolder/editAuth.json");
//	

    }

    HashMap<String, String> dokerlon(HashMap<String, String> data) {

	return null;
    }
}

//login()