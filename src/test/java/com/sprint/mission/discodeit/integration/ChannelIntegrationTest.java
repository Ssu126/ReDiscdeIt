package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChannelIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;
  @Autowired private ChannelRepository channelRepository;

  @Test
  @DisplayName("공개 채널 생성 성공 - DB에 저장되고 201 반환")
  void createPublic_success() throws Exception {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("public", "잡담방");

    // when & then
    mockMvc
        .perform(
            post("/api/channels/public")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.name").value("public"))
        .andExpect(jsonPath("$.type").value("PUBLIC"));

    assertThat(channelRepository.count()).isEqualTo(1);
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 이름이 비어있으면 400 반환")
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

    assertThat(channelRepository.count()).isZero();
  }

  @Test
  @DisplayName("채널 수정 성공 - 변경된 이름과 설명 반환")
  void update_success() throws Exception {
    // given
    Channel channel = saveChannel("public1", "잡담방1");
    ChannelUpdateRequest request = new ChannelUpdateRequest("public2", "잡담방2");

    // when & then
    mockMvc
        .perform(
            patch("/api/channels/{channelId}", channel.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(channel.getId().toString()))
        .andExpect(jsonPath("$.name").value("public2"))
        .andExpect(jsonPath("$.description").value("잡담방2"));

    Channel found = channelRepository.findById(channel.getId()).orElseThrow();
    assertThat(found.getName()).isEqualTo("public2");
  }

  @Test
  @DisplayName("채널 수정 실패 - 존재하지 않는 채널이면 404 반환")
  void update_fail_channelNotFound() throws Exception {
    // given
    ChannelUpdateRequest request = new ChannelUpdateRequest("public2", "잡담방2");

    // when & then
    mockMvc
        .perform(
            patch("/api/channels/{channelId}", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  @Test
  @DisplayName("채널 삭제 성공 - DB에서 삭제하고 204 반환")
  void delete_success() throws Exception {
    // given
    Channel channel = saveChannel("public1", "잡담방1");

    // when & then
    mockMvc
        .perform(delete("/api/channels/{channelId}", channel.getId()))
        .andExpect(status().isNoContent());

    assertThat(channelRepository.findById(channel.getId())).isEmpty();
  }

  @Test
  @DisplayName("채널 삭제 실패 - 존재하지 않는 채널이면 404 반환")
  void delete_fail_channelNotFound() throws Exception {
    // when & then
    mockMvc
        .perform(delete("/api/channels/{channelId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  private Channel saveChannel(String name, String description) {
    return channelRepository.save(new Channel(name, description, ChannelType.PUBLIC));
  }
}
