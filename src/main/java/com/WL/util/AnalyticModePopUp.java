package com.WL.util;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AnalyticModePopUp utility class for displaying analytics data in popup windows.
 * Supports metrics, statistics, charts, and detailed analytics information.
 */
public class AnalyticModePopUp {
    
    /**
     * Analytics data type enum
     */
    public enum AnalyticsType {
        METRICS,
        STATISTICS,
        CHART,
        DETAILED,
        SUMMARY
    }
    
    /**
     * DTO class for analytics data
     */
    public static class AnalyticsDTO {
        private AnalyticsType analyticsType;
        private String title;
        private Map<String, Object> metrics;
        private List<MetricItem> metricItems;
        private String description;
        private LocalDateTime timestamp;
        private int durationSeconds;
        private boolean closable;
        private Runnable onCloseAction;
        
        public AnalyticsDTO() {
            this.timestamp = LocalDateTime.now();
            this.durationSeconds = 0; // 0 = permanent until closed
            this.closable = true;
            this.metrics = new HashMap<>();
            this.metricItems = new ArrayList<>();
        }
        
        public AnalyticsDTO(AnalyticsType analyticsType, String title) {
            this();
            this.analyticsType = analyticsType;
            this.title = title;
        }
        
        // Getters and Setters
        public AnalyticsType getAnalyticsType() {
            return analyticsType;
        }
        
        public void setAnalyticsType(AnalyticsType analyticsType) {
            this.analyticsType = analyticsType;
        }
        
        public String getTitle() {
            return title;
        }
        
        public void setTitle(String title) {
            this.title = title;
        }
        
        public Map<String, Object> getMetrics() {
            return metrics;
        }
        
        public void setMetrics(Map<String, Object> metrics) {
            this.metrics = metrics;
        }
        
        public void addMetric(String key, Object value) {
            this.metrics.put(key, value);
        }
        
        public List<MetricItem> getMetricItems() {
            return metricItems;
        }
        
        public void setMetricItems(List<MetricItem> metricItems) {
            this.metricItems = metricItems;
        }
        
        public void addMetricItem(MetricItem item) {
            this.metricItems.add(item);
        }
        
        public String getDescription() {
            return description;
        }
        
        public void setDescription(String description) {
            this.description = description;
        }
        
        public LocalDateTime getTimestamp() {
            return timestamp;
        }
        
        public void setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
        }
        
        public int getDurationSeconds() {
            return durationSeconds;
        }
        
        public void setDurationSeconds(int durationSeconds) {
            this.durationSeconds = durationSeconds;
        }
        
        public boolean isClosable() {
            return closable;
        }
        
        public void setClosable(boolean closable) {
            this.closable = closable;
        }
        
        public Runnable getOnCloseAction() {
            return onCloseAction;
        }
        
        public void setOnCloseAction(Runnable onCloseAction) {
            this.onCloseAction = onCloseAction;
        }
    }
    
    /**
     * Metric item for structured metric display
     */
    public static class MetricItem {
        private String label;
        private String value;
        private String unit;
        private Color color;
        private String trend; // "up", "down", "stable"
        
        public MetricItem(String label, String value) {
            this.label = label;
            this.value = value;
            this.color = Color.BLACK;
        }
        
        public MetricItem(String label, String value, String unit) {
            this(label, value);
            this.unit = unit;
        }
        
        // Getters and Setters
        public String getLabel() {
            return label;
        }
        
        public void setLabel(String label) {
            this.label = label;
        }
        
        public String getValue() {
            return value;
        }
        
        public void setValue(String value) {
            this.value = value;
        }
        
        public String getUnit() {
            return unit;
        }
        
        public void setUnit(String unit) {
            this.unit = unit;
        }
        
        public Color getColor() {
            return color;
        }
        
        public void setColor(Color color) {
            this.color = color;
        }
        
        public String getTrend() {
            return trend;
        }
        
        public void setTrend(String trend) {
            this.trend = trend;
        }
        
        public String getFormattedValue() {
            if (unit != null && !unit.isEmpty()) {
                return value + " " + unit;
            }
            return value;
        }
    }
    
    // Popup configuration constants
    private static final int DEFAULT_WIDTH = 500;
    private static final int DEFAULT_HEIGHT = 400;
    private static final int MARGIN = 20;
    private static final Color BACKGROUND_COLOR = new Color(245, 245, 250);
    private static final Color HEADER_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_COLOR = new Color(33, 33, 33);
    
    // Current analytics popup instance
    private static volatile AnalyticsWindow currentAnalyticsWindow = null;
    
    /**
     * Display analytics popup using the provided DTO
     * 
     * @param analyticsDTO The DTO containing analytics information
     */
    public static void showAnalytics(AnalyticsDTO analyticsDTO) {
        if (analyticsDTO == null) {
            System.err.println("Invalid analytics DTO: null");
            return;
        }
        
        // Ensure we're on EDT, if not, invoke later
        if (SwingUtilities.isEventDispatchThread()) {
            createAndShowWindow(analyticsDTO);
        } else {
            SwingUtilities.invokeLater(() -> {
                createAndShowWindow(analyticsDTO);
            });
        }
    }
    
    private static void createAndShowWindow(AnalyticsDTO analyticsDTO) {
        try {
            // Close existing analytics window if any
            if (currentAnalyticsWindow != null) {
                currentAnalyticsWindow.close();
            }
            
            AnalyticsWindow window = new AnalyticsWindow(analyticsDTO);
            currentAnalyticsWindow = window;
            window.show();
            System.out.println("Analytics window displayed: " + analyticsDTO.getTitle());
        } catch (Exception e) {
            System.err.println("Error displaying analytics window: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Close the current analytics popup
     */
    public static void closeAnalytics() {
        SwingUtilities.invokeLater(() -> {
            if (currentAnalyticsWindow != null) {
                currentAnalyticsWindow.close();
                currentAnalyticsWindow = null;
            }
        });
    }
    
    /**
     * Convenience method to show metrics
     */
    public static void showMetrics(String title, Map<String, Object> metrics) {
        AnalyticsDTO dto = new AnalyticsDTO(AnalyticsType.METRICS, title);
        dto.setMetrics(metrics);
        showAnalytics(dto);
    }
    
    /**
     * Convenience method to show metric items
     */
    public static void showMetricItems(String title, List<MetricItem> items) {
        AnalyticsDTO dto = new AnalyticsDTO(AnalyticsType.METRICS, title);
        dto.setMetricItems(items);
        showAnalytics(dto);
    }
    
    /**
     * Convenience method to show statistics
     */
    public static void showStatistics(String title, Map<String, Object> stats) {
        AnalyticsDTO dto = new AnalyticsDTO(AnalyticsType.STATISTICS, title);
        dto.setMetrics(stats);
        showAnalytics(dto);
    }
    
    /**
     * Simple test method to verify the popup works
     */
    public static void showTestAnalytics() {
        Map<String, Object> testMetrics = new HashMap<>();
        testMetrics.put("Test Metric 1", "100");
        testMetrics.put("Test Metric 2", "200");
        testMetrics.put("Test Metric 3", "300");
        showMetrics("Test Analytics", testMetrics);
    }
    
    /**
     * Analytics window class - creates a modern analytics popup
     */
    private static class AnalyticsWindow {
        private JDialog dialog;
        private AnalyticsDTO analyticsDTO;
        private javax.swing.Timer autoCloseTimer;
        private AtomicBoolean isClosing = new AtomicBoolean(false);
        
        public AnalyticsWindow(AnalyticsDTO analyticsDTO) {
            this.analyticsDTO = analyticsDTO;
            initializeDialog();
            createContent();
            if (analyticsDTO.getDurationSeconds() > 0) {
                setupAutoClose(analyticsDTO.getDurationSeconds() * 1000);
            }
        }
        
        private void initializeDialog() {
            dialog = new JDialog((Frame) null, analyticsDTO.getTitle() != null ? analyticsDTO.getTitle() : "Analytics", false);
            dialog.setAlwaysOnTop(true);
            dialog.setModal(false);
            dialog.setResizable(true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            
            // Get screen dimensions
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            Rectangle bounds = gd.getDefaultConfiguration().getBounds();
            
            // Position at center
            int x = bounds.x + (bounds.width - DEFAULT_WIDTH) / 2;
            int y = bounds.y + (bounds.height - DEFAULT_HEIGHT) / 2;
            
            dialog.setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
            dialog.setLocation(x, y);
        }
        
        private void createContent() {
            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBackground(BACKGROUND_COLOR);
            mainPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            
            // Header panel
            JPanel headerPanel = createHeaderPanel();
            mainPanel.add(headerPanel, BorderLayout.NORTH);
            
            // Content panel
            JPanel contentPanel = createContentPanel();
            mainPanel.add(contentPanel, BorderLayout.CENTER);
            
            // Footer panel (if needed)
            if (analyticsDTO.getDescription() != null && !analyticsDTO.getDescription().isEmpty()) {
                JPanel footerPanel = createFooterPanel();
                mainPanel.add(footerPanel, BorderLayout.SOUTH);
            }
            
            dialog.add(mainPanel);
        }
        
        private JPanel createHeaderPanel() {
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(HEADER_COLOR);
            headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
            headerPanel.setPreferredSize(new Dimension(DEFAULT_WIDTH, 60));
            
            // Title label
            String title = analyticsDTO.getTitle() != null ? analyticsDTO.getTitle() : "Analytics";
            JLabel titleLabel = new JLabel(title);
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
            headerPanel.add(titleLabel, BorderLayout.WEST);
            
            // Close button
            if (analyticsDTO.isClosable()) {
                JButton closeButton = new JButton("✕");
                closeButton.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                closeButton.setForeground(Color.WHITE);
                closeButton.setBackground(new Color(0, 0, 0, 0));
                closeButton.setBorderPainted(false);
                closeButton.setFocusPainted(false);
                closeButton.setContentAreaFilled(false);
                closeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
                closeButton.addActionListener(e -> close());
                headerPanel.add(closeButton, BorderLayout.EAST);
            }
            
            return headerPanel;
        }
        
        private JPanel createContentPanel() {
            JPanel contentPanel = new JPanel();
            contentPanel.setBackground(BACKGROUND_COLOR);
            contentPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            
            boolean hasContent = false;
            
            if (analyticsDTO.getAnalyticsType() == AnalyticsType.METRICS) {
                if (!analyticsDTO.getMetricItems().isEmpty()) {
                    contentPanel.setLayout(new GridLayout(0, 2, 15, 15));
                    for (MetricItem item : analyticsDTO.getMetricItems()) {
                        contentPanel.add(createMetricCard(item));
                        hasContent = true;
                    }
                } else if (!analyticsDTO.getMetrics().isEmpty()) {
                    contentPanel.setLayout(new GridLayout(0, 2, 15, 15));
                    for (Map.Entry<String, Object> entry : analyticsDTO.getMetrics().entrySet()) {
                        MetricItem item = new MetricItem(entry.getKey(), String.valueOf(entry.getValue()));
                        contentPanel.add(createMetricCard(item));
                        hasContent = true;
                    }
                }
            } else if (analyticsDTO.getAnalyticsType() == AnalyticsType.STATISTICS) {
                contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
                if (!analyticsDTO.getMetrics().isEmpty()) {
                    for (Map.Entry<String, Object> entry : analyticsDTO.getMetrics().entrySet()) {
                        JPanel statRow = createStatRow(entry.getKey(), String.valueOf(entry.getValue()));
                        contentPanel.add(statRow);
                        contentPanel.add(Box.createVerticalStrut(10));
                        hasContent = true;
                    }
                }
            } else {
                // Default: show as list
                contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
                if (!analyticsDTO.getMetrics().isEmpty()) {
                    for (Map.Entry<String, Object> entry : analyticsDTO.getMetrics().entrySet()) {
                        JLabel label = new JLabel("<html><b>" + entry.getKey() + ":</b> " + entry.getValue() + "</html>");
                        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                        label.setForeground(TEXT_COLOR);
                        contentPanel.add(label);
                        contentPanel.add(Box.createVerticalStrut(8));
                        hasContent = true;
                    }
                }
            }
            
            // Show message if no content
            if (!hasContent) {
                contentPanel.setLayout(new BorderLayout());
                JLabel noDataLabel = new JLabel("<html><center>No analytics data available</center></html>");
                noDataLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                noDataLabel.setForeground(new Color(150, 150, 150));
                noDataLabel.setHorizontalAlignment(SwingConstants.CENTER);
                contentPanel.add(noDataLabel, BorderLayout.CENTER);
            }
            
            return contentPanel;
        }
        
        private JPanel createMetricCard(MetricItem item) {
            JPanel card = new JPanel(new BorderLayout());
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
            ));
            card.setPreferredSize(new Dimension(200, 100));
            
            // Label
            JLabel label = new JLabel(item.getLabel());
            label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            label.setForeground(new Color(100, 100, 100));
            card.add(label, BorderLayout.NORTH);
            
            // Value
            JLabel valueLabel = new JLabel(item.getFormattedValue());
            valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
            valueLabel.setForeground(item.getColor());
            card.add(valueLabel, BorderLayout.CENTER);
            
            // Trend indicator (if available)
            if (item.getTrend() != null && !item.getTrend().isEmpty()) {
                String trendIcon = "";
                Color trendColor = Color.GRAY;
                switch (item.getTrend().toLowerCase()) {
                    case "up":
                        trendIcon = "↑";
                        trendColor = new Color(76, 175, 80);
                        break;
                    case "down":
                        trendIcon = "↓";
                        trendColor = new Color(244, 67, 54);
                        break;
                    case "stable":
                        trendIcon = "→";
                        trendColor = Color.GRAY;
                        break;
                }
                JLabel trendLabel = new JLabel(trendIcon);
                trendLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
                trendLabel.setForeground(trendColor);
                card.add(trendLabel, BorderLayout.EAST);
            }
            
            return card;
        }
        
        private JPanel createStatRow(String label, String value) {
            JPanel row = new JPanel(new BorderLayout());
            row.setBackground(BACKGROUND_COLOR);
            row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            
            JLabel labelComponent = new JLabel(label + ":");
            labelComponent.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            labelComponent.setForeground(new Color(100, 100, 100));
            
            JLabel valueComponent = new JLabel(value);
            valueComponent.setFont(new Font("Segoe UI", Font.BOLD, 14));
            valueComponent.setForeground(TEXT_COLOR);
            
            row.add(labelComponent, BorderLayout.WEST);
            row.add(valueComponent, BorderLayout.EAST);
            
            return row;
        }
        
        private JPanel createFooterPanel() {
            JPanel footerPanel = new JPanel(new BorderLayout());
            footerPanel.setBackground(BACKGROUND_COLOR);
            footerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(220, 220, 220)),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
            ));
            
            JLabel descriptionLabel = new JLabel("<html>" + analyticsDTO.getDescription() + "</html>");
            descriptionLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            descriptionLabel.setForeground(new Color(100, 100, 100));
            footerPanel.add(descriptionLabel, BorderLayout.CENTER);
            
            // Timestamp
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            JLabel timestampLabel = new JLabel(analyticsDTO.getTimestamp().format(formatter));
            timestampLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            timestampLabel.setForeground(new Color(150, 150, 150));
            footerPanel.add(timestampLabel, BorderLayout.EAST);
            
            return footerPanel;
        }
        
        private void setupAutoClose(int durationMs) {
            autoCloseTimer = new javax.swing.Timer(durationMs, e -> close());
            autoCloseTimer.setRepeats(false);
        }
        
        public void show() {
            try {
                // Validate and pack the dialog
                dialog.validate();
                dialog.pack();
                
                // Ensure minimum size
                Dimension currentSize = dialog.getSize();
                if (currentSize.width < DEFAULT_WIDTH) {
                    dialog.setSize(DEFAULT_WIDTH, currentSize.height);
                }
                if (currentSize.height < DEFAULT_HEIGHT) {
                    dialog.setSize(dialog.getWidth(), DEFAULT_HEIGHT);
                }
                
                // Re-center after sizing
                GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
                GraphicsDevice gd = ge.getDefaultScreenDevice();
                Rectangle bounds = gd.getDefaultConfiguration().getBounds();
                int x = bounds.x + (bounds.width - dialog.getWidth()) / 2;
                int y = bounds.y + (bounds.height - dialog.getHeight()) / 2;
                dialog.setLocation(x, y);
                
                // Make visible
                dialog.setVisible(true);
                dialog.toFront();
                dialog.repaint();
                
                System.out.println("Dialog shown: " + dialog.getTitle() + ", Size: " + dialog.getSize() + ", Location: " + dialog.getLocation());
                
                if (autoCloseTimer != null) {
                    autoCloseTimer.start();
                }
            } catch (Exception e) {
                System.err.println("Error showing analytics dialog: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        public void close() {
            if (isClosing.getAndSet(true)) {
                return; // Already closing
            }
            
            if (autoCloseTimer != null) {
                autoCloseTimer.stop();
            }
            
            if (currentAnalyticsWindow == this) {
                currentAnalyticsWindow = null;
            }
            
            if (analyticsDTO.getOnCloseAction() != null) {
                analyticsDTO.getOnCloseAction().run();
            }
            
            dialog.dispose();
        }
    }
    
    /**
     * Test main method
     */
    public static void main(String[] args) {
        // Run on Event Dispatch Thread for Swing components
        SwingUtilities.invokeLater(() -> {
            try {
                // Example 1: Show metrics with Map
                Map<String, Object> metrics = new HashMap<>();
                metrics.put("Total Claims", 1250);
                metrics.put("Processed", 1180);
                metrics.put("Pending", 70);
                metrics.put("Success Rate", "94.4%");
                showMetrics("Billing Analytics", metrics);
                
                // Example 2: Show metric items with trends (after delay)
                javax.swing.Timer timer = new javax.swing.Timer(5000, e -> {
                    List<MetricItem> items = new ArrayList<>();
                    MetricItem item1 = new MetricItem("Revenue", "125,000", "$");
                    item1.setTrend("up");
                    item1.setColor(new Color(76, 175, 80));
                    items.add(item1);
                    
                    MetricItem item2 = new MetricItem("Claims Today", "45");
                    item2.setTrend("up");
                    item2.setColor(new Color(33, 150, 243));
                    items.add(item2);
                    
                    MetricItem item3 = new MetricItem("Error Rate", "2.5", "%");
                    item3.setTrend("down");
                    item3.setColor(new Color(244, 67, 54));
                    items.add(item3);
                    
                    MetricItem item4 = new MetricItem("Avg Processing Time", "3.2", "min");
                    item4.setTrend("stable");
                    items.add(item4);
                    
                    AnalyticsDTO dto = new AnalyticsDTO(AnalyticsType.METRICS, "Performance Metrics");
                    dto.setMetricItems(items);
                    dto.setDescription("Real-time analytics dashboard");
                    showAnalytics(dto);
                    ((javax.swing.Timer) e.getSource()).stop();
                });
                timer.setRepeats(false);
                timer.start();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Error showing analytics: " + e.getMessage(), 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}

