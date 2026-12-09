package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private BinaryContentRepository binaryContentRepository;
  @Mock private BinaryContentStorage binaryContentStorage;
  @Mock private UserMapper userMapper;

  @InjectMocks private BasicUserService basicUserService;

  @Test
  @DisplayName("사용자 생성 성공")
  void create_success() {
    // given
    UserCreateRequest request = new UserCreateRequest("su1", "su1@email.com", "su1111");
    UserDto expected = new UserDto(UUID.randomUUID(), "su1", "su1@email.com", null, true);

    given(userRepository.existsByUsername("su1")).willReturn(false);
    given(userRepository.existsByEmail("su1@email.com")).willReturn(false);
    given(userRepository.save(any(User.class))).willAnswer(inv -> inv.getArgument(0));
    given(userMapper.toDto(any(User.class))).willReturn(expected);

    // when
    UserDto result = basicUserService.create(request, Optional.empty());

    // then
    assertThat(result).isEqualTo(expected);
    then(userRepository).should().save(any(User.class));
  }

  @Test
  @DisplayName("사용자 생성 실패 - username 중복")
  void create_fail_duplicateUsername() {
    // given
    UserCreateRequest request = new UserCreateRequest("su1", "su1@email.com", "su1111");

    given(userRepository.existsByUsername("su1")).willReturn(true);

    // when & then
    assertThatThrownBy(() -> basicUserService.create(request, Optional.empty()))
        .isInstanceOf(UserAlreadyExistsException.class);
    then(userRepository).should(never()).save(any());
  }

  @Test
  @DisplayName("사용자 수정 성공")
  void update_success() {
    // given
    UUID userId = UUID.randomUUID();
    User user = new User("su1", "su1@email.com", "su1111", null);
    UserUpdateRequest request = new UserUpdateRequest("su2", null, null);
    UserDto expected = new UserDto(userId, "su2", "su1@email.com", null, true);

    given(userRepository.findById(userId)).willReturn(Optional.of(user));
    given(userRepository.existsByUsername("su2")).willReturn(false);
    given(userMapper.toDto(user)).willReturn(expected);

    // when
    UserDto result = basicUserService.update(userId, request, Optional.empty());

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(user.getUsername()).isEqualTo("su2");
  }

  @Test
  @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자")
  void update_fail_userNotFound() {
    // given
    UUID userId = UUID.randomUUID();
    UserUpdateRequest request = new UserUpdateRequest("su2", null, null);

    given(userRepository.findById(userId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicUserService.update(userId, request, Optional.empty()))
        .isInstanceOf(UserNotFoundException.class);
    then(userMapper).should(never()).toDto(any());
  }

  @Test
  @DisplayName("사용자 삭제 성공")
  void delete_success() {
    // given
    UUID userId = UUID.randomUUID();
    User user = new User("su1", "su1@email.com", "su1111", null);

    given(userRepository.findById(userId)).willReturn(Optional.of(user));

    // when
    basicUserService.delete(userId);

    // then
    then(userRepository).should().delete(user);
  }

  @Test
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자")
  void delete_fail_userNotFound() {
    // given
    UUID userId = UUID.randomUUID();

    given(userRepository.findById(userId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicUserService.delete(userId))
        .isInstanceOf(UserNotFoundException.class);
    then(userRepository).should(never()).delete(any());
  }
}
