package com.example.oneline_e_voting_system.voting_system.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OTPService {

    private ConcurrentHashMap<String, String> otpStorage = new ConcurrentHashMap<>();

    @Autowired
    private SMSService smsService;

    public String generateOTP(String phoneNumber) {

        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);

        otpStorage.put(phoneNumber, String.valueOf(otp));

        // Print to console to easily check if it's generated without relying on SMS delivery
        System.out.println("========== OTP GENERATED ==========");
        System.out.println("Phone: " + phoneNumber);
        System.out.println("OTP: " + otp);
        System.out.println("===================================");

        try {
            smsService.sendOTP(phoneNumber, String.valueOf(otp));
        } catch (Exception e) {
            System.out.println("Failed to send SMS, but OTP is generated: " + e.getMessage());
        }

        return "OTP sent successfully";
    }

    public boolean verifyOTP(String phoneNumber, String otp) {
        String storedOtp = otpStorage.get(phoneNumber);
        
        if (storedOtp != null && storedOtp.equals(otp)) {
            // OTP is correct, remove it so it can't be reused
            otpStorage.remove(phoneNumber);
            return true;
        }
        
        return false;
    }
}