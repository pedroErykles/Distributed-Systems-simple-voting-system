package com.votacao.server.core;

import com.votacao.proto.LoginResponse;
import com.votacao.proto.UserRole;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AuthService {

    private final Map<String, UserAccount> usersByUsername = new ConcurrentHashMap<>();

    public AuthService() {
        seedUsers();
    }

    public LoginResponse login(String username, String password) {
        UserAccount account = usersByUsername.get(username);
        if (account == null || !account.password().equals(password)) {
            return LoginResponse.newBuilder()
                    .setSuccess(false)
                    .setMessage("Usuário ou senha inválidos.")
                    .build();
        }

        return LoginResponse.newBuilder()
                .setSuccess(true)
                .setMessage("Login realizado com sucesso.")
                .setUserId(account.id())
                .setRole(account.role())
                .build();
    }

    public UserAccount findById(String userId) {
        return usersByUsername.values().stream()
                .filter(user -> user.id().equals(userId))
                .findFirst()
                .orElse(null);
    }

    public boolean isAdmin(String userId) {
        UserAccount account = findById(userId);
        return account != null && account.role() == UserRole.ADMIN;
    }

    private void seedUsers() {
        usersByUsername.put("eleitor1", new UserAccount("u1", "eleitor1", "123", UserRole.ELECTOR));
        usersByUsername.put("eleitor2", new UserAccount("u2", "eleitor2", "123", UserRole.ELECTOR));
        usersByUsername.put("admin1", new UserAccount("a1", "admin1", "admin", UserRole.ADMIN));
    }
}
