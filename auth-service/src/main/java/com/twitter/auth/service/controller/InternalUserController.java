package com.twitter.auth.service.controller;

import com.twitter.auth.service.Model.User;
import com.twitter.auth.service.dto.UserResponse;
import com.twitter.auth.service.repository.UserRepository;
import com.twitter.auth.service.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalUserController {

    private final AdminService adminService;
    private final UserRepository userRepository;

    @GetMapping("/users/{id}")
    public UserResponse getUserById(@PathVariable Long id) {

        User user = adminService.getUser(id);

        return UserResponse.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .build();
    }

    @GetMapping("/users/search")
    public List<UserResponse> searchUsers(@RequestParam String query) {
        String cleanQuery;
        if (query.startsWith("@")) {
            cleanQuery = query.substring(1);
        } else {
            cleanQuery = query;
        }
        
        java.util.List<User> users = userRepository.findByUsernameContainingIgnoreCase(cleanQuery);
        java.util.List<UserResponse> responses = new java.util.ArrayList<>();
        for (User user : users) {
            responses.add(UserResponse.builder()
                    .userId(user.getUserId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .build());
        }
        return responses;
    }

    @GetMapping("/users/username/{username}")
    public UserResponse getUserByUsername(@PathVariable String username) {
        String cleanUsername;
        if (username.startsWith("@")) {
            cleanUsername = username.substring(1);
        } else {
            cleanUsername = username;
        }
        
        User user = userRepository.findByUsernameIgnoreCase(cleanUsername)
                .orElseThrow(() -> new com.twitter.auth.service.exception.UserNotFoundException("User not found"));
        return UserResponse.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .build();
    }
}
