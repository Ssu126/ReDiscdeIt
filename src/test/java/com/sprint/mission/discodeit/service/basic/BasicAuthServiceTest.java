package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.sprint.mission.discodeit.dto.request.LoginRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.InvalidPasswordException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicAuthServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;

  @InjectMocks private BasicAuthService basicAuthService;

  @Test
  @DisplayName("로그인 성공")
  void login_success() {
    // given
    User user = new User("su1", "su1@email.com", "su1111", null);
    new UserStatus(user, Instant.parse("2026-01-01T00:00:00Z"));
    UserDto expected = new UserDto(UUID.randomUUID(), "su1", "su1@email.com", null, true);

    given(userRepository.findByUsername("su1")).willReturn(Optional.of(user));
    given(userMapper.toDto(user)).willReturn(expected);

    // when
    UserDto result = basicAuthService.login(new LoginRequest("su1", "su1111"));

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(user.getStatus().getLastActiveAt()).isAfter(Instant.parse("2026-01-01T00:00:00Z"));
  }

  @Test
  @DisplayName("로그인 실패 - 존재하지 않는 사용자")
  void login_fail_userNotFound() {
    // given
    given(userRepository.findByUsername("su1")).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicAuthService.login(new LoginRequest("su1", "su1111")))
        .isInstanceOf(UserNotFoundException.class);
  }

  @Test
  @DisplayName("로그인 실패 - 비밀번호 불일치")
  void login_fail_invalidPassword() {
    // given
    User user = new User("su1", "su1@email.com", "su1111", null);

    given(userRepository.findByUsername("su1")).willReturn(Optional.of(user));

    // when & then
    assertThatThrownBy(() -> basicAuthService.login(new LoginRequest("su1", "su2222")))
        .isInstanceOf(InvalidPasswordException.class);
  }
}
