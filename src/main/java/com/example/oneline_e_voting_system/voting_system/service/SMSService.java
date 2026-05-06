
package com.example.oneline_e_voting_system.voting_system.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
public class SMSService {

    @Value("${fast2sms.api.key:itPw9MgaCbdkzHGVj1osKFhmZe0qRILUr32DclE8OvBJyN4XYAU3kmnfxYG0wr2EZWOivM7RpCHTgqs6}")
    private String apiKey;

    public void sendOTP(String phoneNumber, String otp) {

        String url = "https://www.fast2sms.com/dev/bulkV2";

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.set("authorization", apiKey);
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("route", "q");
        body.add("message", "Your Voting System OTP is: " + otp);
        body.add("numbers", phoneNumber);
        body.add("flash", "0");

        HttpEntity<MultiValueMap<String, String>> request =
                new HttpEntity<>(body, headers);

        restTemplate.postForObject(url, request, String.class);
    }
}