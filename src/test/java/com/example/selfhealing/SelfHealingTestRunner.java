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
public class SelfHealingTestRunner {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testRegistrationWithSelfHealing() throws Exception {
        // 1. Fetch OpenAPI docs
        String docsUrl = "http://localhost:" + port + "/v3/api-docs";
        ResponseEntity<String> response = restTemplate.getForEntity(docsUrl, String.class);
        assertEquals(200, response.getStatusCode().value(), "Swagger docs should be accessible");

        JsonNode root = objectMapper.readTree(response.getBody());

        // 2. Discover fields for RegistrationRequest
        // In SpringDoc, schemas are usually under
        // components/schemas/RegistrationRequest
        JsonNode registrationSchema = root.path("components").path("schemas").path("RegistrationRequest");
        assertTrue(registrationSchema.has("properties"), "RegistrationRequest schema should be discovered");

        JsonNode properties = registrationSchema.get("properties");
        Map<String, Object> dynamicRequestBody = new HashMap<>();

        System.out.println("--- Self-Healing Engine: Discovering API Fields ---");
        Iterator<Map.Entry<String, JsonNode>> fields = properties.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String fieldName = field.getKey();
            String fieldType = field.getValue().path("type").asText();

            System.out.println("Found field: " + fieldName + " (" + fieldType + ")");

            // Generate dummy data based on name/type
            dynamicRequestBody.put(fieldName, generateDummyValue(fieldName, fieldType));
        }
        System.out.println("Generated Body: " + dynamicRequestBody);
        System.out.println("-------------------------------------------------");

        // 3. Send the dynamic request
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(dynamicRequestBody, headers);

        ResponseEntity<Map> registerResponse = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/v1/users/register",
                requestEntity,
                Map.class);

        // 4. Verify
        if (registerResponse.getStatusCode().value() != 200) {
            analyzeAndReportFailure(registerResponse, registrationSchema);
        }
        assertEquals(200, registerResponse.getStatusCode().value());
        assertTrue(registerResponse.getBody().get("message").toString().contains("successfully"));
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
            if (name.toLowerCase().contains("postal") || name.toLowerCase().contains("post"))
                return "34000";
        }
        if ("integer".equals(type) || "number".equals(type))
            return 123;
        if ("boolean".equals(type))
            return true;
        return null;
    }

    private void analyzeAndReportFailure(ResponseEntity<Map> registerResponse, JsonNode registrationSchema) {
        System.err.println("\n=======================================================");
        System.err.println("SELF-HEALING AUTOMATION DETAILED DIAGNOSTIC REPORT");
        System.err.println("=======================================================");

        Map<?, ?> responseBody = registerResponse.getBody();

        // Spring Boot Validation hatalarını listele
        if (responseBody != null && responseBody.containsKey("errors")) {
            java.util.List<Map<String, Object>> errors = (java.util.List<Map<String, Object>>) responseBody
                    .get("errors");

            for (Map<String, Object> error : errors) {
                String fieldName = (String) error.get("field");
                String errorMessage = (String) error.get("defaultMessage");
                Object rejectedValue = error.get("rejectedValue");

                System.err.println("\n[!] HATA TESPİT EDİLEN ALAN: " + fieldName);
                System.err.println("    -> Gönderilen Hatalı Değer: '" + rejectedValue + "'");
                System.err.println("    -> API Hata Mesajı: " + errorMessage);

                // OpenAPI şemasından bu alana ait kısıtlamaları oku
                JsonNode fieldSchema = registrationSchema.path("properties").path(fieldName);
                if (!fieldSchema.isMissingNode()) {
                    System.err.println("    -> OpenAPI Şema Detayı:");

                    // 1. Regex kısıtı varsa
                    if (fieldSchema.has("pattern")) {
                        String pattern = fieldSchema.get("pattern").asText();
                        System.err.println("       * Regex Deseni (pattern): " + pattern);
                        System.err.println("\nÖNERİ:");
                        System.err.println("   SelfHealingTestRunner.generateDummyValue metoduna şu satırı ekleyin:");
                        System.err.println("   if (name.equals(\"" + fieldName + "\")) return /* '" + pattern
                                + "' desenine uyan değer */;");
                    }

                    // 2. Minimum/Maximum sayısal kısıtı varsa
                    if (fieldSchema.has("minimum")) {
                        long minVal = fieldSchema.get("minimum").asLong();
                        System.err.println("       * Minimum Değer (minimum): " + minVal);
                        System.err.println("\nÖNERİ:");
                        System.err.println("   SelfHealingTestRunner.generateDummyValue metodunda '" + fieldName
                                + "' alanı için en az " + minVal + " değerini döndürün.");
                    }
                }
            }
        } else {
            System.err.println("Bilinmeyen bir hata oluştu. HTTP Kodu: " + registerResponse.getStatusCode().value());
        }
        System.err.println("\n=======================================================");
    }

}
