package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicUserService implements UserService {

  private final UserRepository userRepository;
  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentStorage binaryContentStorage;
  private final UserMapper userMapper;

  @Override
  @Transactional
  public UserDto create(UserCreateRequest request, Optional<BinaryContentCreateRequest> profile) {
    validateDuplicateUsername(request.username());
    validateDuplicateEmail(request.email());

    BinaryContent profileContent = saveProfile(profile);
    User user = new User(request.username(), request.email(), request.password(), profileContent);
    new UserStatus(user, Instant.now());

    User savedUser = userRepository.save(user);
    log.debug(
        "사용자 저장: userId = {}, 프로필 = {}",
        savedUser.getId(),
        profileContent != null ? profileContent.getId() : "없음");
    return userMapper.toDto(savedUser);
  }

  @Override
  public UserDto find(UUID id) {
    User user = findUserOrThrow(id);
    return userMapper.toDto(user);
  }

  @Override
  public List<UserDto> findAll() {
    return userRepository.findAll().stream().map(userMapper::toDto).toList();
  }

  @Override
  @Transactional
  public UserDto update(
      UUID id, UserUpdateRequest updateRequest, Optional<BinaryContentCreateRequest> profile) {
    User user = findUserOrThrow(id);

    if (updateRequest.newUsername() != null
        && !updateRequest.newUsername().equals(user.getUsername())) {
      validateDuplicateUsername(updateRequest.newUsername());
    }
    if (updateRequest.newEmail() != null && !updateRequest.newEmail().equals(user.getEmail())) {
      validateDuplicateEmail(updateRequest.newEmail());
    }

    BinaryContent newProfile = saveProfile(profile);

    user.update(
        updateRequest.newUsername(),
        updateRequest.newEmail(),
        updateRequest.newPassword(),
        newProfile);

    log.debug(
        "사용자 정보 변경: userId = {}, 이름 변경 = {}, 이메일 변경 = {}, 비밀번호 변경 = {}, 프로필 변경 = {}",
        id,
        updateRequest.newUsername() != null,
        updateRequest.newEmail() != null,
        updateRequest.newPassword() != null,
        newProfile != null);

    return userMapper.toDto(user);
  }

  @Override
  @Transactional
  public void delete(UUID id) {
    User user = findUserOrThrow(id);
    log.debug("사용자 삭제 처리: userId = {}", id);
    userRepository.delete(user);
  }

  private BinaryContent saveProfile(Optional<BinaryContentCreateRequest> profile) {
    return profile
        .map(
            request -> {
              BinaryContent binaryContent = binaryContentRepository.save(request.toEntity());
              binaryContentStorage.put(binaryContent.getId(), request.bytes());
              log.debug(
                  "프로필 이미지 저장: binaryContentId = {}, fileName = {}",
                  binaryContent.getId(),
                  binaryContent.getFileName());
              return binaryContent;
            })
        .orElse(null);
  }

  private void validateDuplicateUsername(String username) {
    if (userRepository.existsByUsername(username)) {
      log.warn("사용자 이름 중복: username = {}", username);
      throw new IllegalArgumentException("이미 존재하는 이름: " + username);
    }
  }

  private void validateDuplicateEmail(String email) {
    if (userRepository.existsByEmail(email)) {
      log.warn("이메일 중복으로 요청 거부");
      throw new IllegalArgumentException("이미 존재하는 이메일: " + email);
    }
  }

  private User findUserOrThrow(UUID id) {
    return userRepository
        .findById(id)
        .orElseThrow(
            () -> {
              log.warn("존재하지 않는 사용자: userId = {}", id);
              return new NoSuchElementException("존재하지 않는 유저 id: " + id);
            });
  }
}
