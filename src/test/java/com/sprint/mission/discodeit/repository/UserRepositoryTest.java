package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class UserRepositoryTest {

  @Autowired private UserRepository userRepository;
  @Autowired private TestEntityManager em;

  @BeforeEach
  void setUp() {
    em.persist(new User("su1", "su1@email.com", "su1111", null));
    em.flush();
    em.clear();
  }

  @Test
  @DisplayName("username 존재 여부 확인 성공 - 존재하는 username")
  void existsByUsername_success() {
    assertThat(userRepository.existsByUsername("su1")).isTrue();
  }

  @Test
  @DisplayName("username 존재 여부 확인 실패 - 존재하지 않는 username")
  void existsByUsername_fail_notExists() {
    assertThat(userRepository.existsByUsername("su2")).isFalse();
  }

  @Test
  @DisplayName("email 존재 여부 확인 성공 - 존재하는 email")
  void existsByEmail_success() {
    assertThat(userRepository.existsByEmail("su1@email.com")).isTrue();
  }

  @Test
  @DisplayName("email 존재 여부 확인 실패 - 존재하지 않는 email")
  void existsByEmail_fail_notExists() {
    assertThat(userRepository.existsByEmail("su2@email.com")).isFalse();
  }

  @Test
  @DisplayName("username으로 사용자 조회 성공")
  void findByUsername_success() {
    Optional<User> result = userRepository.findByUsername("su1");

    assertThat(result).isPresent();
    assertThat(result.get().getEmail()).isEqualTo("su1@email.com");
    assertThat(result.get().getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName("username으로 사용자 조회 실패 - 존재하지 않는 username")
  void findByUsername_fail_notFound() {
    Optional<User> result = userRepository.findByUsername("su2");

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("전체 사용자 조회 성공 - 프로필, 상태 정보 함께 조회")
  void findAll_success() {
    // given
    User user =
        new User("su2", "su2@email.com", "su2222", new BinaryContent("a.png", "image/png", 4L));
    new UserStatus(user, Instant.now());
    em.persist(user);
    em.flush();
    em.clear();

    // when
    List<User> result = userRepository.findAll();

    // then
    assertThat(result).hasSize(2);
    User found =
        result.stream().filter(u -> u.getUsername().equals("su2")).findFirst().orElseThrow();
    assertThat(Hibernate.isInitialized(found.getProfile())).isTrue();
    assertThat(Hibernate.isInitialized(found.getStatus())).isTrue();
  }

  @Test
  @DisplayName("전체 사용자 조회 실패 - 사용자가 없으면 빈 목록")
  void findAll_fail_empty() {
    // given
    userRepository.deleteAll();
    em.flush();
    em.clear();

    // when & then
    assertThat(userRepository.findAll()).isEmpty();
  }
}
