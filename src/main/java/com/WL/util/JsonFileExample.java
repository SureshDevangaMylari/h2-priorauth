package com.WL.util;

import java.util.Map;

import com.automation.ai.SmartImageReader;

/**
 * Example demonstrating how to save Map<String, Object> with nested tree structures to JSON file.
 */
public class JsonFileExample {
    
    public static void main(String[] args) {
        try {
            // Example 1: Save SmartImageReader result to JSON
            System.out.println("=== Example 1: Save SmartImageReader result to JSON ===");
            Map<String, Object> result = SmartImageReader.readImageToJson("screenshots/top_left.png");
            
            // Save to JSON file
            String jsonPath = JsonFileUtil.saveToJsonFile(result, "output", "billing_data.json");
            System.out.println("Saved to: " + jsonPath);
            System.out.println();
            
            // Example 2: Create a nested tree structure manually
            System.out.println("=== Example 2: Create nested tree structure ===");
            Map<String, Object> treeData = new java.util.HashMap<>();
            
            // Root level
            treeData.put("claim_number", "63415");
            treeData.put("patient_name", "LYALL, Kathryn");
            treeData.put("service_date", "12/03/2025");
            
            // Nested Map for patient info
            Map<String, Object> patientInfo = new java.util.HashMap<>();
            patientInfo.put("dob", "Oct 14, 1982");
            patientInfo.put("age", "43 yo F");
            patientInfo.put("account_number", "19107");
            patientInfo.put("phone", "404-416-1879");
            treeData.put("patient_info", patientInfo);
            
            // Nested Map for claim details
            Map<String, Object> claimDetails = new java.util.HashMap<>();
            claimDetails.put("claim_status", "Coding Audit");
            claimDetails.put("provider", "CHEEMA, NAIMA W");
            claimDetails.put("pos", 11);
            claimDetails.put("copay", 0.00);
            treeData.put("claim_details", claimDetails);
            
            // List of ICD codes (List of Maps)
            java.util.List<Map<String, Object>> icdCodes = new java.util.ArrayList<>();
            
            Map<String, Object> icd1 = new java.util.HashMap<>();
            icd1.put("code", "F10.11");
            icd1.put("name", "Alcohol abuse, in remission");
            icdCodes.add(icd1);
            
            Map<String, Object> icd2 = new java.util.HashMap<>();
            icd2.put("code", "E03.9");
            icd2.put("name", "Hypothyroidism, unspecified");
            icdCodes.add(icd2);
            
            treeData.put("icd_codes", icdCodes);
            
            // Nested Map with nested Map (deep tree)
            Map<String, Object> billing = new java.util.HashMap<>();
            Map<String, Object> totals = new java.util.HashMap<>();
            totals.put("charges", 262.02);
            totals.put("payments", 0.00);
            totals.put("balance", 262.02);
            billing.put("totals", totals);
            
            Map<String, Object> patientPortion = new java.util.HashMap<>();
            patientPortion.put("responsibility", 50.03);
            patientPortion.put("payments", 0.00);
            patientPortion.put("balance", 50.03);
            billing.put("patient_portion", patientPortion);
            
            treeData.put("billing", billing);
            
            // Save nested tree structure
            String treePath = JsonFileUtil.saveToJsonFile(treeData, "output", "nested_tree.json");
            System.out.println("Saved nested tree to: " + treePath);
            System.out.println();
            
            // Example 3: Convert to JSON string
            System.out.println("=== Example 3: Convert to JSON string ===");
            String jsonString = JsonFileUtil.toJsonString(treeData);
            System.out.println("JSON String (first 200 chars):");
            System.out.println(jsonString.substring(0, Math.min(200, jsonString.length())) + "...");
            System.out.println();
            
            // Example 4: Read JSON back
            System.out.println("=== Example 4: Read JSON back ===");
            Map<String, Object> readData = JsonFileUtil.readFromJsonFile(treePath);
            System.out.println("Read back claim number: " + readData.get("claim_number"));
            System.out.println("Read back patient name: " + readData.get("patient_name"));
            
            // Access nested data
            @SuppressWarnings("unchecked")
            Map<String, Object> patientInfoRead = (Map<String, Object>) readData.get("patient_info");
            if (patientInfoRead != null) {
                System.out.println("Patient DOB: " + patientInfoRead.get("dob"));
            }
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

