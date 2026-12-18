package com.WL.util;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Runs any existing main class with the log overlay switched on,
 * without changing that class.
 *
 * Usage:
 *   java ... com.WL.logview.LogLauncher <fully.qualified.MainClass> [args...]
 *
 * Example:
 *   java ... com.WL.logview.LogLauncher H2_NCHcoding.flow
 */
public final class LogLauncher {

    public static void main(String[] args) throws Throwable {
        

        LogOverlay.install();
System.out.println("jlsjfj");
        Class<?> target = Class.forName(args[0]);
        Method main = target.getMethod("main", String[].class);
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        try {
            main.invoke(null, (Object) rest);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause();
        } finally {
            // Close the overlay so the JavaFX thread doesn't keep the JVM alive.
            // The JVM then ends exactly as it would without the overlay.
            LogOverlay.shutdown();
        }
    }
}
