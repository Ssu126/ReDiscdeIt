package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(MessageController.class)
class MessageControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;

  @MockitoBean private MessageService messageService;

  @Test
  @DisplayName("메시지 생성 성공 - 첨부파일과 메시지 반환 및 201")
  void create_success() throws Exception {
    // given
    UUID authorId = UUID.randomUUID();
    UUID channelId = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();
    MessageCreateRequest request = new MessageCreateRequest("hello", authorId, channelId);
    MessageDto response =
        new MessageDto(messageId, "hello", null, channelId, List.of(), Instant.now(), null);
    MockMultipartFile requestPart =
        new MockMultipartFile(
            "messageCreateRequest",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            jsonMapper.writeValueAsBytes(request));
    MockMultipartFile attachment =
        new MockMultipartFile("attachments", "a.png", MediaType.IMAGE_PNG_VALUE, "file".getBytes());

    given(messageService.create(any(MessageCreateRequest.class), anyList())).willReturn(response);

    // when & then
    mockMvc
        .perform(multipart("/api/messages").file(requestPart).file(attachment))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(messageId.toString()))
        .andExpect(jsonPath("$.content").value("hello"))
        .andExpect(jsonPath("$.channelId").value(channelId.toString()));
  }

  @Test
  @DisplayName("메시지 생성 실패 - 내용이 비어있으면 400 반환")
  void create_fail_blankContent() throws Exception {
    // given
    MessageCreateRequest request =
        new MessageCreateRequest("", UUID.randomUUID(), UUID.randomUUID());
    MockMultipartFile requestPart =
        new MockMultipartFile(
            "messageCreateRequest",
            "",
            MediaType.APPLICATION_JSON_VALUE,
            jsonMapper.writeValueAsBytes(request));

    // when & then
    mockMvc
        .perform(multipart("/api/messages").file(requestPart))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        .andExpect(jsonPath("$.details.content").exists());
    then(messageService).should(never()).create(any(), any());
  }

  @Test
  @DisplayName("채널 메시지 수정 성공 - 수정된 메시지 JSON 반환")
  void update_success() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();
    MessageUpdateRequest request = new MessageUpdateRequest("new");
    MessageDto response =
        new MessageDto(
            messageId,
            "new",
            null,
            UUID.randomUUID(),
            List.of(),
            Instant.parse("2026-01-01T00:00:00Z"),
            Instant.parse("2026-01-02T00:00:00Z"));

    given(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
        .willReturn(response);

    // when & then
    mockMvc
        .perform(
            patch("/api/messages/{messageId}", messageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(messageId.toString()))
        .andExpect(jsonPath("$.content").value("new"));
  }

  @Test
  @DisplayName("채널 메시지 수정 실패 - 존재하지 않는 메시지면 404 반환")
  void update_fail_messageNotFound() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();
    MessageUpdateRequest request = new MessageUpdateRequest("new");

    given(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
        .willThrow(new MessageNotFoundException(messageId));

    // when & then
    mockMvc
        .perform(
            patch("/api/messages/{messageId}", messageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("채널 메시지 목록 조회 성공 - 페이지 응답 JSON 반환")
  void findAllByChannelId_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
    MessageDto message =
        new MessageDto(UUID.randomUUID(), "hello", null, channelId, List.of(), createdAt, null);
    PageResponse<MessageDto> response =
        new PageResponse<>(List.of(message), createdAt, 1, true, null);

    given(messageService.findAllByChannelId(eq(channelId), isNull(), any(Pageable.class)))
        .willReturn(response);

    // when & then
    mockMvc
        .perform(get("/api/messages").param("channelId", channelId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].content").value("hello"))
        .andExpect(jsonPath("$.hasNext").value(true))
        .andExpect(jsonPath("$.nextCursor").value("2026-01-01T00:00:00Z"));
  }

  @Test
  @DisplayName("채널 메시지 목록 조회 실패 - 메시지가 없으면 빈 페이지 반환")
  void findAllByChannelId_fail_empty() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    PageResponse<MessageDto> response = new PageResponse<>(List.of(), null, 0, false, null);

    given(messageService.findAllByChannelId(eq(channelId), isNull(), any(Pageable.class)))
        .willReturn(response);

    // when & then
    mockMvc
        .perform(get("/api/messages").param("channelId", channelId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.hasNext").value(false))
        .andExpect(jsonPath("$.nextCursor").doesNotExist());
  }
}
