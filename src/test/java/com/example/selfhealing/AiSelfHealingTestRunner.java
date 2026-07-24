package com.example.selfhealing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class AiSelfHealingTestRunner {

    private final String GEMINI_API_KEY = "GEMINI_API_KEY";
    private final String GEMINI_MODEL = "gemini-3.5-flash";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testRegistrationWithAiSelfHealing() throws Exception {
        // 1. Fetch OpenAPI docs
        String docsUrl = "http://localhost:" + port + "/v3/api-docs";
        ResponseEntity<String> response = restTemplate.getForEntity(docsUrl, String.class);
        assertEquals(200, response.getStatusCode().value(), "Swagger docs should be accessible");

        JsonNode root = objectMapper.readTree(response.getBody());

        // 2. Discover fields for RegistrationRequest
        JsonNode registrationSchema = root.path("components").path("schemas").path("RegistrationRequest");
        assertTrue(registrationSchema.has("properties"), "RegistrationRequest schema should be discovered");

        JsonNode properties = registrationSchema.get("properties");
        Map<String, Object> dynamicRequestBody = new HashMap<>();

        System.out.println("--- AI-Self-Healing Engine: Discovering API Fields ---");
        Iterator<Map.Entry<String, JsonNode>> fields = properties.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String fieldName = field.getKey();
            String fieldType = field.getValue().path("type").asText();

            System.out.println("Found field: " + fieldName + " (" + fieldType + ")");
            dynamicRequestBody.put(fieldName, generateDummyValue(fieldName, fieldType));
        }
        System.out.println("Generated Body: " + dynamicRequestBody);
        System.out.println("-------------------------------------------------");

        // 3. Send the initial dynamic request
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(dynamicRequestBody, headers);

        ResponseEntity<Map> registerResponse = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/v1/users/register",
                requestEntity,
                Map.class);

        // 4. Verify & Heal if 400 Bad Request
        if (registerResponse.getStatusCode().value() == 400) {
            System.out.println("\n[AI SELF-HEALING] Validation error detected. Initiating AI Healing...");
            
            Map<String, Object> healedRequestBody = healPayloadWithAi(dynamicRequestBody, registerResponse.getBody(), registrationSchema);
            
            System.out.println("\n[AI SELF-HEALING] Resending the request with healed payload...");
            System.out.println("Healed Request Body: " + healedRequestBody);
            
            HttpEntity<Map<String, Object>> healedRequestEntity = new HttpEntity<>(healedRequestBody, headers);
            registerResponse = restTemplate.postForEntity(
                    "http://localhost:" + port + "/api/v1/users/register",
                    healedRequestEntity,
                    Map.class);
        }

        assertEquals(200, registerResponse.getStatusCode().value(), "Response should be 200 OK after healing");
        assertTrue(registerResponse.getBody().get("message").toString().contains("successfully"), "Response message should contain 'successfully'");
        System.out.println("\n=======================================================");
        System.out.println("SUCCESS: API integration test healed and passed successfully!");
        System.out.println("=======================================================");
    }

    private Object generateDummyValue(String name, String type) {
        if ("string".equals(type)) {
            if (name.toLowerCase().contains("password"))
                return "secRet123";
            if (name.toLowerCase().contains("user"))
                return "Testuser_" + System.currentTimeMillis();
            if (name.toLowerCase().contains("question"))
                return "What is the capital of Turkey?";
            if (name.toLowerCase().contains("answer"))
                return "Ankara";
            if (name.toLowerCase().contains("card") || name.toLowerCase().contains("kart"))
                return "1234567890123456";
//            if (name.toLowerCase().contains("postal") || name.toLowerCase().contains("post"))
//                return "34000";
        }
        if ("integer".equals(type) || "number".equals(type))
            return 123;
        if ("boolean".equals(type))
            return true;
        return null;
    }

    private Map<String, Object> healPayloadWithAi(Map<String, Object> failedBody, Map failedResponse, JsonNode schema) throws Exception {
        String schemaJson = objectMapper.writeValueAsString(schema);
        String currentBodyJson = objectMapper.writeValueAsString(failedBody);
        String errorsJson = objectMapper.writeValueAsString(failedResponse != null ? failedResponse.get("errors") : "Unknown");

        String prompt = "You are an AI-powered Self-Healing Integration Test Engine.\n" +
                "We sent an API request to /api/v1/users/register which failed validation (HTTP 400 Bad Request).\n" +
                "Your task is to fix the invalid fields in the request body according to the OpenAPI schema and the validation error messages, and output the fully corrected request body.\n\n" +
                "OpenAPI Schema for RegistrationRequest:\n" +
                schemaJson + "\n\n" +
                "Failed Request Body sent to server:\n" +
                currentBodyJson + "\n\n" +
                "Validation Errors returned by the server:\n" +
                errorsJson + "\n\n" +
                "Instructions:\n" +
                "1. Review the validation error messages and rejected values.\n" +
                "2. Cross-reference them with the properties, patterns, minimum values, and types in the OpenAPI schema.\n" +
                "3. Fix all failing fields (e.g. ensure username and password contain at least one uppercase letter and one digit, make sure cardNumber is a valid 16-digit numeric string, and ensure age is at least 18, etc.).\n" +
                "4. Return ONLY a single JSON object containing the corrected fields. No markdown formatting, no explanation, no backticks (like ```json), just raw JSON.";

        String healedJson = callGemini(prompt);
        
        System.out.println("\n=======================================================");
        System.out.println("AI SELF-HEALING ENGINE REPORT");
        System.out.println("=======================================================");
        System.out.println("Original Failed Request: " + currentBodyJson);
        System.out.println("Validation Errors: " + errorsJson);
        System.out.println("AI Proposed Healed Payload: " + healedJson);
        System.out.println("=======================================================");

        // Strip markdown backticks if Gemini somehow outputted them anyway (failsafe)
        if (healedJson.startsWith("```")) {
            healedJson = healedJson.replaceAll("(?s)^```(?:json)?\\n|\\n```$", "");
        }

        return objectMapper.readValue(healedJson, Map.class);
    }

    private String callGemini(String prompt) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> textPart = Map.of("text", prompt);
        Map<String, Object> part = Map.of("parts", java.util.List.of(textPart));
        Map<String, Object> genConfig = Map.of("responseMimeType", "application/json");

        Map<String, Object> requestPayload = Map.of(
                "contents", java.util.List.of(part),
                "generationConfig", genConfig
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestPayload, headers);
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + GEMINI_MODEL + ":generateContent?key=" + GEMINI_API_KEY;

        // Use standard RestTemplate to call Gemini API
        TestRestTemplate apiCaller = new TestRestTemplate();
        ResponseEntity<String> response = apiCaller.postForEntity(url, entity, String.class);
        if (response.getStatusCode().value() != 200) {
            throw new RuntimeException("Gemini API call failed with code: " + response.getStatusCode().value() + ", body: " + response.getBody());
        }

        JsonNode rootNode = objectMapper.readTree(response.getBody());
        JsonNode candidates = rootNode.path("candidates");
        if (candidates.isArray() && candidates.size() > 0) {
            String text = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
            return text.trim();
        }
        throw new RuntimeException("Unexpected Gemini API response structure: " + response.getBody());
    }
}
