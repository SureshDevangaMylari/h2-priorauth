package com.WL.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.HashMap;
import java.util.Map;

public class HimerUtil {

    private static final Logger logger = LoggerFactory.getLogger(HimerUtil.class);

    private static final String BASE_URL = "http://10.1.241.22:8000";
    private static final String USERNAME = "Megana.Srinivas@waterlabs.ai"; // change if needed
    private static final String PASSWORD = "admin@123";

    private static final HttpClient httpClient = HttpClient.newHttpClient();
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // ================= AUTH =================

    public static String authenticate() {
	try {
	    Map<String, Object> credentials = new HashMap<>();
	    credentials.put("username", USERNAME);
	    credentials.put("password", PASSWORD);

	    String json = objectMapper.writeValueAsString(credentials);
	    System.out.println("AUTH request JSON: " + json);

	    HttpRequest request = HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/api/auth/token/"))
		    .header("Content-Type", "application/json").timeout(Duration.ofSeconds(15))
		    .POST(HttpRequest.BodyPublishers.ofString(json)).build();

	    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

	    System.out.println("AUTH status: " + response.statusCode());
	    System.out.println("AUTH body  : " + response.body());

	    if (response.statusCode() == 200) {
		JsonNode jsonResponse = objectMapper.readTree(response.body());
		return jsonResponse.get("token").asText();
	    } else {
		logger.error("Auth failed, status: " + response.statusCode());
		return null;
	    }
	} catch (Exception e) {
	    e.printStackTrace();
	    logger.error("Authentication error: " + e.getMessage());
	    return null;
	}
    }

    // ================= LOG EXECUTION =================

    public static boolean logExecution(String authToken, String externalAgentId, Map<String, Object> inputData,
	    Map<String, Object> outputData, String errorMessage, String errorTraceback, double executionTimeSeconds,
	    boolean success) {
	System.out.println("execution inside");
	try {
	    Map<String, Object> executionData = new HashMap<>();
	    executionData.put("external_agent_id", externalAgentId);
	    executionData.put("input_data", inputData != null ? inputData : new HashMap<>());
	    executionData.put("success", success);
	    executionData.put("execution_time_seconds", executionTimeSeconds);

	    if (outputData != null) {
		executionData.put("output_data", outputData);
	    }
	    if (errorMessage != null && !errorMessage.isEmpty()) {
		executionData.put("error_message", errorMessage);
	    }
	    if (errorTraceback != null && !errorTraceback.isEmpty()) {
		executionData.put("error_traceback", errorTraceback);
	    }

	    String json = objectMapper.writeValueAsString(executionData);
	    System.out.println("LOG request JSON: " + json);

	    HttpRequest request = HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/api/bot/log/"))
		    .header("Content-Type", "application/json").header("Authorization", "Token " + authToken)
		    .timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.ofString(json)).build();

	    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

	    System.out.println("LOG status: " + response.statusCode());
	    System.out.println("LOG body  : " + response.body());

	    boolean ok = response.statusCode() == 201;
	    if (!ok) {
		logger.error("Log failed, status: " + response.statusCode());
	    }
	    return ok;

	} catch (Exception e) {
	    e.printStackTrace();
	    logger.error("Execution logging error: " + e.getMessage());
	    return false;
	}
    }

    // ================= SIMPLE TEST / EXAMPLE =================

    public static void main(String[] args) {
	TimeUtil tu = new TimeUtil();
	tu.start();
	// 1) Authenticate
	String Auth_Token = com.WL.util.HimerUtil.authenticate();
	System.out.println("token::: " + Auth_Token);
	logger.info("token::: " + Auth_Token);

	if (Auth_Token == null || Auth_Token.isEmpty()) {
	    System.err.println("Authentication failed, cannot log execution.");
	    return;
	}

	// 2) Prepare example data like you asked
	HashMap<String, Object> Input_data = new HashMap<>();
	Input_data.put("param1", "value1");
	Input_data.put("param2", "value2");

	String ExternalId = "Coronis_ecw@2025";

	HashMap<String, Object> Output_data = new HashMap<>();
	Output_data.put("status", "completed");
	Output_data.put("records_processed", 10);

	String errorMessage = "No Error";
	String errorTraceback = "";
	double executionTimeSeconds = tu.stop();
	boolean success = true;

	// 3) Call logExecution – should reflect in portal if API is correct
	boolean logged = com.WL.util.HimerUtil.logExecution(Auth_Token, ExternalId, Input_data, Output_data,
		errorMessage, errorTraceback, executionTimeSeconds, success);

	System.out.println("Logged to portal: " + logged);
	logger.info("Logged to portal: " + logged);
    }
}
