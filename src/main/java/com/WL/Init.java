package com.WL;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

import org.sikuli.script.App;

import com.WL.core.SikuliService;
import com.WL.util.RobotUtil;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class Init {

    public static void main(String[] args) throws Exception {
	H2FLow flow = new H2FLow();
//	try (Playwright playwright = Playwright.create()) {
//	    Browser browser = playwright.chromium().connectOverCDP("http://localhost:9222");
//	    // Use eisting context or create a new one
//	    BrowserContext context = browser.contexts().isEmpty() ? browser.newContext() : browser.contexts().get(0);

	Init i = new Init();

	Thread loginThread = new Thread(() -> {

	    try {
		i.login();
	    } catch (InterruptedException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	    }
	    

	});
	i.login();
	flow.executeFlow();
	Thread thread2 = new Thread(new H2HandlerThread());

	thread2.start();

//	}
    }

    void login() throws InterruptedException {
//	App.open("chrome");
	handleThreads();
	App.open("C:\\Program Files\\Omnissa\\Omnissa Horizon Client\\horizon-client.exe");
	System.out.println("C:\\Program Files\\Omnissa\\Omnissa Horizon Client\\horizon-client.exe");

	SikuliService.doubleClick("ads.avnh");
	SikuliService.doubleClick("meditechWeb.png");
	// meditecglogin
	// meditechWeb
	// retry

    }

    void handleThreads() {

	Thread th = new Thread(() -> {

	    
	});
    }
}

// "C:\Program Files\Google\Chrome\Application\chrome.exe" --remote-debugging-port=9222 --user-data-dir="C:\playwright"
//37