package com.sprint.mission.discodeit.dto.request;

import com.sprint.mission.discodeit.entity.BinaryContent;

public record BinaryContentCreateRequest(String filename, String contentType, byte[] bytes) {

  public BinaryContent toEntity() {
    return new BinaryContent(filename, contentType, (long) bytes.length);
  }
}
