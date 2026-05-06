package com.example.oneline_e_voting_system.voting_system.controller;

import com.example.oneline_e_voting_system.voting_system.service.ElectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private static final String ADMIN_PASSWORD = "admin";

    @Autowired
    private ElectionService electionService;

    /** POST /admin/login — body: { "password": "admin" } */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        if (ADMIN_PASSWORD.equals(body.get("password"))) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Login successful"));
        }
        return ResponseEntity.status(401).body(Map.of("success", false, "message", "Invalid password"));
    }

    /** POST /admin/setup — body: { "parties": [...], "electionSecret": "..." } */
    @PostMapping("/setup")
    public ResponseEntity<?> setup(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<String> parties = (List<String>) body.get("parties");
            String secret = (String) body.get("electionSecret");
            if (parties == null || parties.isEmpty() || secret == null || secret.isBlank())
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Parties and election secret are required."));
            return ResponseEntity.ok(electionService.setupElection(parties, secret));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /** POST /admin/go-live */
    @PostMapping("/go-live")
    public ResponseEntity<?> goLive() {
        try {
            electionService.goLive();
            return ResponseEntity.ok(Map.of("success", true, "message", "Election is now LIVE!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /** POST /admin/end */
    @PostMapping("/end")
    public ResponseEntity<?> endElection() {
        try {
            electionService.endElection();
            return ResponseEntity.ok(Map.of("success", true, "message", "Election ended."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /** GET /admin/results — decrypt all votes and count */
    @GetMapping("/results")
    public ResponseEntity<?> results() {
        try {
            return ResponseEntity.ok(electionService.getResults());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /** GET /admin/status */
    @GetMapping("/status")
    public ResponseEntity<?> status() {
        return ResponseEntity.ok(electionService.getAdminStatus());
    }

    /** POST /admin/reset — delete all election configs and votes */
    @PostMapping("/reset")
    public ResponseEntity<?> resetElection() {
        try {
            electionService.resetElection();
            return ResponseEntity.ok(Map.of("success", true, "message", "System reset. Ready for a new election."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
