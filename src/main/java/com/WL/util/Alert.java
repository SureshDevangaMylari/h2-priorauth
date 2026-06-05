package com.WL.util;

import org.sikuli.script.*;

public class Alert {
    public static void main(String[] args) {

        Screen screen = new Screen();

        int screenW = screen.getW();
        int screenH = screen.getH();

        // Popup size
        int width = 300;
        int height = 80;

        // Bottom-left corner
        int x = 10;              // small margin from left
        int y = screenH - height - 10;  // 10px above bottom

        // Create region
        Region popupRegion = new Region(x, y, width, height);
        popupRegion.setROI(x, y, width, height);

        // Show popup
    }
}
