package com.WL.util;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class RegionPercentTool extends JFrame {

    private Point start;
    private Point end;
    private Rectangle rect;

    public RegionPercentTool() {
        setUndecorated(true);
        setAlwaysOnTop(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // Check and enable window translucency if supported by the OS/JRE
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice gd = ge.getDefaultScreenDevice();
        if (gd.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT)) {
            setBackground(new Color(0, 0, 0, 40)); // Light dark tint
        } else {
            // Fallback if translucency isn't fully supported natively
            setBackground(new Color(255, 255, 255, 0));
        }

        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                
                // Enable anti-aliasing for smooth rendering
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // 1. Draw the glass overlay across the entire screen
                g2.setColor(new Color(20, 30, 40, 50)); // Semi-transparent dark slate tint
                g2.fillRect(0, 0, getWidth(), getHeight());

                // 2. Draw the selection rectangle if it exists
                if (rect != null) {
                    // Clear / highlight the selected area (makes it look like a clear window cutout)
                    g2.setComposite(AlphaComposite.Clear);
                    g2.fillRect(rect.x, rect.y, rect.width, rect.height);
                    
                    // Reset composite to draw the red border
                    g2.setComposite(AlphaComposite.SrcOver);
                    g2.setColor(Color.RED);
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRect(rect.x, rect.y, rect.width, rect.height);
                }
            }
        };

        // Crucial: Make panel non-opaque so background transparency shows through
        panel.setOpaque(false);
        setContentPane(panel);

        // Mouse pressed
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                start = e.getPoint();
                end = start;
                rect = new Rectangle();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                end = e.getPoint();
                buildRect();
                calculatePercentages();
                dispose();
            }
        });

        // Mouse drag
        panel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                end = e.getPoint();
                buildRect();
                repaint();
            }
        });
    }

    private void buildRect() {
        rect = new Rectangle(
                Math.min(start.x, end.x),
                Math.min(start.y, end.y),
                Math.abs(start.x - end.x),
                Math.abs(start.y - end.y)
        );
    }

    private void calculatePercentages() {
        if (rect == null || rect.width == 0 || rect.height == 0) return;
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();

        double xPct = (rect.x * 100.0) / screen.width;
        double yPct = (rect.y * 100.0) / screen.height;
        double wPct = (rect.width * 100.0) / screen.width;
        double hPct = (rect.height * 100.0) / screen.height;

        System.out.println("========== REGION % COORDINATES ==========");
        System.out.printf("X %%      : %.2f%%\n", xPct);
        System.out.printf("Y %%      : %.2f%%\n", yPct);
        System.out.printf("Width %%  : %.2f%%\n", wPct);
        System.out.printf("Height %% : %.2f%%\n", hPct);
        System.out.println("==========================================");
    }

    public static void main(String[] args) throws InterruptedException {
    	Thread.sleep(3000);
        SwingUtilities.invokeLater(() -> {
            RegionPercentTool tool = new RegionPercentTool();
            tool.setVisible(true);
        });
    }
}