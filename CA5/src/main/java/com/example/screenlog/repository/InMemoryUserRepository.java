package com.example.screenlog.repository;

import com.example.screenlog.domain.model.UserAccount;
import org.springframework.stereotype.Repository;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoryUserRepository implements UserRepository {
    private final ConcurrentMap<String, UserAccount> usersByEmail = new ConcurrentHashMap<>();

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        return Optional.ofNullable(usersByEmail.get(normalize(email)));
    }

    @Override
    public UserAccount save(UserAccount user) {
        String normalizedEmail = normalize(user.email());
        if (usersByEmail.putIfAbsent(normalizedEmail, user) != null) {
            throw new IllegalStateException("A user with this email already exists.");
        }
        return user;
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
