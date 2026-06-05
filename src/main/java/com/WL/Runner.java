package com.WL;

import java.io.IOException;

public class Runner {

    public static void main(String[] args) throws InterruptedException, IOException, Exception {
	// TODO Auto-generated method stub
	Thread.sleep(3000);
	H2FLow flow = new H2FLow();
	flow.executeFlow();
    }

}
