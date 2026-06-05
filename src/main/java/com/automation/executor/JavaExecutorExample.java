package com.automation.executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Example usage of JavaExecutor class.
 * Demonstrates how to use JavaExecutor to generate and execute Java code
 * based on natural language prompts.
 */
public class JavaExecutorExample {
    private static final Logger logger = LoggerFactory.getLogger(JavaExecutorExample.class);
    
    public static void main(String[] args) {
        try {
            // Create JavaExecutor instance
            JavaExecutor executor = new JavaExecutor();
            
            // Example 1: Open Notepad
            System.out.println("=== Example 1: Opening Notepad ===");
            JavaExecutor.ExecutionResult result1 = executor.executeCode("how to click the wifi icon");
            System.out.println(result1);
            System.out.println();
            
            // Wait a bit before next example
            Thread.sleep(2000);
            
            // Example 2: Create a file and write text
//            System.out.println("=== Example 2: Creating a file ===");
//            JavaExecutor.ExecutionResult result2 = executor.executeCode(
//                "create a file called test.txt and write 'Hello from Java Executor' to it"
//            );
//            System.out.println(result2);
//            System.out.println();
//            
//            // Example 3: Print system information
//            System.out.println("=== Example 3: System Information ===");
//            JavaExecutor.ExecutionResult result3 = executor.executeCode(
//                "print the current Java version and operating system name"
//            );
//            System.out.println(result3);
//            
            // Cleanup
            executor.cleanup();
            
        } catch (Exception e) {
            logger.error("Error in example: {}", e.getMessage(), e);
            e.printStackTrace();
        }
    }
}

