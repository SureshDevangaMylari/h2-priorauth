package com.WL;

import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.sikuli.script.Key;

import com.WL.core.SikuliService;
import com.WL.util.BillingNotesImpl;
import com.WL.util.PopUp;
import com.WL.util.QwenImageExtractorService;
import com.WL.util.PopUp.StatusType;
import com.WL.util.RobotUtil;
import com.WL.util.ScreenshotService;
import com.WL.util.TextService;

import gnu.cajo.Cajo.Searchable;

public class Test2 {
    static SikuliService sk = new SikuliService();

    static void search(String claimNum) throws InterruptedException {

	TextService.findTextLocation(claimNum, 0, 0, 0, 0);

    }

    public static void main(String[] args) throws InterruptedException, IOException {
	try {
	    System.out.println("====================...");
	    Thread.sleep(10000);
	    sk.click("fullScreen.png");
	    sk.click("maximize.png");

	} catch (Exception e) {
	    e.printStackTrace();
	    // TODO: handle exception
	}

    }
}
