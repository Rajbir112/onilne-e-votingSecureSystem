package com.example.oneline_e_voting_system.voting_system.controller;

import com.example.oneline_e_voting_system.voting_system.service.OTPService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/otp")
public class OTPController {

    @Autowired
    private OTPService otpService;

    // Send OTP
    @PostMapping("/send")
    public String sendOTP(@RequestParam String phone) {

        otpService.generateOTP(phone);   // generate + send SMS

        return "OTP sent successfully to " + phone;
    }

    // Verify OTP
    @PostMapping("/verify")
    public String verifyOTP(@RequestParam String phone,
                            @RequestParam String otp) {

        boolean valid = otpService.verifyOTP(phone, otp);

        if (valid) {
            return "OTP verified successfully";
        } else {
            return "Invalid or expired OTP";
        }
    }
}