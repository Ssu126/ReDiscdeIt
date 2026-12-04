package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
    @NotBlank @Size(max = 10) String username,
    @NotBlank @Email @Size(max = 30) String email,
    @NotBlank @Size(max = 20) String password) {}
