package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

public record PrivateChannelCreateRequest(@NotEmpty List<UUID> participantIds) {

  public PrivateChannelCreateRequest {
    if (participantIds != null) {
      participantIds = participantIds.stream().distinct().toList();
    }
  }
}
