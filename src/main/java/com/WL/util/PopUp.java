package com.WL.util;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.concurrent.atomic.AtomicBoolean;

public class PopUp {

    public enum StatusType {
        SUCCESS, ERROR, WARNING, INFO
    }

    private static final int SNACKBAR_WIDTH   = 350;
    private static final int SNACKBAR_HEIGHT  = 60;
    private static final int SNACKBAR_MARGIN  = 20;

    private static volatile SnackbarWindow currentSnackbar = null;

    /**
     * Shows a snackbar that stays visible until {@link #showSnackbarOff()} is called.
     *
     * @param message    text to display
     * @param statusType determines the background colour
     */
    public static void showSnackbarOn(String message, StatusType statusType) {
	SwingUtilities.invokeLater(() -> {
	    dismissSnackbar();
//	    SnackbarWindow snackbar = new SnackbarWindow(message, statusType, 0);
//	    currentSnackbar = snackbar;
////	    snackbar.show();
	});
    }

    /**
     * Shows a snackbar for 1 second then automatically dismisses it.
     *
     * @param message    text to display
     * @param statusType determines the background colour
     */
    public static void showSnackbarOf(String message, StatusType statusType) {
	showSnackbarOf(message, statusType, 1000);
    }

    /**
     * Shows a snackbar for the given duration (ms) then automatically dismisses it.
     *
     * @param message     text to display
     * @param statusType  determines the background colour
     * @param durationMs  how long to keep it visible in milliseconds
     */
    public static void showSnackbarOf(String message, StatusType statusType, int durationMs) {
	SwingUtilities.invokeLater(() -> {
	    dismissSnackbar();
	    SnackbarWindow snackbar = new SnackbarWindow(message, statusType, durationMs);
	    snackbar.show();
	});
    }

    /**
     * Dismisses the current snackbar if one is visible.
     */
    public static void showSnackbarOff() {
	SwingUtilities.invokeLater(PopUp::dismissSnackbar);
    }

    private static void dismissSnackbar() {
	if (currentSnackbar != null) {
	    currentSnackbar.close();
	    currentSnackbar = null;
	}
    }

    // ── SnackbarWindow ────────────────────────────────────────────────────────

    private static class SnackbarWindow {
	private final JWindow window;
	private Timer autoCloseTimer;
	private final Timer slideTimer;
	private final AtomicBoolean isClosing = new AtomicBoolean(false);
	private final int targetY;
	private final int startY;

	SnackbarWindow(String message, StatusType statusType, int durationMs) {
	    GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
	    Rectangle bounds = ge.getDefaultScreenDevice().getDefaultConfiguration().getBounds();

	    int x = bounds.x + (bounds.width - SNACKBAR_WIDTH) / 2;
	    targetY = bounds.y + bounds.height - SNACKBAR_HEIGHT - SNACKBAR_MARGIN;
	    startY  = bounds.y + bounds.height;

	    window = new JWindow();
	    window.setAlwaysOnTop(true);
	    window.setFocusableWindowState(false);
	    window.setSize(SNACKBAR_WIDTH, SNACKBAR_HEIGHT);
	    window.setLocation(x, startY);
	    window.setLayout(new BorderLayout());

	    JPanel panel = new JPanel(new BorderLayout(10, 0));
	    panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 12));
	    panel.setBackground(statusColor(statusType));

	    JLabel label = new JLabel("<html><body style='width:" + (SNACKBAR_WIDTH - 80) + "px;'>"
		    + escapeHtml(message) + "</body></html>");
	    label.setForeground(Color.WHITE);
	    label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
	    panel.add(label, BorderLayout.CENTER);

	    JButton closeBtn = new JButton("✕");
	    closeBtn.setForeground(Color.WHITE);
	    closeBtn.setBorderPainted(false);
	    closeBtn.setContentAreaFilled(false);
	    closeBtn.setFocusPainted(false);
	    closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
	    closeBtn.addActionListener(e -> close());
	    panel.add(closeBtn, BorderLayout.EAST);

	    window.add(panel);

	    // slide-in animation
	    int[] step = {0};
	    int steps = 20;
	    int distance = startY - targetY;
	    slideTimer = new Timer(15, e -> {
		if (step[0] >= steps) { ((Timer) e.getSource()).stop(); return; }
		double p = 1 - Math.pow(1 - (double) step[0] / steps, 3);
		window.setLocation(window.getX(), (int) (startY - distance * p));
		step[0]++;
	    });

	    if (durationMs > 0) {
		autoCloseTimer = new Timer(durationMs, e -> close());
		autoCloseTimer.setRepeats(false);
	    }
	}

	void show() {
	    window.setVisible(true);
	    slideTimer.start();
	    if (autoCloseTimer != null) autoCloseTimer.start();
	}

	void close() {
	    if (isClosing.getAndSet(true)) return;
	    if (currentSnackbar == this) currentSnackbar = null;
	    if (autoCloseTimer != null) autoCloseTimer.stop();

	    int startYPos = window.getY();
	    Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
		    .getDefaultScreenDevice().getDefaultConfiguration().getBounds();
	    int endY = bounds.y + bounds.height;
	    int distance = endY - startYPos;
	    int[] step = {0};
	    int steps = 15;
	    Timer t = new Timer(15, null);
	    t.addActionListener(new ActionListener() {
		@Override public void actionPerformed(ActionEvent e) {
		    if (step[0] >= steps) { t.stop(); window.dispose(); return; }
		    double p = Math.pow((double) step[0] / steps, 2);
		    window.setLocation(window.getX(), (int) (startYPos + distance * p));
		    step[0]++;
		}
	    });
	    t.start();
	}

	private static Color statusColor(StatusType type) {
	    switch (type) {
		case SUCCESS: return new Color(76,  175,  80);
		case ERROR:   return new Color(244,  67,  54);
		case WARNING: return new Color(255, 152,   0);
		case INFO:    return new Color(60,  150, 243);
		default:      return new Color(97,   97,  97);
	    }
	}

	private static String escapeHtml(String text) {
	    return text.replace("&", "&amp;").replace("<", "&lt;")
		       .replace(">", "&gt;").replace("\"", "&quot;");
	}
    }
}
