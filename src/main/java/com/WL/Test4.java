package com.WL;

import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import org.sikuli.script.Key;
import org.sikuli.script.Location;

import com.WL.core.SikuliService;
import com.WL.util.BillingNotesActionService;
import com.WL.util.BillingNotesImpl;
import com.WL.util.NotepadService;
import com.WL.util.PopUp;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.automation.ai.ClaimDataExtractor;
import com.automation.ai.EligibilityReader;

import gnu.cajo.Cajo.Searchable;

public class Test4 {
    static SikuliService sikuli = new SikuliService();

    static void search(String claimNum) throws InterruptedException {

//	TextService.findTextLocation(claimNum, 0, 0, 0, 0);

	System.out.println(" the end");
	Thread.sleep(2000000);
    }
    

    public static void main(String[] args) throws InterruptedException, IOException {
	try {
	    Thread.sleep(3000);
	    Thread thread2 = new Thread(new H2HandlerThread());

	    thread2.start();
	    H2Service hs = new H2Service();
	    H2FLow hf = new H2FLow();
	    hs.loginApp();
//	    hs.singleMode();
	    Thread.sleep(5000);
	    hf.executeFlow();

	} catch (Exception e) {
	    // TODO: handle exception
	}

    }

}
