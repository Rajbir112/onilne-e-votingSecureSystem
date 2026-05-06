package com.example.oneline_e_voting_system.voting_system.model;

import jakarta.persistence.*;

@Entity
@Table(name = "voters")
public class Voter {

    @Id
    @Column(name = "aadhaar_number", length = 12, nullable = false)
    private String aadhaarNumber;

    @Column(name = "phone_number", length = 15)
    private String phoneNumber;

    /**
     * 0 = not verified (pending OTP)
     * 1 = verified (OTP confirmed)
     */
    @Column(name = "verified", nullable = false)
    private int verified = 0;

    // ---------- Constructors ----------

    public Voter() {}

    public Voter(String aadhaarNumber, int verified, String phoneNumber) {
        this.aadhaarNumber = aadhaarNumber;
        this.verified = verified;
        this.phoneNumber = phoneNumber;
    }

    // ---------- Getters & Setters ----------

    public String getAadhaarNumber() { return aadhaarNumber; }
    public void setAadhaarNumber(String aadhaarNumber) { this.aadhaarNumber = aadhaarNumber; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public int getVerified() { return verified; }
    public void setVerified(int verified) { this.verified = verified; }
}
