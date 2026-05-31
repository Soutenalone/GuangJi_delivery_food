package com.souten.springbootbase;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public class PasswordTest {
    public static void main(String[] args) {
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        String hash = "$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC";
        String[] passwords = {"123456", "admin", "admin123", "password", "12345678", "root"};
        for (String p : passwords) {
            System.out.println(p + ": " + enc.matches(p, hash));
        }
    }
}
