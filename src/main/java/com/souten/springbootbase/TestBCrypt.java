package com.souten.springbootbase;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class TestBCrypt {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String rawPassword = "123";
        String hashedPassword = "$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8OhrIJAnjJqy";
        boolean matches = encoder.matches(rawPassword, hashedPassword);
        System.out.println("Password '123' matches hash: " + matches);

        // Generate a new hash for comparison
        String newHash = encoder.encode(rawPassword);
        System.out.println("New hash for '123': " + newHash);
        System.out.println("New hash matches '123': " + encoder.matches(rawPassword, newHash));
    }
}
