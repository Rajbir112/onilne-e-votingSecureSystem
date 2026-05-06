package com.example.oneline_e_voting_system.voting_system.controller;

import com.example.oneline_e_voting_system.voting_system.dto.VoterDTO;
import com.example.oneline_e_voting_system.voting_system.service.VoterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/voter")
public class VoterController {

    @Autowired
    private VoterService voterService;

    /**
     * POST /voter/login
     * Body: { "aadhaarNumber": "123456789012" }
     * Checks aadhaar → sends OTP → returns isNewUser flag.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody VoterDTO voterDTO) {
        try {
            Map<String, Object> result = voterService.initiateLogin(voterDTO.getAadhaarNumber());
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * POST /voter/verify-otp
     * Body: { "aadhaarNumber": "123456789012", "otp": "482910" }
     * Verifies OTP → saves voter → returns requiresFaceEnrollment or requiresFaceVerification.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, String> body) {
        try {
            String aadhaarNumber = body.get("aadhaarNumber");
            String otp = body.get("otp");
            Map<String, Object> result = voterService.verifyAndRegister(aadhaarNumber, otp);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
