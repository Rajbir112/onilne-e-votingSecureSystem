package com.example.oneline_e_voting_system.voting_system.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "face_embeddings")
public class FaceEmbedding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aadhaar_number", length = 12, nullable = false)
    private String aadhaarNumber;

    /**
     * Stored as a JSON array string of 512 floats.
     * e.g. "[0.123, -0.456, ...]"
     */
    @Column(name = "embedding_vector", columnDefinition = "TEXT", nullable = false)
    private String embeddingVector;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // ---------- Constructors ----------

    public FaceEmbedding() {}

    public FaceEmbedding(String aadhaarNumber, String embeddingVector) {
        this.aadhaarNumber = aadhaarNumber;
        this.embeddingVector = embeddingVector;
        this.createdAt = LocalDateTime.now();
    }

    // ---------- Getters & Setters ----------

    public Long getId() { return id; }

    public String getAadhaarNumber() { return aadhaarNumber; }
    public void setAadhaarNumber(String aadhaarNumber) { this.aadhaarNumber = aadhaarNumber; }

    public String getEmbeddingVector() { return embeddingVector; }
    public void setEmbeddingVector(String embeddingVector) { this.embeddingVector = embeddingVector; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
