package com.automation.ai;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

/**
 * Test runner for {@link ClinicalQAFlowService}.
 *
 * <p>Usage:
 * <pre>
 *   java ClinicalQAFlowRunner              — live: screenshot + AI + Sikuli clicks
 *   java ClinicalQAFlowRunner dry          — dry run: AI only on screenshots (no clicks)
 *   java ClinicalQAFlowRunner single       — one question from screenshots/questions.png only
 * </pre>
 */
public class ClinicalQAFlowRunner {

    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0].toLowerCase() : "live";

        if ("single".equals(mode)) {
            runSingleQuestion();
            return;
        }

        boolean live = !"dry".equals(mode);
        System.out.println("Clinical Q/A flow — mode: " + (live ? "LIVE" : "DRY RUN"));
        System.out.println("Max questions: 5 | Done when: print.png | Region: 5,40,80,50.67");
        System.out.println("-".repeat(70));

        if (live) {
            System.out.println("Switch to the Evolent Q/A window in 3 seconds...");
            Thread.sleep(3000);
        }

        ClinicalQAFlowService service = ClinicalQAFlowService.builder()
                .lookupPath("resources/clinical_qa.csv")
                .doneImageName("print.png")
                .maxQuestions(5)
                .screenshotRegion(5, 20, 80, 80.67)
                .liveMode(true)
                .nextButtonImage("Next.png")
                .build();

        ClinicalQAFlowService.ClinicalQAFlowResult flow = service.run();
        printFlowResult(flow);
    }

    private static void runSingleQuestion() throws Exception {
        LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
        String image = "screenshots/questions.png";

        System.out.println("Detecting screen type: " + image);
        System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValueAsString(ls.isClinicalQuestionScreen(image)));

        System.out.println("\nSelecting answer:");
        var result = ls.selectClinicalAnswer(image, "resources/clinical_qa.csv");
        System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValueAsString(result));

        System.out.println("\nQuestion      : " + result.get("question"));
        System.out.println("Lookup answer : " + result.get("lookup_answer"));
        System.out.println("Image answer  : " + result.get("image_answer"));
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
