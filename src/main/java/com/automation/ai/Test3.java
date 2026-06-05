package com.automation.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.WL.core.SikuliService;
import com.WL.util.TextService;

public class Test3 {
    static SikuliService sikuli = new SikuliService();

    // ── Facility lookup table ─────────────────────────────────────────────────
    // Each entry: { "facility", "aliases", "npi", "tax" }
    // aliases = comma-separated abbreviations / partial names the LLM might return
    private static final List<Map<String, String>> FACILITY_TABLE = new ArrayList<>();
    static {
	addFacility("UPPER CONNECTICUT VALLEY HOSPITAL", "UCVH", "1861489437", "20276210");
	addFacility("WEEKS MEDICAL CENTER",              "WMC",              "1265536718", "20222242");
	addFacility("ANDROSCOGGIN VALLEY HOSPITAL",      "AVH",       "1386680593", "20280367");
    }

    private static void addFacility(String name, String aliases, String npi, String tax) {
	Map<String, String> row = new LinkedHashMap<>();
	row.put("facility", name);
	row.put("aliases",  aliases);
	row.put("npi",      npi);
	row.put("tax",      tax);
	FACILITY_TABLE.add(row);
    }

    // ── Core lookup ───────────────────────────────────────────────────────────
 
    @SuppressWarnings("unchecked")
    public static Map<String, String> lookupFacilityFromDetails(Map<String, Object> details) {
	Map<String, String> result = new LinkedHashMap<>();

	// Extract referred_to.location
	String location = "";
	Object referredTo = details.get("referred_to");
	if (referredTo instanceof Map) {
	    Object loc = ((Map<String, Object>) referredTo).get("location");
	    if (loc != null) location = loc.toString().trim();
	}
	result.put("location", location);

	System.out.println("Looking up facility for location: " + location);

	if (location.isEmpty()) {
	    result.put("facility", "");
	    result.put("npi",      "");
	    result.put("tax",      "");
	    System.out.println("Location is empty — no match possible.");
	    return result;
	}

	String locationUpper = location.toUpperCase();

	for (Map<String, String> row : FACILITY_TABLE) {
	    String facilityUpper = row.get("facility").toUpperCase();
	    boolean matched = locationUpper.equals(facilityUpper)
		    || locationUpper.contains(facilityUpper)
		    || facilityUpper.contains(locationUpper);

	    if (!matched) {
		for (String alias : row.get("aliases").split(",")) {
		    if (locationUpper.contains(alias.trim().toUpperCase())) {
			matched = true;
			break;
		    }
		}
	    }

	    if (matched) {
		result.put("facility", row.get("facility"));
		result.put("npi",      row.get("npi"));
		result.put("tax",      row.get("tax"));
		System.out.println("==============================");
		System.out.println("Location : " + location);
		System.out.println("Facility : " + row.get("facility"));
		System.out.println("NPI      : " + row.get("npi"));
		System.out.println("TAX      : " + row.get("tax"));
		System.out.println("==============================");
		return result;
	    }
	}

	// No match found
	result.put("facility", "");
	result.put("npi",      "");
	result.put("tax",      "");
	System.out.println("No facility match found for: " + location);
	return result;
    }

    // ── Main ─────────────────────────────────────────────────────────────────

    static void search(String claimNum) throws InterruptedException {
	TextService.findTextLocation(claimNum, 0, 0, 0, 0);
    }

    public static void main(String[] args) throws InterruptedException, IOException {
	try {
	    LLMServiceImageToJson ls = new LLMServiceImageToJson(new LLMService());
	    Map<String, Object> details = ls.extractDetailsDataAndSave(
		    "screenshots/details.png",
		    "resources/jsonfolder/details.json");

	    Map<String, String> facilityInfo = lookupFacilityFromDetails(details);

	    System.out.println("\n=== FULL DETAILS + FACILITY INFO ===");
	    System.out.println("Insurance    : " + details.get("insurance"));
	    System.out.println("Referral Type: " + details.get("referral_type"));
	    System.out.println("Status       : " + details.get("status"));
	    System.out.println("Tracking Num : " + details.get("tracking_num"));
	    System.out.println("Location     : " + facilityInfo.get("location"));
	    System.out.println("Facility     : " + facilityInfo.get("facility"));
	    System.out.println("NPI          : " + facilityInfo.get("npi"));
	    System.out.println("TAX          : " + facilityInfo.get("tax"));

	} catch (Exception e) {
	    e.printStackTrace();
	}
    }
}
