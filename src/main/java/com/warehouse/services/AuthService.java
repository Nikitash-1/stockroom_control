package com.warehouse.services;

import com.warehouse.models.User;
import com.warehouse.repositories.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class AuthService {

    private final UserRepository userRepository = new UserRepository();

    // Проверка логина/пароля: хешируем введенный пароль и сравниваем с хешем в БД
    public User login(String login, String password) {
        User user = userRepository.findByLogin(login);
        if (user == null) {
            return null;
        }
        if (!hash(password).equals(user.getPasswordHash())) {
            return null;
        }
        return user;
    }

    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}