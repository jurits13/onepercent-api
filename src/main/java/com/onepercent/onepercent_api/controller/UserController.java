package com.onepercent.onepercent_api.controller;

import com.onepercent.onepercent_api.dto.response.UserResponse;
import com.onepercent.onepercent_api.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User user) {
        UserResponse response = new UserResponse(
                user.getId(),
                user.getActualUsername(),
                user.getEmail(),
                user.getCreatedAt()
        );
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
