package com.example.oneline_e_voting_system.voting_system.controller;

import com.example.oneline_e_voting_system.voting_system.service.FaceRecognitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/face")
public class FaceController {

    @Autowired
    private FaceRecognitionService faceRecognitionService;

    /**
     * POST /face/enroll
     * Body: { "aadhaar_number": "...", "images": ["base64...", ...] }
     * Called after OTP is verified — voter uploads 5 photos.
     */
    @PostMapping("/enroll")
    public ResponseEntity<Map> enroll(@RequestBody Map<String, Object> body) {
        return faceRecognitionService.enrollFace(body);
    }

    /**
     * POST /face/verify
     * Body: { "aadhaar_number": "...", "image": "base64..." }
     * Called at login — voter takes a live webcam photo.
     */
    @PostMapping("/verify")
    public ResponseEntity<Map> verify(@RequestBody Map<String, Object> body) {
        return faceRecognitionService.verifyFace(body);
    }
}
