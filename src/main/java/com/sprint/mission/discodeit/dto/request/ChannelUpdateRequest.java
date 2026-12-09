package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Size;

public record ChannelUpdateRequest(
    @Size(max = 30) String newName, @Size(max = 500) String newDescription) {}
