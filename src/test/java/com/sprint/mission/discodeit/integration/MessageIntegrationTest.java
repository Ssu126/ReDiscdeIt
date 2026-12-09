package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
class MessageIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;
  @Autowired private UserRepository userRepository;
  @Autowired private ChannelRepository channelRepository;
  @Autowired private MessageRepository messageRepository;

  private User author;
  private Channel channel;

  @BeforeEach
  void setUp() {
    author = userRepository.save(new User("su1", "su1@email.com", "su1111", null));
    channel = channelRepository.save(new Channel("public1", "잡담방1", ChannelType.PUBLIC));
  }

  @Test
  @DisplayName("메시지 생성 성공 - DB에 저장되고 201 반환")
  void create_success() throws Exception {
    // given
    MessageCreateRequest request =
        new MessageCreateRequest("hello", author.getId(), channel.getId());

    // when & then
    mockMvc
        .perform(multipart("/api/messages").file(createPart(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.content").value("hello"))
        .andExpect(jsonPath("$.channelId").value(channel.getId().toString()));

    assertThat(messageRepository.count()).isEqualTo(1);
  }

  @Test
  @DisplayName("메시지 생성 실패 - 내용이 비어있으면 400 반환")
  void create_fail_blankContent() throws Exception {
    // given
    MessageCreateRequest request = new MessageCreateRequest("", author.getId(), channel.getId());

    // when & then
    mockMvc
        .perform(multipart("/api/messages").file(createPart(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
        .andExpect(jsonPath("$.details.content").exists());

    assertThat(messageRepository.count()).isZero();
  }

  @Test
  @DisplayName("메시지 수정 성공 - 변경된 내용 반환")
  void update_success() throws Exception {
    // given
    Message message = saveMessage("hello1");
    MessageUpdateRequest request = new MessageUpdateRequest("hello2");

    // when & then
    mockMvc
        .perform(
            patch("/api/messages/{messageId}", message.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(message.getId().toString()))
        .andExpect(jsonPath("$.content").value("hello2"));

    Message found = messageRepository.findById(message.getId()).orElseThrow();
    assertThat(found.getContent()).isEqualTo("hello2");
  }

  @Test
  @DisplayName("메시지 수정 실패 - 존재하지 않는 메시지면 404 반환")
  void update_fail_messageNotFound() throws Exception {
    // given
    MessageUpdateRequest request = new MessageUpdateRequest("hello2");

    // when & then
    mockMvc
        .perform(
            patch("/api/messages/{messageId}", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 삭제 성공 - DB에서 삭제되고 204 반환")
  void delete_success() throws Exception {
    // given
    Message message = saveMessage("hello1");

    // when & then
    mockMvc
        .perform(delete("/api/messages/{messageId}", message.getId()))
        .andExpect(status().isNoContent());

    assertThat(messageRepository.findById(message.getId())).isEmpty();
  }

  @Test
  @DisplayName("메시지 삭제 실패 - 존재하지 않는 메시지면 404 반환")
  void delete_fail_messageNotFound() throws Exception {
    // when & then
    mockMvc
        .perform(delete("/api/messages/{messageId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("채널 메시지 목록 조회 성공 - 채널의 메시지 모두 반환")
  void findAllByChannelId_success() throws Exception {
    // given
    saveMessage("hello1");
    saveMessage("hello2");

    // when & then
    mockMvc
        .perform(get("/api/messages").param("channelId", channel.getId().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  @Test
  @DisplayName("채널 메시지 목록 조회 성공 - 커서 조회 시 page 파라미터는 무시")
  void findAllByChannelId_success_cursorIgnoresPage() throws Exception {
    // given
    saveMessage("hello1");
    saveMessage("hello2");
    saveMessage("hello3");

    // when & then
    mockMvc
        .perform(
            get("/api/messages")
                .param("channelId", channel.getId().toString())
                .param("cursor", "2999-01-01T00:00:00Z")
                .param("page", "1")
                .param("size", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2));
  }

  @Test
  @DisplayName("채널 메시지 목록 조회 실패 - 메시지가 없으면 빈 페이지 반환")
  void findAllByChannelId_fail_empty() throws Exception {
    // when & then
    mockMvc
        .perform(get("/api/messages").param("channelId", UUID.randomUUID().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  private MockMultipartFile createPart(MessageCreateRequest request) {
    return new MockMultipartFile(
        "messageCreateRequest",
        "",
        MediaType.APPLICATION_JSON_VALUE,
        jsonMapper.writeValueAsBytes(request));
  }

  private Message saveMessage(String content) {
    return messageRepository.save(new Message(content, author, channel, List.of()));
  }
}
