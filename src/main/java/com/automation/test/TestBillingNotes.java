package com.automation.test;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test billing notes parser with actual examples
 */
public class TestBillingNotes {
    private static final Logger logger = LoggerFactory.getLogger(TestBillingNotes.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) {
        // Test with the actual billing note format
        String billingNotes = "Rawat,Ravi 12/04/2025 04:52:40 AM > Delete Z13.228;";

        logger.info("=== Testing Billing Notes Parser ===\n");
        logger.info("Input: {}\n", billingNotes);

        // Parse the billing notes

    }
}

