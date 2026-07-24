package com.onepercent.onepercent_api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class UserResponse {

    private UUID id;

    private String username;

    private String email;

    private Instant createdAt;
}
