package com.automation.ai;

import java.io.IOException;
import java.util.Map;

import org.sikuli.script.FindFailed;
import org.sikuli.script.Screen;

import com.WL.util.PopUp;
import com.WL.util.ScreenshotService;

public class Test6 {

    public static void main(String[] args) throws IOException, InterruptedException, FindFailed {
	// TODO Auto-generated method stub
	Thread.sleep(3000);
	Screen sc = new Screen();
//sc.click("test.png");

	String s = "all si well";

	System.out.println(s.substring(0, 4));
	
    }

}
