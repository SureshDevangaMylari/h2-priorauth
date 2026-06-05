package com.WL;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.FrameLocator;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
// "C:\Program Files\Google\Chrome\Application\chrome.exe" --remote-debugging-port=9222 --user-data-dir="C:\chrome-debug-profile"

public class PlayTest {
    public static final Logger logger = LogManager.getLogger(PlayTest.class);

    public static void main(String[] args) throws Exception {
	String casenumber = "PT002";
	String pin = "029378";
	try (Playwright playwright = Playwright.create()) {
	    Browser browser = playwright.chromium().connectOverCDP("http://localhost:9223");

	    // Use eisting context or create a new one
	    BrowserContext context = browser.contexts().isEmpty() ? browser.newContext() : browser.contexts().get(0);
	    Map data = new HashMap();
	    data.put("patientName", "Treasure Phillippi");
	    data.put("lastName", data);
	    Page page = context.pages().get(0);
	    H2Service h2 = new H2Service();
	    h2.login(page);
//	    as.dofilter(page);

	    Page page2 = null;
	   
	    try {

		page.pause();

	    } catch (Exception e) {
		// TODO: handle exception
		page.pause();
		e.printStackTrace();

	    }

	} catch (Exception e) {
	    // TODO: handle exception
	    e.printStackTrace();

	}
	// ---- LOGIN FLOW ----

    }

    private Object getLocator(Page page, String methodName, Object... args) throws Exception {
	Class<?>[] types = java.util.Arrays.stream(args).map(Object::getClass).toArray(Class<?>[]::new);
	return page.getClass().getMethod(methodName, types).invoke(page, args);
    }

}
