package com.WL.util;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * Represents the complete table data structure extracted from an image.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TableData {
    
    @JsonProperty("table")
    private Table table;
    
    @JsonProperty("footer")
    private Footer footer;
    
    @JsonProperty("metadata")
    private Metadata metadata;
    
    public Table getTable() {
        return table;
    }
    
    public void setTable(Table table) {
        this.table = table;
    }
    
    public Footer getFooter() {
        return footer;
    }
    
    public void setFooter(Footer footer) {
        this.footer = footer;
    }
    
    public Metadata getMetadata() {
        return metadata;
    }
    
    public void setMetadata(Metadata metadata) {
        this.metadata = metadata;
    }
    
    /**
     * Represents the table structure with headers and rows.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Table {
        @JsonProperty("headers")
        private List<String> headers;
        
        @JsonProperty("rows")
        private List<Map<String, String>> rows;
        
        public List<String> getHeaders() {
            return headers;
        }
        
        public void setHeaders(List<String> headers) {
            this.headers = headers;
        }
        
        public List<Map<String, String>> getRows() {
            return rows;
        }
        
        public void setRows(List<Map<String, String>> rows) {
            this.rows = rows;
        }
        
        public int getRowCount() {
            return rows != null ? rows.size() : 0;
        }
        
        public int getColumnCount() {
            return headers != null ? headers.size() : 0;
        }
    }
    
    /**
     * Represents the footer information including summary and pagination.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Footer {
        @JsonProperty("summary")
        private Map<String, String> summary;
        
        @JsonProperty("pagination")
        private Map<String, String> pagination;
        
        public Map<String, String> getSummary() {
            return summary;
        }
        
        public void setSummary(Map<String, String> summary) {
            this.summary = summary;
        }
        
        public Map<String, String> getPagination() {
            return pagination;
        }
        
        public void setPagination(Map<String, String> pagination) {
            this.pagination = pagination;
        }
    }
    
    /**
     * Represents metadata about the table.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Metadata {
        @JsonProperty("totalRows")
        private Integer totalRows;
        
        @JsonProperty("currentPage")
        private Integer currentPage;
        
        @JsonProperty("totalPages")
        private Integer totalPages;
        
        public Integer getTotalRows() {
            return totalRows;
        }
        
        public void setTotalRows(Integer totalRows) {
            this.totalRows = totalRows;
        }
        
        public Integer getCurrentPage() {
            return currentPage;
        }
        
        public void setCurrentPage(Integer currentPage) {
            this.currentPage = currentPage;
        }
        
        public Integer getTotalPages() {
            return totalPages;
        }
        
        public void setTotalPages(Integer totalPages) {
            this.totalPages = totalPages;
        }
    }
}

