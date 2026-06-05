package com.automation.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;

public class Test4 {
    static SikuliService sikuli = new SikuliService();

    public static void main(String[] args) throws IOException, InterruptedException {
	ScreenshotService screenshotService = new ScreenshotService();
//	String screenshotclaim = screenshotService.takeScreenshot("authInfomation", 5, 40, 80, 50.67);

	LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());

	// 1. read question from screenshot; answer from CSV/Excel when question matches
	// a row
	Map<String, Object> result = ls.selectClinicalAnswer("screenshots/questions.png", "resources/clinical_qa.csv");
//
	System.out.println(result);
//	// 2. answer from CSV + closest option on screen (for Sikuli click)
	System.out.println("Question      : " + result.get("question"));
	System.out.println("Lookup answer : " + result.get("lookup_answer"));
	String imageAnswer = (String) result.get("image_answer");
	System.out.println("Image answer  : " + imageAnswer);

	// 3. click the on-screen option, then Next
	SikuliService.clickText(imageAnswer);
	Thread.sleep(1000);
	SikuliService.clickText("Next");
	Thread.sleep(3000);

	// or print + save
//	ls.getAuthInformationAndSave("screenshots/authInfomation.png", "resources/jsonfolder/authInfo.json");

    }
}
