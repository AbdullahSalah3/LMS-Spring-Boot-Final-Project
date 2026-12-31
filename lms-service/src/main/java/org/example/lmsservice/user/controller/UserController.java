package org.example.lmsservice.user.controller;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.user.dto.UserResponse;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    @GetMapping("/me")
    UserResponse currentUser(@AuthenticationPrincipal LmsUser user) {
        return UserResponse.from(user);
    }
}