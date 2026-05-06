package com.example.oneline_e_voting_system.voting_system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Disable CSRF so Postman POST requests work
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/otp/**").permitAll()
                .requestMatchers("/voter/**").permitAll()
                .requestMatchers("/face/**").permitAll()
                .requestMatchers("/admin/**").permitAll()
                .requestMatchers("/voting/**").permitAll()
                .requestMatchers("/", "/index.html", "/admin.html", "/**.css", "/**.js").permitAll()
                .anyRequest().authenticated()
            );
        
        return http.build();
    }
}
