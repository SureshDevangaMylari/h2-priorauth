package com.WL;
import java.awt.*;
import java.awt.datatransfer.*;
import javax.swing.SwingUtilities;

public class ClipboardMonitor {

    public static void main(String[] args) throws Exception {

        // WAIT AFTER CTRL+C FROM SIKULI
        Thread.sleep(3000);

        for (int i = 0; i < 20; i++) {

            // FORCE AWT EVENT REFRESH
            Toolkit.getDefaultToolkit().sync();

            // READ ON EDT THREAD
            SwingUtilities.invokeAndWait(() -> {

                try {

                    // FRESH CLIPBOARD OBJECT
                    Clipboard clipboard =
                            Toolkit.getDefaultToolkit()
                                    .getSystemClipboard();

                    // FRESH TRANSFERABLE
                    Transferable transferable =
                            clipboard.getContents(null);

                    if (transferable != null &&
                            transferable.isDataFlavorSupported(
                                    DataFlavor.stringFlavor)) {

                        String value =
                                (String) transferable
                                        .getTransferData(
                                                DataFlavor.stringFlavor);

                        System.out.println(
                                "Clipboard Value = " + value);

                    } else {

                        System.out.println(
                                "No string data available");
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

            // IMPORTANT
            Thread.yield();

            Thread.sleep(1000);
        }
    }
}