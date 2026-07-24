package com.example.selfhealing;

import com.example.selfhealing.dto.RegistrationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class RegistrationValidationTest {

        @LocalServerPort
        private int port;

        @Autowired
        private TestRestTemplate restTemplate;

        @Test
        public void testRegistrationFailsWhenAgeUnder18() {
                RegistrationRequest request = new RegistrationRequest(
                                "younguser", "passWord123", "question", "answer", "young@test.com", "12345", 17, "1234567890123456", "34000");

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<RegistrationRequest> requestEntity = new HttpEntity<>(request, headers);

                ResponseEntity<Map> response = restTemplate.postForEntity(
                                "http://localhost:" + port + "/api/v1/users/register",
                                requestEntity,
                                Map.class);

                assertEquals(400, response.getStatusCode().value(), "Should return 400 Bad Request for age under 18");
        }

        @Test
        public void testRegistrationFailsWhenAgeIsNull() {
                RegistrationRequest request = new RegistrationRequest(
                                "noageuser", "passWord123", "question", "answer", "noage@test.com", "12345", null, "1234567890123456", "34000");

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<RegistrationRequest> requestEntity = new HttpEntity<>(request, headers);

                ResponseEntity<Map> response = restTemplate.postForEntity(
                                "http://localhost:" + port + "/api/v1/users/register",
                                requestEntity,
                                Map.class);

                assertEquals(400, response.getStatusCode().value(),
                                "Should return 400 Bad Request when age is missing");
        }

        @Test
        public void testRegistrationFailsWhenCardNumIsNull() {
                RegistrationRequest request = new RegistrationRequest(
                                "noageuser", "passWord123", "question", "answer", "noage@test.com", "12345", 18, null, "34000");

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<RegistrationRequest> requestEntity = new HttpEntity<>(request, headers);

                ResponseEntity<Map> response = restTemplate.postForEntity(
                                "http://localhost:" + port + "/api/v1/users/register",
                                requestEntity,
                                Map.class);

                assertEquals(400, response.getStatusCode().value(),
                                "Should return 400 Bad Request when age is missing");
        }

        @Test
        public void testRegistrationSucceedsWhenAgeIs18OrOver() {
                RegistrationRequest request = new RegistrationRequest(
                                "AdultUser1", "passWord123", "question", "answer", "adult@test.com", "12345", 19, "1234567890123456", "34000");

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<RegistrationRequest> requestEntity = new HttpEntity<>(request, headers);

                ResponseEntity<Map> response = restTemplate.postForEntity(
                                "http://localhost:" + port + "/api/v1/users/register",
                                requestEntity,
                                Map.class);

                assertEquals(200, response.getStatusCode().value(), "Should return 200 OK when age is 18 or over");
        }
}
