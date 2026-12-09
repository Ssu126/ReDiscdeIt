package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;
  @Autowired private UserRepository userRepository;

  @Test
  @DisplayName("사용자 생성 성공 - DB에 저장되고 201 반환")
  void create_success() throws Exception {
    // given
    UserCreateRequest request = new UserCreateRequest("su1", "su1@email.com", "su1111");

    // when & then
    mockMvc
        .perform(multipart("/api/users").file(createPart(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.username").value("su1"))
        .andExpect(jsonPath("$.email").value("su1@email.com"));

    assertThat(userRepository.existsByUsername("su1")).isTrue();
  }

  @Test
  @DisplayName("사용자 생성 실패 - 중복 username이면 409 반환")
  void create_fail_duplicateUsername() throws Exception {
    // given
    saveUser("su1", "su1@email.com");
    UserCreateRequest request = new UserCreateRequest("su1", "other@email.com", "su2222");

    // when & then
    mockMvc
        .perform(multipart("/api/users").file(createPart(request)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("DUPLICATE_USER"));
  }

  @Test
  @DisplayName("사용자 수정 성공 - 변경된 username 반환")
  void update_success() throws Exception {
    // given
    User user = saveUser("su1", "su1@email.com");
    UserUpdateRequest request = new UserUpdateRequest("su2", null, null);

    // when & then
    mockMvc
        .perform(
            multipart(HttpMethod.PATCH, "/api/users/{userId}", user.getId())
                .file(updatePart(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("su2"));

    assertThat(userRepository.existsByUsername("su2")).isTrue();
  }

  @Test
  @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자면 404 반환")
  void update_fail_userNotFound() throws Exception {
    // given
    UserUpdateRequest request = new UserUpdateRequest("new", null, null);

    // when & then
    mockMvc
        .perform(
            multipart(HttpMethod.PATCH, "/api/users/{userId}", UUID.randomUUID())
                .file(updatePart(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자 삭제 성공 - DB에서 삭제되고 204 반환")
  void delete_success() throws Exception {
    // given
    User user = saveUser("su1", "su1@email.com");

    // when & then
    mockMvc.perform(delete("/api/users/{userId}", user.getId())).andExpect(status().isNoContent());
    assertThat(userRepository.findById(user.getId())).isEmpty();
  }

  @Test
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자면 404 반환")
  void delete_fail_userNotFound() throws Exception {
    // when & then
    mockMvc
        .perform(delete("/api/users/{userId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자 목록 조회 성공 - 저장된 사용자 모두 반환")
  void findAll_success() throws Exception {
    // given
    saveUser("su1", "su1@email.com");
    saveUser("su2", "su2@email.com");

    // when & then
    mockMvc
        .perform(get("/api/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  @DisplayName("사용자 목록 조회 실패 - 사용자가 없으면 빈 배열 반환")
  void findAll_fail_empty() throws Exception {
    // when & then
    mockMvc
        .perform(get("/api/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isEmpty());
  }

  private MockMultipartFile createPart(UserCreateRequest request) {
    return new MockMultipartFile(
        "userCreateRequest",
        "",
        MediaType.APPLICATION_JSON_VALUE,
        jsonMapper.writeValueAsBytes(request));
  }

  private MockMultipartFile updatePart(UserUpdateRequest request) {
    return new MockMultipartFile(
        "userUpdateRequest",
        "",
        MediaType.APPLICATION_JSON_VALUE,
        jsonMapper.writeValueAsBytes(request));
  }

  private User saveUser(String username, String email) {
    return userRepository.save(new User(username, email, "su1111", null));
  }
}
