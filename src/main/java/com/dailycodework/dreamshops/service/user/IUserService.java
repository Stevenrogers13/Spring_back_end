package com.dailycodework.dreamshops.service.user;

import com.dailycodework.dreamshops.dto.UserDto;
import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.request.CreateUserRequest;
import com.dailycodework.dreamshops.request.UserUpdateRequest;

public interface IUserService {
    UserDto getUserById(Long userId);

    UserDto createUser(CreateUserRequest request, Role role);

    UserDto updateUser(UserUpdateRequest request, Long userId);

    void deleteUser(Long userId);
}
