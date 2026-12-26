package com.example.screenlog.service;

import com.example.screenlog.domain.model.UserAccount;
import com.example.screenlog.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserAccount register(String displayName, String email, String password) {
        String cleanName = displayName == null ? "" : displayName.trim();
        String cleanEmail = normalizeEmail(email);

        if (cleanName.isBlank()) {
            throw new IllegalArgumentException("Please enter your name.");
        }
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters.");
        }
        if (userRepository.findByEmail(cleanEmail).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        UserAccount user = new UserAccount(
                UUID.randomUUID().toString(), cleanEmail, cleanName, PasswordHasher.hash(password));
        return userRepository.save(user);
    }

    public UserAccount login(String email, String password) {
        String cleanEmail = normalizeEmail(email);
        UserAccount user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new IllegalArgumentException("Email or password is incorrect."));
        if (!PasswordHasher.matches(password, user.passwordHash())) {
            throw new IllegalArgumentException("Email or password is incorrect.");
        }
        return user;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
