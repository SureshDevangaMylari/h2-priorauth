package com.WL.util;

import java.util.Map;

/**
 * Represents a single row in the table with helper methods for easy data access.
 */
public class TableRow {
    
    private Map<String, String> data;
    private TableData.Table table;
    
    public TableRow(Map<String, String> data, TableData.Table table) {
        this.data = data;
        this.table = table;
    }
    
    /**
     * Gets a value by column name.
     * 
     * @param columnName The name of the column
     * @return The value in that column, or null if not found
     */
    public String getValue(String columnName) {
        return data != null ? data.get(columnName) : null;
    }
    
    /**
     * Gets a value by column index.
     * 
     * @param columnIndex The index of the column (0-based)
     * @return The value in that column, or null if not found
     */
    public String getValue(int columnIndex) {
        if (table == null || table.getHeaders() == null || columnIndex < 0 || columnIndex >= table.getHeaders().size()) {
            return null;
        }
        String columnName = table.getHeaders().get(columnIndex);
        return getValue(columnName);
    }
    
    /**
     * Gets all data as a map.
     * 
     * @return The map of column names to values
     */
    public Map<String, String> getData() {
        return data;
    }
    
    /**
     * Checks if a column exists in this row.
     * 
     * @param columnName The name of the column
     * @return true if the column exists, false otherwise
     */
    public boolean hasColumn(String columnName) {
        return data != null && data.containsKey(columnName);
    }
    
    /**
     * Gets the number of columns in this row.
     * 
     * @return The number of columns
     */
    public int getColumnCount() {
        return data != null ? data.size() : 0;
    }
    
    @Override
    public String toString() {
        return data != null ? data.toString() : "{}";
    }
}

