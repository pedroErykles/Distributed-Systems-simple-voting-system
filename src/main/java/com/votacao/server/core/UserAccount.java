package com.votacao.server.core;

import com.votacao.proto.UserRole;

public record UserAccount(String id, String username, String password, UserRole role) {
}
