package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @Size(max = 10) String newUsername,
    @Email @Size(max = 30) String newEmail,
    @Size(max = 20) String newPassword) {}
