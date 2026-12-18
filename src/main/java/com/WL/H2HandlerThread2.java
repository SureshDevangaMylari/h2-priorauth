package com.WL;

import com.WL.util.RootPath;

import org.sikuli.basics.Settings;
import org.sikuli.script.*;

public class H2HandlerThread2 implements Runnable {
	private volatile boolean running = false;
    private Thread workerThread;

    public void startThread() {
        running = true;
        workerThread = new Thread(this);
        workerThread.start();
    }

    public void stopThread() {
        running = false;
        if (workerThread != null) {
            workerThread.interrupt(); // Wakes it up instantly if sleeping
        }
    }
	@Override
	public void run() {
	    Screen sc = new Screen();
	    Settings.AutoWaitTimeout = 0;

	    String[] images = {
	        "ads.avnh.png", "GeneralPool.png", "Tryagain.png", "skipForNow.png",
	        "logon.png", "login_web.png", "login2.png", "retry.png", "Reset.png", "Terminate.png",
	        "LaunchNewSession.png", "Authorizaton&referral.png", "Authorizaton&referral2.png", "return.png",
	        "login-btn-med.png" 
	    };

	    while (running) {
	        System.out.println("running thread");

	        for (String img : images) {
	            // Check interruption status inside the loop as well
	            if (Thread.currentThread().isInterrupted()) {
	                break;
	            }

	            try {
	                String path = RootPath.BASE_DIR + "/resources/images/" + img;
	                Match match = sc.exists(path, 0);

	                if (match != null) {
	                    Thread.sleep(1500);
	                    System.out.println("FOUND: " + img);
	                    sc.doubleClick(match);
	                    Thread.sleep(1000);
	                    System.out.println("clicked => " + img);
	                }
	            } catch (InterruptedException e) {
	                // CRITICAL: Restore the interrupt flag and exit the thread
	                Thread.currentThread().interrupt();
	                System.out.println("Thread interrupted and stopping safely.");
	                return; 
	            } catch (Exception e) {
	                // Ignore other non-critical errors (like Sikuli image-not-found exceptions)
	            }
	        }

	        System.out.println("end loop");

	        try {
	            Thread.sleep(200);
	        } catch (InterruptedException e) {
	            // CRITICAL: Restore the interrupt flag and exit the thread
	            Thread.currentThread().interrupt();
	            System.out.println("Thread interrupted during sleep and stopping safely.");
	            return;
	        }
	    }
	}
 

	public static void main(String[] args) {

		H2HandlerThread2 handler = new H2HandlerThread2();
        handler.startThread();

	}
}