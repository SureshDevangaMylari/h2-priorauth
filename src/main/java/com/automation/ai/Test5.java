package com.automation.ai;

import com.WL.core.SikuliService;
import com.WL.util.ScreenshotService;

import java.util.Map;

/**
 * Legacy entry point — prefer {@link ClinicalQAFlowRunner} for the full Q/A loop.
 */
public class Test5 {

    public static void main(String[] args) throws Exception {
        // Full automated loop (screenshot → detect → answer → click → Next → until print.png)
        ClinicalQAFlowRunner.main(new String[] { "live" });
    }

    /** Single screenshot test without the loop (original Test4 behavior). */
    @SuppressWarnings("unused")
    static void singleQuestion() throws Exception {
        ScreenshotService screenshotService = new ScreenshotService();
        String path = screenshotService.takeScreenshot("questions", 5, 40, 80, 50.67);

        LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
        Map<String, Object> result = ls.selectClinicalAnswer(path, "resources/clinical_qa.csv");

        System.out.println(result);
        System.out.println("Question      : " + result.get("question"));
        System.out.println("Lookup answer : " + result.get("lookup_answer"));
        String imageAnswer = (String) result.get("image_answer");
        System.out.println("Image answer  : " + imageAnswer);
        SikuliService.clickText(imageAnswer);
    }
}
