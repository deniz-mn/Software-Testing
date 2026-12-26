package com.example.screenlog.repository;

import com.example.screenlog.domain.model.UserAccount;

import java.util.Optional;

public interface UserRepository {
    Optional<UserAccount> findByEmail(String email);
    UserAccount save(UserAccount user);
}
