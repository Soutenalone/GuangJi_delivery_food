package com.souten.springbootbase;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootTest
public class PasswordCheckTest {
    @Test
    public void checkPassword() {
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        String hash = "$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC";
        String[] passwords = {"123456", "admin", "admin123", "password", "12345678"};
        for (String p : passwords) {
            System.out.println(p + ": " + enc.matches(p, hash));
        }
        System.out.println("New hash for '123456': " + enc.encode("123456"));
    }
}
