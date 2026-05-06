package com.example.oneline_e_voting_system.voting_system.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "election_config")
public class ElectionConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** SETUP → LIVE → ENDED */
    @Column(name = "status", length = 20)
    private String status;

    /** JSON array of selected party names e.g. ["BJP","INC"] */
    @Column(name = "selected_parties", columnDefinition = "TEXT")
    private String selectedParties;

    /** Secret used to compute voter_hash = SHA256(aadhaar + secret) */
    @Column(name = "election_secret", length = 255)
    private String electionSecret;

    /** RSA public key (Base64 DER/X509) — shared with voters for encryption */
    @Column(name = "public_key", columnDefinition = "TEXT")
    private String publicKey;

    /** RSA private key (Base64 PKCS8) — kept server-side for decryption */
    @Column(name = "private_key", columnDefinition = "TEXT")
    private String privateKey;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public ElectionConfig() {}

    // Getters & Setters
    public Long getId() { return id; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSelectedParties() { return selectedParties; }
    public void setSelectedParties(String selectedParties) { this.selectedParties = selectedParties; }
    public String getElectionSecret() { return electionSecret; }
    public void setElectionSecret(String electionSecret) { this.electionSecret = electionSecret; }
    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
    public String getPrivateKey() { return privateKey; }
    public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
