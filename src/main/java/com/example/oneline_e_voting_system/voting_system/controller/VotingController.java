package com.example.oneline_e_voting_system.voting_system.controller;

import com.example.oneline_e_voting_system.voting_system.service.ElectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/voting")
public class VotingController {

    @Autowired
    private ElectionService electionService;

    /** GET /voting/status — returns { isLive, parties, publicKey } */
    @GetMapping("/status")
    public ResponseEntity<?> status() {
        try {
            return ResponseEntity.ok(electionService.getVoterStatus());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * POST /voting/cast
     * Body: { "aadhaarNumber": "...", "encryptedVote": "base64RSA..." }
     * The vote is RSA-OAEP encrypted on the frontend using the election public key.
     */
    @PostMapping("/cast")
    public ResponseEntity<?> castVote(@RequestBody Map<String, String> body) {
        try {
            String aadhaarNumber = body.get("aadhaarNumber");
            String encryptedVote = body.get("encryptedVote");
            if (aadhaarNumber == null || encryptedVote == null)
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "aadhaarNumber and encryptedVote are required."));
            return ResponseEntity.ok(electionService.castVote(aadhaarNumber, encryptedVote));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
