package com.security.detection.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordService {

    private final BCryptPasswordEncoder encoder;

    public PasswordService(BCryptPasswordEncoder encoder) {
        this.encoder = encoder;
    }

    public boolean isBcrypt(String s) {
        if (s == null) return false;
        return s.startsWith("$2a$") || s.startsWith("$2b$") || s.startsWith("$2y$");
    }

    public boolean matches(String raw, String stored) {
        if (stored == null) return false;
        if (isBcrypt(stored)) {
            return encoder.matches(raw, stored);
        }
        return stored.equals(raw);
    }

    public String encode(String raw) {
        return encoder.encode(raw);
    }
}
