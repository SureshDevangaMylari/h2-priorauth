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
        setBackground(new Color(0,0,0,40));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (rect != null) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setColor(Color.RED);
                    g2.setStroke(new BasicStroke(3));
                    g2.drawRect(rect.x, rect.y, rect.width, rect.height);
                }
            }
        };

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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RegionPercentTool tool = new RegionPercentTool();
            tool.setVisible(true);
        });
    }
}
