package com.example.oneline_e_voting_system.voting_system.dto;

public class VoterDTO {

    private String aadhaarNumber;

    // ---------- Constructors ----------

    public VoterDTO() {}

    public VoterDTO(String aadhaarNumber) {
        this.aadhaarNumber = aadhaarNumber;
    }

    // ---------- Getter & Setter ----------

    public String getAadhaarNumber() { return aadhaarNumber; }
    public void setAadhaarNumber(String aadhaarNumber) { this.aadhaarNumber = aadhaarNumber; }
}
