package com.example.oneline_e_voting_system.voting_system.service;

import com.example.oneline_e_voting_system.voting_system.model.AadhaarFakeDb;
import com.example.oneline_e_voting_system.voting_system.model.Voter;
import com.example.oneline_e_voting_system.voting_system.repository.AadhaarRepository;
import com.example.oneline_e_voting_system.voting_system.repository.FaceEmbeddingRepository;
import com.example.oneline_e_voting_system.voting_system.repository.VoterRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class VoterService {

    @Autowired
    private AadhaarRepository aadhaarRepository;

    @Autowired
    private VoterRepository voterRepository;

    @Autowired
    private FaceEmbeddingRepository faceEmbeddingRepository;

    @Autowired
    private OTPService otpService;

    /**
     * Step 1 — Voter enters Aadhaar number.
     * Checks aadhaar_fake_db → sends OTP to linked phone.
     * Also tells the frontend if the user is new (needs face enrollment)
     * or existing (needs face verification).
     */
    public Map<String, Object> initiateLogin(String aadhaarNumber) {

        // 1. Check aadhaar in fake DB
        Optional<AadhaarFakeDb> aadhaarRecord = aadhaarRepository.findByAadhaarNumber(aadhaarNumber);
        if (aadhaarRecord.isEmpty()) {
            throw new RuntimeException("Aadhaar number not found. You are not eligible to vote.");
        }

        String phone = aadhaarRecord.get().getPhoneNumber();
        if (phone == null || phone.isBlank()) {
            throw new RuntimeException("No phone number linked to this Aadhaar.");
        }

        // 2. Check if voter already registered and has face enrolled
        boolean isRegistered  = voterRepository.findByAadhaarNumber(aadhaarNumber).isPresent();
        boolean hasFaceEnrolled = faceEmbeddingRepository.existsByAadhaarNumber(aadhaarNumber);

        // 3. Send OTP
        otpService.generateOTP(phone);

        // 4. Build response
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "OTP sent to your registered mobile number ending in "
                + phone.substring(phone.length() - 4));
        result.put("isNewUser", !isRegistered || !hasFaceEnrolled);  // needs enrollment if not fully set up
        return result;
    }

    /**
     * Step 2 — Voter submits OTP.
     * Verifies OTP → saves voter with verified=1 + phone_number.
     * Returns whether the voter still needs face enrollment.
     */
    public Map<String, Object> verifyAndRegister(String aadhaarNumber, String otp) {

        // Lookup phone from aadhaar_fake_db
        Optional<AadhaarFakeDb> aadhaarRecord = aadhaarRepository.findByAadhaarNumber(aadhaarNumber);
        if (aadhaarRecord.isEmpty()) {
            throw new RuntimeException("Aadhaar number not found.");
        }

        String phone = aadhaarRecord.get().getPhoneNumber();

        // Verify OTP
        boolean valid = otpService.verifyOTP(phone, otp);
        if (!valid) {
            throw new RuntimeException("Invalid or expired OTP. Please try again.");
        }

        // Save or update voter record
        Optional<Voter> existingVoter = voterRepository.findByAadhaarNumber(aadhaarNumber);
        Voter voter = existingVoter.orElse(new Voter(aadhaarNumber, 0, phone));
        voter.setVerified(1);
        voter.setPhoneNumber(phone);
        voterRepository.save(voter);

        // Tell the frontend what to do next
        boolean hasFaceEnrolled = faceEmbeddingRepository.existsByAadhaarNumber(aadhaarNumber);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "OTP verified successfully");
        result.put("requiresFaceEnrollment", !hasFaceEnrolled);   // true = new user → upload 5 photos
        result.put("requiresFaceVerification", hasFaceEnrolled);   // true = existing → webcam verify
        return result;
    }
}
