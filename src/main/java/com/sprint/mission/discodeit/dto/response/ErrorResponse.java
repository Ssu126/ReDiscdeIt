package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;
import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
    Instant timestamp,
    String code,
    String message,
    Map<String, Object> details,
    String exceptionType,
    int status) {

  public static ErrorResponse of(DiscodeitException e) {
    ErrorCode code = e.getErrorCode();
    return new ErrorResponse(
        e.getTimestamp(),
        code.name(),
        code.getMessage(),
        e.getDetails(),
        e.getClass().getSimpleName(),
        code.getStatus().value());
  }

  public static ErrorResponse of(ErrorCode code, Exception e, Map<String, Object> details) {
    return new ErrorResponse(
        Instant.now(),
        code.name(),
        code.getMessage(),
        details,
        e.getClass().getSimpleName(),
        code.getStatus().value());
  }

  public static ErrorResponse of(ErrorCode code, Exception e) {
    return of(code, e, Map.of());
  }
}
