package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(UserController.class)
class UserControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;

  @MockitoBean private UserService userService;
  @MockitoBean private UserStatusService userStatusService;

  @Test
  @DisplayName("사용자 생성 성공 - 사용자 JSON 반환 및 201")
  void create_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    UserCreateRequest request = new UserCreateRequest("su1", "su1@email.com", "su1111");
    UserDto response = new UserDto(userId, "su1", "su1@email.com", null, true);
    MockMultipartFile requestPart =
        new MockMultipartFile(
            "userCreateRequest",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            jsonMapper.writeValueAsBytes(request));

    given(userService.create(any(UserCreateRequest.class), any())).willReturn(response);

    // when & then
    mockMvc
        .perform(multipart("/api/users").file(requestPart))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(userId.toString()))
        .andExpect(jsonPath("$.username").value("su1"))
        .andExpect(jsonPath("$.email").value("su1@email.com"));
  }

  @Test
  @DisplayName("사용자 생성 실패 - 이메일 형식이 잘못되면 400 반환")
  void create_fail_invalidEmail() throws Exception {
    // given
    UserCreateRequest request = new UserCreateRequest("su1", "wrongEmail", "su1111");
    MockMultipartFile requestPart =
        new MockMultipartFile(
            "userCreateRequest",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            jsonMapper.writeValueAsBytes(request));

    // when & then
    mockMvc
        .perform(multipart("/api/users").file(requestPart))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        .andExpect(jsonPath("$.details.email").exists());
    then(userService).should(never()).create(any(), any());
  }

  @Test
  @DisplayName("사용자 삭제 성공 - 204 반환")
  void delete_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();

    // when & then
    mockMvc.perform(delete("/api/users/{userId}", userId)).andExpect(status().isNoContent());
    then(userService).should().delete(userId);
  }

  @Test
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자면 404 반환")
  void delete_fail_userNotFound() throws Exception {
    // given
    UUID userId = UUID.randomUUID();

    willThrow(new UserNotFoundException(userId)).given(userService).delete(userId);

    // when & then
    mockMvc
        .perform(delete("/api/users/{userId}", userId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }
}
