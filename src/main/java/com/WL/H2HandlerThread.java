package com.WL;

import com.WL.util.RootPath;

import org.sikuli.basics.Settings;
import org.sikuli.script.*;

public class H2HandlerThread implements Runnable {

    @Override
    public void run() {

        Screen sc = new Screen();

        // OPTIONAL:
        Settings.AutoWaitTimeout = 0;

        String[] images = {

                "ads.avnh.png",
                "GeneralPool.png",
                "Tryagain.png",
                "skipForNow.png",
                "meditechWeb.png",
                "logon.png",
                "Signon.png",
                "retry.png",
                "Reset.png",
                "Terminate.png",
                "LaunchNewSession.png",
                "clickhere.png",
                "Authorizaton&referral.png",
                "return.png"
        };

        while (true) {

            System.out.println("running thread");

            for (String img : images) {

                try {

                    String path =
                            RootPath.BASE_DIR
                                    + "/resources/images/"
                                    + img;

                    // FAST SEARCH
                    Match match =
                            sc.exists(path, 0);

                    // IF FOUND
                    if (match != null) {

                        System.out.println(
                                "FOUND: " + img);

                        // CLICK WITHOUT RE-SEARCH
                        sc.doubleClick(match);

                        Thread.sleep(1500);
                    }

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

        Thread thread =
                new Thread(new H2HandlerThread());

        thread.start();
    }
}