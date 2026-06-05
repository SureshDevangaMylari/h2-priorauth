package com.WL.util;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Example usage of ScreenshotToClaudeService for reading table data.
 * Demonstrates different ways to access and control JSON data in code.
 */
public class TableDataExample {
    
    public static void main(String[] args) {
        try {
            // Initialize the service
            ScreenshotToClaudeService service = new ScreenshotToClaudeService();
            
            // Example: Read table data from an image
            String imagePath = "screenshots/4.png";
            
            System.out.println("Reading table data from image: " + imagePath);
            System.out.println("=".repeat(80));
            System.out.println();
            
            // Method 1: Get as Map<String, Object> - Full control over the data
            System.out.println("Method 1: Reading as Map<String, Object>");
            System.out.println("-".repeat(80));
            Map<String, Object> dataMap = service.readTableDataAsMap(imagePath);
            
            // Access table data
            @SuppressWarnings("unchecked")
            Map<String, Object> table = (Map<String, Object>) dataMap.get("table");
            if (table != null) {
                @SuppressWarnings("unchecked")
                List<String> headers = (List<String>) table.get("headers");
                @SuppressWarnings("unchecked")
                List<Map<String, String>> rows = (List<Map<String, String>>) table.get("rows");
                
                System.out.println("Headers: " + headers);
                System.out.println("Number of rows: " + (rows != null ? rows.size() : 0));
                
                // Access first row
                if (rows != null && !rows.isEmpty()) {
                    Map<String, String> firstRow = rows.get(0);
                    System.out.println("First row: " + firstRow);
                    System.out.println("First row CLAIM #: " + firstRow.get("CLAIM #"));
                }
            }
            System.out.println();
            
            // Method 2: Get only headers as List
            System.out.println("Method 2: Reading headers as List<String>");
            System.out.println("-".repeat(80));
            List<String> headers = service.readTableHeadersAsList(imagePath);
            System.out.println("Headers (" + headers.size() + " columns):");
            for (int i = 0; i < headers.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + headers.get(i));
            }
            System.out.println();
            
            // Method 3: Get only rows as List<Map<String, String>>
            System.out.println("Method 3: Reading rows as List<Map<String, String>>");
            System.out.println("-".repeat(80));
            List<Map<String, String>> rows = service.readTableRowsAsList(imagePath);
            System.out.println("Total rows: " + rows.size());
            
            // Loop through rows and access data
            for (int i = 0; i < Math.min(3, rows.size()); i++) {
                Map<String, String> row = rows.get(i);
                System.out.println("\nRow " + (i + 1) + ":");
                System.out.println("  CLAIM #: " + row.get("CLAIM #"));
                System.out.println("  PATIENT: " + row.get("PATIENT"));
                System.out.println("  PAYER: " + row.get("PAYER"));
                System.out.println("  BALANCE: " + row.get("BALANCE"));
            }
            System.out.println();
            
            // Method 4: Get footer as Map
            System.out.println("Method 4: Reading footer as Map<String, Object>");
            System.out.println("-".repeat(80));
            Map<String, Object> footer = service.readTableFooterAsMap(imagePath);
            System.out.println("Footer data: " + footer);
            if (footer.containsKey("summary")) {
                @SuppressWarnings("unchecked")
                Map<String, String> summary = (Map<String, String>) footer.get("summary");
                System.out.println("Summary: " + summary);
            }
            if (footer.containsKey("pagination")) {
                @SuppressWarnings("unchecked")
                Map<String, String> pagination = (Map<String, String>) footer.get("pagination");
                System.out.println("Pagination: " + pagination);
            }
            System.out.println();
            
            // Method 5: Get metadata as Map
            System.out.println("Method 5: Reading metadata as Map<String, Object>");
            System.out.println("-".repeat(80));
            Map<String, Object> metadata = service.readTableMetadataAsMap(imagePath);
            System.out.println("Metadata: " + metadata);
            System.out.println("Total Rows: " + metadata.get("totalRows"));
            System.out.println("Current Page: " + metadata.get("currentPage"));
            System.out.println("Total Pages: " + metadata.get("totalPages"));
            System.out.println();
            
            // Method 6: Get as JsonNode (for Jackson tree model)
            System.out.println("Method 6: Reading as JsonNode");
            System.out.println("-".repeat(80));
            JsonNode jsonNode = service.readTableDataAsJsonNode(imagePath);
            JsonNode tableNode = jsonNode.get("table");
            if (tableNode != null) {
                JsonNode headersNode = tableNode.get("headers");
                System.out.println("Headers from JsonNode: " + headersNode);
            }
            System.out.println();
            
            // Method 7: Get as TableData object (type-safe)
            System.out.println("Method 7: Reading as TableData object");
            System.out.println("-".repeat(80));
            TableData tableData = service.readTableDataAsObject(imagePath);
            if (tableData.getTable() != null) {
                System.out.println("Table has " + tableData.getTable().getRowCount() + " rows");
                System.out.println("Table has " + tableData.getTable().getColumnCount() + " columns");
            }
            System.out.println();
            
            System.out.println("=".repeat(80));
            System.out.println("All methods demonstrated successfully!");
            System.out.println("=".repeat(80));
            
        } catch (IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println("Please set the ANTHROPIC_API_KEY in .env file or as environment variable.");
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
