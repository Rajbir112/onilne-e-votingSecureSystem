package com.example.oneline_e_voting_system.voting_system.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Append-only table — INSERT only, no UPDATE or DELETE.
 * Each row is one vote, linked in a hash chain.
 */
@Entity
@Table(name = "voting_details")
public class VotingDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vote_id")
    private Long voteId;

    /** SHA-256(aadhaar_number + election_secret) — hides voter identity */
    @Column(name = "voter_hash", length = 64, nullable = false, unique = true)
    private String voterHash;

    /** RSA-OAEP encrypted party name */
    @Column(name = "encrypted_vote", columnDefinition = "TEXT", nullable = false)
    private String encryptedVote;

    /** vote_hash of the previous record (or 64 zeros for first vote) */
    @Column(name = "previous_hash", length = 64)
    private String previousHash;

    /** SHA-256(voter_hash + encrypted_vote + previous_hash) — tamper detection */
    @Column(name = "vote_hash", length = 64)
    private String voteHash;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    public VotingDetails() {}

    // Getters & Setters
    public Long getVoteId() { return voteId; }
    public String getVoterHash() { return voterHash; }
    public void setVoterHash(String voterHash) { this.voterHash = voterHash; }
    public String getEncryptedVote() { return encryptedVote; }
    public void setEncryptedVote(String encryptedVote) { this.encryptedVote = encryptedVote; }
    public String getPreviousHash() { return previousHash; }
    public void setPreviousHash(String previousHash) { this.previousHash = previousHash; }
    public String getVoteHash() { return voteHash; }
    public void setVoteHash(String voteHash) { this.voteHash = voteHash; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
