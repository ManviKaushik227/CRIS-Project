
package com.cris.land_management.controller;

import com.cris.land_management.dto.CreateUserRequest;
import com.cris.land_management.dto.UpdateUserRequest;
import com.cris.land_management.dto.UpdateUserStatusRequest;
import com.cris.land_management.dto.UserResponse;
import com.cris.land_management.entity.User;
import com.cris.land_management.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Create employee
    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        User user = new User();

        user.setUsername(request.getUsername());
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());

        UserResponse response = userService.createUser(
                user,
                request.getRoleName(),
                request.getDesignationId()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all employees
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(userService.getAllUsers());
    }

    // Get employee by ID
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        return ResponseEntity.ok(userService.getUserById(id));
    }

    // Update employee
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {

        UserResponse response = userService.updateUser(
                id,
                request.getFullName(),
                request.getEmail(),
                request.getRoleName(),
                request.getDesignationId()
        );

        return ResponseEntity.ok(response);
    }

    // Activate or deactivate employee
    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request) {

        UserResponse response = userService.updateUserStatus(
                id,
                request.getStatus()
        );

        return ResponseEntity.ok(response);
    }
}
