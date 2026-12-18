package com.automation.screenshot;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.WL.H2HandlerThread2;
import com.WL.Services;
import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;
import com.automation.ai.LLMService;
import com.automation.ai.LLMServiceImageToJson;

public class TEst {

	public static void main(String[] args) throws IOException, InterruptedException {
		// TODO Auto-generated method stub
		Thread.sleep(3000);
		ScreenshotService screenshotService = new ScreenshotService();

		LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
		Map<String, Object> details = ls.extractDetailsDataAndSave("screenshots/details.png",
				"resources/jsonfolder/details.json");

		// Find and print the date
		System.out.println("=============");
		System.out.println(details.get("pat_policy_number"));

		Services.criteria();

	}

	public void test(H2HandlerThread2 thread2) {
		for (int i = 1; i <= 100; i++) {
			System.out.println(i);
			try {
				Thread.sleep(20);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		try {
			thread2.stopThread();
			System.out.println("killed");
		} catch (Exception e) {
			// TODO: handle exception
		}

	}
}
