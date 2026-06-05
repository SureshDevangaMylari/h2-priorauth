package com.WL.util;

import org.sikuli.script.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.WL.core.SikuliService;

import java.awt.Point;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Example demonstrating how to use BillingNotesActionService to parse and
 * execute billing notes.
 */
public class BillingNotesImpl {

    private static final Logger logger = LoggerFactory.getLogger(BillingNotesImpl.class);
    public static List<BillingAction> actions = new ArrayList<BillingAction>();

    public static void doChnages(String billingNotes) {
	try {
	    // Example billing notes
	    logger.info("=== Billing Notes Action Service Example ===\n");
	    logger.info("Input Billing Notes:\n{}\n", billingNotes);

	    // Create service
	    BillingNotesActionService service = new BillingNotesActionService();

	    // Parse billing notes using Claude AI

	    logger.info("Parsing billing notes with Claude AI...\n");
	    PopUp.showSnackbarOn("Agent Making decision for change req... ", PopUp.StatusType.WARNING);
	    actions = service.parseBillingNotes(billingNotes);
	    PopUp.showSnackbarOn("Agent made decision.. ", PopUp.StatusType.SUCCESS);
	    // Display parsed actions
	    Thread.sleep(1000);
	    logger.info("=== Parsed Actions ({} total) ===", actions.size());
	    for (int i = 0; i < actions.size(); i++) {
		BillingAction action = actions.get(i);
		logger.info("\nAction {}:", i + 1);
		logger.info("  Action: {}", action.getAction());
		logger.info("  Type: {}", action.getType());
		logger.info("  Target: {}", action.getTarget());
		logger.info("  Value: {}", action.getValue());
		logger.info("  Modifier: {}", action.getModifier());
		logger.info("  Modifier Target: {}", action.getModifierTarget());
		logger.info("  Description: {}", action.getDescription());
		logger.info("  Original Text: {}", action.getOriginalText());
		NotepadService.storeMessage(
			"Agent : processing action " + action.getAction() + " target " + action.getTarget());
		try {
		    if (action.getType().equals(CodeType.CPT) && action.getValue().length() > 3) {
			System.out.println("wrong cpt code");
		    }
		} catch (Exception e) {
		    // TODO: handle exception
		}
		PopUp.showSnackbarOn("Agent started  " + action.getAction() + " action ", PopUp.StatusType.WARNING);
		service.executeAction(action, null);
		PopUp.showSnackbarOn("Agent completed   " + action.getAction() + " action ", PopUp.StatusType.SUCCESS);

		Thread.sleep(2000);
		PopUp.showSnackbarOff();

		Thread.sleep(3000);
	    }
	    PopUp.showSnackbarOff();
	} catch (Exception e) {
	    logger.error("Unexpected error: {}", e.getMessage(), e);
	}
    }

    public static void main(String[] args) {
	SikuliService sikuli = new SikuliService();
	System.out.println("started");
	BillingNotesActionService service = new BillingNotesActionService();
	try {
	    Thread.sleep(3000);

	    // Example billing notes
	    String billingNotes = "put m54.2as secondary to 99214,G2211. put G89.21as pdx to G3002. add 95 to 99214";

	    List<BillingAction> actions = service.parseBillingNotes(billingNotes);

	    System.out.println(actions);
	    for (int i = 0; i < actions.size(); i++) {
		System.out.println("========================================");
		BillingAction action = actions.get(i);
		System.out.println(action);

	    }

	} catch (Exception e) {
	    logger.error("Unexpected error: {}", e.getMessage(), e);
	}
    }

    /**
     * Create sample claim data for testing.
     */
    private static Map<String, Object> createSampleClaimData() {
	Map<String, Object> claimData = new java.util.HashMap<>();

	// Add existing CPT codes
	Map<String, Object> cptCodes = new java.util.HashMap<>();

	Map<String, Object> code99213 = new java.util.HashMap<>();
	code99213.put("code", "99213");
	code99213.put("units", 1);
	code99213.put("fee", 200.00);
	code99213.put("modifiers", new java.util.ArrayList<>());
	cptCodes.put("99213", code99213);

	Map<String, Object> code80304 = new java.util.HashMap<>();
	code80304.put("code", "80304");
	code80304.put("units", 1);
	code80304.put("fee", 50.00);
	code80304.put("modifiers", new java.util.ArrayList<>());
	cptCodes.put("80304", code80304);

	claimData.put("cpt_codes", cptCodes);

	// Add existing ICD codes
	Map<String, Object> icdCodes = new java.util.HashMap<>();
	claimData.put("icd_codes", icdCodes);

	logger.info("Created sample claim data with {} CPT codes", cptCodes.size());

	return claimData;
    }
}
