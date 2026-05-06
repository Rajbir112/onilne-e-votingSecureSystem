package com.example.oneline_e_voting_system.voting_system.service;

import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Proxies face enroll / verify requests to the Python Flask service
 * running at http://localhost:5000.
 */
@Service
public class FaceRecognitionService {

    private static final String FLASK_BASE_URL = "http://localhost:5000";

    private final RestTemplate restTemplate;

    public FaceRecognitionService() {
        // Allow up to 2 minutes for face processing (model inference on 5 images)
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);   // 10 sec to connect
        factory.setReadTimeout(120_000);     // 120 sec to read response
        this.restTemplate = new RestTemplate(factory);
    }

    /** Forward enroll request to Flask */
    public ResponseEntity<Map> enrollFace(Map<String, Object> body) {
        return callFlask("/face/enroll", body);
    }

    /** Forward verify request to Flask */
    public ResponseEntity<Map> verifyFace(Map<String, Object> body) {
        return callFlask("/face/verify", body);
    }

    private ResponseEntity<Map> callFlask(String path, Map<String, Object> body) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    FLASK_BASE_URL + path, request, Map.class);

            System.out.println("[FaceService] Flask responded " + response.getStatusCode() + " for " + path);
            return response;

        } catch (Exception e) {
            System.err.println("[FaceService] ERROR calling Flask at " + path + " → " + e.getMessage());
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "success", false,
                            "message", "Face recognition service error: " + e.getMessage()
                                    + " — Make sure the Python Flask service is running on port 5000."
                    ));
        }
    }
}
