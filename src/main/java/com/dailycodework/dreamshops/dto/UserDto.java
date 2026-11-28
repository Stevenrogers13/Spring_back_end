package com.dailycodework.dreamshops.dto;

import com.dailycodework.dreamshops.enums.Role;

public record UserDto(Long id, String firstName, String lastName, String email, Role role) {
}
