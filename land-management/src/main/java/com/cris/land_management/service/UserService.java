
package com.cris.land_management.service;

import com.cris.land_management.dto.UserResponse;
import com.cris.land_management.entity.User;
import com.cris.land_management.entity.Role;
import com.cris.land_management.entity.Designation;
import com.cris.land_management.repository.UserRepository;
import com.cris.land_management.repository.RoleRepository;
import com.cris.land_management.repository.DesignationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final DesignationRepository designationRepository;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            DesignationRepository designationRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.designationRepository = designationRepository;
    }

    // Get all users
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get user by ID
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = findUser(id);
        return convertToResponse(user);
    }

    // Create user
    @Transactional
    public UserResponse createUser(
            User user,
            String roleName,
            Long designationId) {

        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        Designation designation = designationRepository.findById(designationId)
                .orElseThrow(() -> new RuntimeException("Designation not found"));

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.getRoles().add(role);
        user.setDesignation(designation);
        user.setStatus(true);

        User savedUser = userRepository.save(user);

        return convertToResponse(savedUser);
    }

    // Update employee details
    @Transactional
    public UserResponse updateUser(
            Long id,
            String fullName,
            String email,
            String roleName,
            Long designationId) {

        User user = findUser(id);

        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new RuntimeException("Email already exists");
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        Designation designation = designationRepository.findById(designationId)
                .orElseThrow(() -> new RuntimeException("Designation not found"));

        user.setFullName(fullName);
        user.setEmail(email);
        user.setDesignation(designation);

        user.getRoles().clear();
        user.getRoles().add(role);

        User updatedUser = userRepository.save(user);

        return convertToResponse(updatedUser);
    }

    // Activate or deactivate employee
    @Transactional
    public UserResponse updateUserStatus(Long id, Boolean status) {

        User user = findUser(id);

        user.setStatus(status);

        User updatedUser = userRepository.save(user);

        return convertToResponse(updatedUser);
    }

    // Find user
    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    // Convert entity to response DTO
    private UserResponse convertToResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getStatus(),
                user.getRoles()
                        .stream()
                        .map(Role::getRoleName)
                        .collect(Collectors.toSet()),
                user.getDesignation().getDesignationName()
        );
    }
}
