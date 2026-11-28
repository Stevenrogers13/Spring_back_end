package com.dailycodework.dreamshops.security;

import com.dailycodework.dreamshops.enums.Role;

/** The authenticated principal placed in the SecurityContext for every request. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
