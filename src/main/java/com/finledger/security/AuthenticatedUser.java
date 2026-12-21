package com.finledger.security;

import com.finledger.user.UserRole;

public record AuthenticatedUser(
        Long id,
        String email,
        UserRole role) {
}
