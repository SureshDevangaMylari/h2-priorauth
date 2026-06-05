package com.WL.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for measuring elapsed time between start and stop calls.
 * Can return time in seconds or minutes.
 */
public class TimeUtil {
    private static final Logger logger = LoggerFactory.getLogger(TimeUtil.class);
    private long startTime;
    private boolean isStarted;

    /**
     * Starts the timer. Records the current time.
     */
    public void start() {
        startTime = System.currentTimeMillis();
        isStarted = true;
        logger.info("Timer started at: {}", startTime);
    }

    /**
     * Stops the timer and returns the elapsed time in seconds.
     * 
     * @return Elapsed time in seconds, or -1 if start() was not called
     */
    public double stopInSeconds() {
        if (!isStarted) {
            logger.error("Timer was not started. Call start() first.");
            return -1;
        }
        long endTime = System.currentTimeMillis();
        double elapsedSeconds = (endTime - startTime) / 1000.0;
        logger.info("Timer stopped. Elapsed time: {} seconds", elapsedSeconds);
        isStarted = false;
        return elapsedSeconds;
    }

    /**
     * Stops the timer and returns the elapsed time in minutes.
     * 
     * @return Elapsed time in minutes, or -1 if start() was not called
     */
    public double stopInMinutes() {
        if (!isStarted) {
            logger.error("Timer was not started. Call start() first.");
            return -1;
        }
        long endTime = System.currentTimeMillis();
        double elapsedMinutes = (endTime - startTime) / 60000.0;
        logger.info("Timer stopped. Elapsed time: {} minutes", elapsedMinutes);
        isStarted = false;
        return elapsedMinutes;
    }

    /**
     * Stops the timer and returns the elapsed time in seconds (default method).
     * 
     * @return Elapsed time in seconds, or -1 if start() was not called
     */
    public double stop() {
        return stopInSeconds();
    }

    /**
     * Gets the elapsed time in seconds without stopping the timer.
     * 
     * @return Elapsed time in seconds since start(), or -1 if start() was not called
     */
    public double getElapsedSeconds() {
        if (!isStarted) {
            logger.error("Timer was not started. Call start() first.");
            return -1;
        }
        long currentTime = System.currentTimeMillis();
        return (currentTime - startTime) / 1000.0;
    }

    /**
     * Gets the elapsed time in minutes without stopping the timer.
     * 
     * @return Elapsed time in minutes since start(), or -1 if start() was not called
     */
    public double getElapsedMinutes() {
        if (!isStarted) {
            logger.error("Timer was not started. Call start() first.");
            return -1;
        }
        long currentTime = System.currentTimeMillis();
        return (currentTime - startTime) / 60000.0;
    }

    /**
     * Resets the timer. Can be used to restart timing without creating a new instance.
     */
    public void reset() {
        isStarted = false;
        startTime = 0;
        logger.info("Timer reset");
    }

    /**
     * Static convenience method to create a new timer, start it, and return it.
     * 
     * @return A new TimeUtil instance with timer already started
     */
    public static TimeUtil createAndStart() {
        TimeUtil timer = new TimeUtil();
        timer.start();
        return timer;
    }
}

