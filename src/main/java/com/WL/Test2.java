package com.WL;

import java.awt.event.KeyEvent;
import java.io.IOException;

import com.WL.core.SikuliService;
import com.WL.util.RobotUtil;

public class Test2 {
	static SikuliService sk = new SikuliService();

	static void search(String claimNum) throws InterruptedException {

		Services.criteria();

	}

	public static void main(String[] args) throws InterruptedException, IOException {
		System.out.println("Click inside the document pane. Page Down will be sent in 5 seconds.");
		Thread.sleep(3000);
		
		
		
		 SikuliService.anchorClickPercentage("close.png", 0, 2, 0, 60);
	}
}
