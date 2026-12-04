package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.dto.response.UserStatusDto;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

  private final UserService userService;
  private final UserStatusService userStatusService;

  @RequestMapping(method = RequestMethod.POST, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<UserDto> create(
      @Valid @RequestPart("userCreateRequest") UserCreateRequest request,
      @RequestPart(value = "profile", required = false) MultipartFile profile)
      throws IOException {
    log.debug(
        "사용자 생성 요청: username = {}, 프로필 첨부 = {}",
        request.username(),
        profile != null && !profile.isEmpty());
    UserDto created = userService.create(request, toProfileRequest(profile));
    log.info("사용자 생성 완료: userId = {}", created.id());
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @RequestMapping(
      value = "/{userId}",
      method = RequestMethod.PATCH,
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<UserDto> update(
      @PathVariable UUID userId,
      @Valid @RequestPart("userUpdateRequest") UserUpdateRequest request,
      @RequestPart(value = "profile", required = false) MultipartFile profile)
      throws IOException {
    log.debug("사용자 수정 요청: userId = {}, 프로필 첨부 = {}", userId, profile != null && !profile.isEmpty());
    UserDto updated = userService.update(userId, request, toProfileRequest(profile));
    log.info("사용자 수정 완료: userId = {}", userId);
    return ResponseEntity.ok(updated);
  }

  @RequestMapping(value = "/{userId}/userStatus", method = RequestMethod.PATCH)
  public ResponseEntity<UserStatusDto> updateUserStatus(
      @PathVariable UUID userId, @Valid @RequestBody UserStatusUpdateRequest request) {
    return ResponseEntity.ok(userStatusService.updateByUserId(userId, request.newLastActiveAt()));
  }

  @RequestMapping(value = "/{userId}", method = RequestMethod.DELETE)
  public ResponseEntity<Void> delete(@PathVariable UUID userId) {
    log.debug("사용자 삭제 요청: userId = {}", userId);
    userService.delete(userId);
    log.info("사용자 삭제 완료: userId = {}", userId);
    return ResponseEntity.noContent().build();
  }

  @RequestMapping(method = RequestMethod.GET)
  public ResponseEntity<List<UserDto>> findAll() {
    return ResponseEntity.ok(userService.findAll());
  }

  private Optional<BinaryContentCreateRequest> toProfileRequest(MultipartFile profile)
      throws IOException {
    if (profile == null || profile.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(
        new BinaryContentCreateRequest(
            profile.getOriginalFilename(), profile.getContentType(), profile.getBytes()));
  }
}
