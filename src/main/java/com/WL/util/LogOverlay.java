package com.WL.util;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.builder.api.AppenderComponentBuilder;
import org.apache.logging.log4j.core.config.builder.api.ComponentBuilder;
import org.apache.logging.log4j.core.config.builder.api.ConfigurationBuilder;
import org.apache.logging.log4j.core.config.builder.api.ConfigurationBuilderFactory;
import org.apache.logging.log4j.core.config.builder.api.LayoutComponentBuilder;
import org.apache.logging.log4j.core.config.builder.impl.BuiltConfiguration;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Small always-on-top JavaFX log window in the bottom-right corner of the screen,
 * plus a log4j2 log file of everything printed.
 *
 * It replaces System.out / System.err with "tee" streams: everything still goes
 * to the normal console, is copied to the overlay, and is stored in a log file.
 * No flow code is changed.
 *
 * Threads:
 *  - the caller's thread only puts finished lines into a queue (never blocks on UI or disk)
 *  - "log-display" daemon thread drains the queue, writes the log file and
 *    batches lines to the FX thread
 *  - JavaFX Application Thread renders the text
 */
public final class LogOverlay {

    // ---- window settings
    private static final double WIDTH_PERCENT  = 0.50;
    private static final double HEIGHT_PERCENT = 0.05;
    private static final int    MAX_CHARS      = 20_000;   // keep memory bounded
    private static final int    MAX_BATCH      = 500;

    // ---- log file settings (log4j2)
    private static final String LOG_DIR        = "logs";                       // relative to working dir
    // One file per day, written directly under its date, e.g. logs/console-2026-11-24.log.
    // Files are never deleted.
    private static final String LOG_PATTERN    = LOG_DIR + "/console-%d{yyyy-MM-dd}.log";
    private static final String LOG_LAYOUT     = "%d{yyyy-MM-dd HH:mm:ss.SSS} %-5level %msg%n";

    private static final String ERR_PREFIX = "ERR: ";

    private static final BlockingQueue<String> QUEUE = new LinkedBlockingQueue<>(10_000);
    private static volatile TextArea textArea;
    private static volatile Logger fileLog;
    private static volatile LoggerContext fileCtx;
    private static volatile boolean installed;

    private LogOverlay() {}

    /** Starts the overlay + log file and redirects System.out/err. Safe to call more than once. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;

        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        Charset cs = consoleCharset();

        try {
            startFileLog();
        } catch (Throwable t) {
            originalErr.println("[LogOverlay] log4j file logging could not start: " + t);
        }

        try {
            startFxWindow();
        } catch (Throwable t) {
            originalErr.println("[LogOverlay] JavaFX window could not start: " + t);
        }

        if (textArea == null && fileLog == null) {
            return; // nothing to feed: leave System.out/err untouched
        }

        System.setOut(new PrintStream(new TeeStream(originalOut, cs, ""), true, cs));
        System.setErr(new PrintStream(new TeeStream(originalErr, cs, ERR_PREFIX), true, cs));

        Thread display = new Thread(LogOverlay::displayLoop, "log-display");
        display.setDaemon(true);
        display.start();

        // Even if the flow ends with System.exit(...), write what is left to the file.
        Runtime.getRuntime().addShutdownHook(new Thread(LogOverlay::closeFileLog, "log-file-close"));
    }

    /** Shows the last queued lines briefly, then closes the JavaFX window/thread. */
    public static void shutdown() {
        try {
            System.out.flush();
            System.err.flush();
            Thread.sleep(300); // let the display thread push the final lines
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        closeFileLog();
        if (textArea != null) Platform.exit();
    }

    // ------------------------------------------------------------- log4j file

    /**
     * Builds a private log4j2 context in code. It is not registered globally,
     * so it does not change logback.xml or any other logging setup in the project.
     */
    private static void startFileLog() {
        ConfigurationBuilder<BuiltConfiguration> b = ConfigurationBuilderFactory.newConfigurationBuilder();
        b.setConfigurationName("LogOverlay");
        b.setStatusLevel(Level.ERROR);

        LayoutComponentBuilder layout = b.newLayout("PatternLayout")
                .addAttribute("pattern", LOG_LAYOUT)
                .addAttribute("charset", "UTF-8");

        ComponentBuilder<?> policies = b.newComponent("Policies")
                .addComponent(b.newComponent("TimeBasedTriggeringPolicy"));           // new file each day

        // No "fileName" => log4j writes straight into the dated file (no renaming at midnight)
        AppenderComponentBuilder file = b.newAppender("OverlayFile", "RollingFile")
                .addAttribute("filePattern", LOG_PATTERN)
                .addAttribute("immediateFlush", true)
                .add(layout)
                .addComponent(policies);
        b.add(file);

        b.add(b.newLogger("LogOverlay", Level.ALL)
                .add(b.newAppenderRef("OverlayFile"))
                .addAttribute("additivity", false));
        b.add(b.newRootLogger(Level.OFF));

        LoggerContext ctx = new LoggerContext("LogOverlay");
        ctx.start(b.build());
        fileCtx = ctx;
        fileLog = ctx.getLogger("LogOverlay");
    }

    private static void writeToFile(List<String> lines) {
        Logger log = fileLog;
        if (log == null) return;
        for (String s : lines) {
            if (s.startsWith(ERR_PREFIX)) {
                log.error(s.substring(ERR_PREFIX.length()));
            } else {
                log.info(s);
            }
        }
    }

    private static synchronized void closeFileLog() {
        LoggerContext ctx = fileCtx;
        if (ctx == null) return;
        List<String> rest = new ArrayList<>();
        QUEUE.drainTo(rest);          // lines not yet handled by the display thread
        writeToFile(rest);
        fileLog = null;
        fileCtx = null;
        ctx.stop();
    }

    // ------------------------------------------------------------------ FX window

    private static void startFxWindow() throws InterruptedException {
        CountDownLatch shown = new CountDownLatch(1);
        Platform.setImplicitExit(false);
        Runnable build = () -> {
            try {
                // Full screen bounds (not visual bounds) => window sits at 0 px from the
                // bottom edge, on top of the taskbar
                Rectangle2D vb = Screen.getPrimary().getBounds();
                double w = vb.getWidth() * WIDTH_PERCENT;
                double h = vb.getHeight() * HEIGHT_PERCENT;

                TextArea area = new TextArea();
                area.setEditable(false);
                area.setWrapText(true); // no horizontal scrollbar in such a small window
                area.setFocusTraversable(false);
                area.setStyle(
                        "-fx-font-family: 'Consolas'; -fx-font-size: 10px;"
                      + "-fx-control-inner-background: rgba(20,20,20,0.85);"
                      + "-fx-text-fill: #9EF09E; -fx-background-color: transparent;"
                      + "-fx-background-insets: 0; -fx-padding: 0;");

                Scene scene = new Scene(area, w, h);
                scene.setFill(Color.TRANSPARENT);
                // Hide scrollbars (mouse wheel still scrolls) and trim padding
                String css = ".text-area .scroll-bar{-fx-pref-width:0;-fx-pref-height:0;-fx-opacity:0;}"
                           + ".text-area .content{-fx-padding:1 3 1 3;}";
                scene.getStylesheets().add("data:text/css;base64,"
                        + java.util.Base64.getEncoder().encodeToString(css.getBytes(java.nio.charset.StandardCharsets.UTF_8)));

                // Hidden owner => no taskbar button for the overlay
                Stage owner = new Stage(StageStyle.UTILITY);
                owner.setOpacity(0);
                owner.setWidth(1);
                owner.setHeight(1);
                owner.setX(-10_000);
                owner.show();

                Stage stage = new Stage(StageStyle.TRANSPARENT);
                stage.initOwner(owner);
                stage.setAlwaysOnTop(true);
                stage.setResizable(false);
                stage.setScene(scene);
                stage.setX(vb.getMaxX() - w);
                stage.setY(vb.getMaxY() - h);
                stage.show();

                textArea = area;
            } finally {
                shown.countDown();
            }
        };

        try {
            Platform.startup(build);
        } catch (IllegalStateException alreadyRunning) {
            Platform.runLater(build);
        }
        // Window is shown once, before the flow starts, so it never steals focus later.
        shown.await(10, TimeUnit.SECONDS);
        if (textArea == null) throw new IllegalStateException("overlay window not created");
    }

    // ------------------------------------------------------------ display thread

    private static void displayLoop() {
        List<String> batch = new ArrayList<>();
        while (true) {
            try {
                batch.add(QUEUE.take());
                QUEUE.drainTo(batch, MAX_BATCH);

                writeToFile(batch);

                if (textArea != null) {
                    String chunk = String.join("\n", batch) + "\n";
                    Platform.runLater(() -> append(chunk));
                }
                batch.clear();
                Thread.sleep(50); // ~20 UI updates/sec max
            } catch (InterruptedException e) {
                return;
            } catch (Throwable ignored) {
                batch.clear();
                // never let display/file problems affect the application
            }
        }
    }

    private static void append(String chunk) {
        TextArea area = textArea;
        if (area == null) return;
        area.appendText(chunk);
        int len = area.getLength();
        if (len > MAX_CHARS) {
            area.deleteText(0, len - MAX_CHARS);
        }
        area.setScrollTop(Double.MAX_VALUE);
        area.positionCaret(area.getLength());
    }

    private static void offer(String line) {
        if (!QUEUE.offer(line)) {   // queue full: drop oldest rather than block the flow
            QUEUE.poll();
            QUEUE.offer(line);
        }
    }

    private static Charset consoleCharset() {
        String name = System.getProperty("stdout.encoding",
                      System.getProperty("sun.stdout.encoding"));
        try {
            return name != null ? Charset.forName(name) : Charset.defaultCharset();
        } catch (Exception e) {
            return Charset.defaultCharset();
        }
    }

    // ---------------------------------------------------------------- tee stream

    /** Writes bytes to the original console and collects complete lines for the overlay. */
    private static final class TeeStream extends OutputStream {
        private final PrintStream original;
        private final Charset charset;
        private final String prefix;
        private final ByteArrayOutputStream line = new ByteArrayOutputStream(256);

        TeeStream(PrintStream original, Charset charset, String prefix) {
            this.original = original;
            this.charset = charset;
            this.prefix = prefix;
        }

        @Override
        public synchronized void write(int b) {
            original.write(b);
            collect(b);
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) {
            original.write(b, off, len);
            for (int i = off; i < off + len; i++) collect(b[i]);
        }

        @Override
        public void flush() {
            original.flush();
        }

        private void collect(int b) {
            if (b == '\n') {
                String s = line.toString(charset);
                if (s.endsWith("\r")) s = s.substring(0, s.length() - 1);
                line.reset();
                offer(prefix + s);
            } else {
                line.write(b);
            }
        }
    }
}
