package com.WL;

import com.WL.util.RootPath;
import com.WL.util.TextService;

import org.sikuli.basics.Settings;
import org.sikuli.script.*;

public class H2HandlerThread implements Runnable {

    @Override
    public void run() {

	 
	TextService tx = new TextService();
	// OPTIONAL:
	Settings.AutoWaitTimeout = 0;

	String[] images = {

		"Return", "Try again", "logon","log in", "Signon", "Reset", "Terminate", "Launch New Session" };

	while (true) {

	    System.out.println("running thread");

	    for (String img : images) {

		try {

		   
		    tx.doubleClickText(img, 2);
System.out.println("clicked text {}" +img);
		} catch (Exception e) {

		    // IGNORE
		}
	    }

	    System.out.println("end loop");

	    try {
		Thread.sleep(200);
	    } catch (Exception e) {
	    }
	}
    }

    public static void main(String[] args) {

	Thread thread = new Thread(new H2HandlerThread());

        thread.start();
    }
}