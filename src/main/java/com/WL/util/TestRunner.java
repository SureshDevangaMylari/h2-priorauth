package com.WL.util;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;

public class TestRunner {
    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            return;
        }

        String apiUrl = "http://10.1.242.250:8000/v1/chat/completions";
        String mode = args[0].toLowerCase();

        try {
            if ("chat".equals(mode)) {
                String systemPrompt = args.length > 1 ? args[1] : "You are a JSON assistant. Respond in JSON.";
                String userPrompt = args.length > 2 ? args[2] : "List states and capitals in JSON format";
                ChatToSelfHostedService chatSvc = new ChatToSelfHostedService(apiUrl);
                String resp = chatSvc.chat(systemPrompt, userPrompt);
                System.out.println("Chat response:\n" + resp);
                saveLastChatOutput(resp);
            } else if ("image".equals(mode)) {
                String imagePath = args.length > 1 ? args[1] : "screenshots/details.png";
                String prompt = args.length > 2 ? args[2] : "give like json format {state:capital";
                SelfHostedAIService svc = new SelfHostedAIService(apiUrl);
                String raw = svc.sendImageWithPrompt(new File(imagePath), "Return ONLY valid JSON.", prompt, 0.2, 512, 0.9);
                System.out.println("Image response:\n" + raw);
                saveLastChatOutput(raw);
            } else {
                System.err.println("Unknown mode: " + mode);
                printUsage();
            }
        } catch (IOException e) {
            System.err.println("Error during request: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void saveLastChatOutput(String text) {
        try {
            Path dir = Path.of("chat_readings");
            if (!Files.exists(dir)) Files.createDirectories(dir);
            String fileName = "last_chat_output.txt";
            Path out = dir.resolve(fileName);
            try (FileWriter fw = new FileWriter(out.toFile(), false)) {
                fw.write("Timestamp: " + ZonedDateTime.now().toString() + System.lineSeparator());
                fw.write("----" + System.lineSeparator());
                fw.write(text == null ? "" : text);
                fw.write(System.lineSeparator());
            }
            System.out.println("Saved last chat output to: " + out.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to save last chat output: " + e.getMessage());
        }
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java com.WL.util.TestRunner chat [systemPrompt] [userPrompt]");
        System.out.println("  java com.WL.util.TestRunner image [imagePath] [imagePrompt]");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  java com.WL.util.TestRunner chat \"You are a JSON assistant.\" \"List states and capitals in JSON\"");
        System.out.println("  java com.WL.util.TestRunner image screenshots/testDemo.png \"give like json format {state:capital\"");
    }
}

 