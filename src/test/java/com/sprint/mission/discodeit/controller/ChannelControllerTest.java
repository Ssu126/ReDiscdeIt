package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.service.ChannelService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(ChannelController.class)
class ChannelControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;

  @MockitoBean private ChannelService channelService;

  @Test
  @DisplayName("공개 채널 생성 성공 - 채널 JSON 반환 및 201")
  void createPublic_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("public", "잡담방");
    ChannelDto response =
        new ChannelDto(channelId, "public", "잡담방", ChannelType.PUBLIC, null, List.of());

    given(channelService.createPublic(any(PublicChannelCreateRequest.class))).willReturn(response);

    // when & then
    mockMvc
        .perform(
            post("/api/channels/public")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(channelId.toString()))
        .andExpect(jsonPath("$.name").value("public"))
        .andExpect(jsonPath("$.type").value("PUBLIC"));
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 이름이 blank면 400 및 에러 상세 반환")
  void createPublic_fail_blankName() throws Exception {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("", "잡담방");

    // when & then
    mockMvc
        .perform(
            post("/api/channels/public")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        .andExpect(jsonPath("$.details.name").exists());
    then(channelService).should(never()).createPublic(any());
  }

  @Test
  @DisplayName("채널 수정 성공 - 수정된 채널 JSON 반환 및 200")
  void update_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    ChannelUpdateRequest request = new ChannelUpdateRequest("new", "새 설명");
    ChannelDto response =
        new ChannelDto(channelId, "new", "새 설명", ChannelType.PUBLIC, null, List.of());

    given(channelService.update(eq(channelId), any(ChannelUpdateRequest.class)))
        .willReturn(response);

    // when & then
    mockMvc
        .perform(
            patch("/api/channels/{channelId}", channelId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(channelId.toString()))
        .andExpect(jsonPath("$.name").value("new"))
        .andExpect(jsonPath("$.description").value("새 설명"));
  }

  @Test
  @DisplayName("채널 수정 실패 - 존재하지 않는 채널이면 404 반환")
  void update_fail_channelNotFound() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    ChannelUpdateRequest request = new ChannelUpdateRequest("new", null);

    given(channelService.update(eq(channelId), any(ChannelUpdateRequest.class)))
        .willThrow(new ChannelNotFoundException(channelId));

    // when & then
    mockMvc
        .perform(
            patch("/api/channels/{channelId}", channelId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }
}
