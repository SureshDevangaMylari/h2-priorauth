package com.automation.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClinicalQALookupServiceTest {

    @Test
    void loadsAlternatingRowCsv() throws Exception {
        ClinicalQALookupService lookup = new ClinicalQALookupService("resources/clinical_qa.csv");
        assertTrue(lookup.getEntries().size() >= 11, "CSV rows should load from alternating question/answer lines");
    }

    @Test
    void matchesRequestedQuestionNotOrdered() throws Exception {
        ClinicalQALookupService lookup = new ClinicalQALookupService("resources/clinical_qa.csv");
        Optional<ClinicalQALookupService.QAEntry> entry = lookup.findEntry("Why is this study being requested?");
        assertTrue(entry.isPresent(), "Should find requested question row");
        assertEquals("This study is requested for evaluation of cancer or a tumor.", entry.get().answer());
    }

    @Test
    void mapsCancerAnswerToScreenOption() {
        List<String> options = List.of(
                "Follow up of abnormal prior imaging",
                "Abnormal labs",
                "Evaluation of symptoms (including abdominal, flank, and/or back pain)",
                "Cancer or tumor",
                "Inflammatory Bowel Disease (IBD), Crohn's Disease, or Ulcerative Colitis (UC)",
                "Other not listed");
        String matched = ClinicalQALookupService.matchToOption(
                "This study is requested for evaluation of cancer or a tumor.", options);
        assertEquals("Cancer or tumor", matched);
    }
}
