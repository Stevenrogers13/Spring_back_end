package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.dto.UserDto;
import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.request.CreateUserRequest;
import com.dailycodework.dreamshops.request.UserUpdateRequest;
import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.service.user.IUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("${api.prefix}/users")
public class UserController {
    private final IUserService userService;

    @PreAuthorize("@access.isSelfOrAdmin(#userId)")
    @GetMapping("/{userId}/user")
    public ResponseEntity<ApiResponse> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(new ApiResponse("Success", userService.getUserById(userId)));
    }

    /** Admin-only account creation. Customers sign up themselves through POST /auth/register. */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/add")
    public ResponseEntity<ApiResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserDto user = userService.createUser(request, Role.USER);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Create User Success!", user));
    }

    @PreAuthorize("@access.isSelfOrAdmin(#userId)")
    @PutMapping("/{userId}/update")
    public ResponseEntity<ApiResponse> updateUser(@Valid @RequestBody UserUpdateRequest request,
                                                  @PathVariable Long userId) {
        return ResponseEntity.ok(new ApiResponse("Update User Success!", userService.updateUser(request, userId)));
    }

    @PreAuthorize("@access.isSelfOrAdmin(#userId)")
    @DeleteMapping("/{userId}/delete")
    public ResponseEntity<ApiResponse> deleteUser(@PathVariable Long userId) {
        userService.deleteUser(userId);
        return ResponseEntity.ok(new ApiResponse("Delete User Success!", null));
    }
}
