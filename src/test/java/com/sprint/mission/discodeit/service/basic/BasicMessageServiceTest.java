package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

  @Mock private MessageRepository messageRepository;
  @Mock private UserRepository userRepository;
  @Mock private ChannelRepository channelRepository;
  @Mock private BinaryContentRepository binaryContentRepository;
  @Mock private BinaryContentStorage binaryContentStorage;
  @Mock private MessageMapper messageMapper;
  @Spy private PageResponseMapper pageResponseMapper;

  @InjectMocks private BasicMessageService basicMessageService;

  @Test
  @DisplayName("메시지 생성 성공")
  void create_success() {
    // given
    UUID authorId = UUID.randomUUID();
    UUID channelId = UUID.randomUUID();
    UUID binaryContentId = UUID.randomUUID();
    byte[] bytes = "file".getBytes();

    MessageCreateRequest request = new MessageCreateRequest("hello", authorId, channelId);
    BinaryContentCreateRequest attachment =
        new BinaryContentCreateRequest("a.png", "image/png", bytes);
    MessageDto expected =
        new MessageDto(UUID.randomUUID(), "hello", null, channelId, List.of(), Instant.now(), null);

    given(userRepository.findById(authorId))
        .willReturn(Optional.of(new User("su1", "su1@email.com", "su1111", null)));
    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(new Channel("public", null, ChannelType.PUBLIC)));
    given(binaryContentRepository.save(any(BinaryContent.class)))
        .willAnswer(
            inv -> {
              BinaryContent binaryContent = inv.getArgument(0);
              ReflectionTestUtils.setField(binaryContent, "id", binaryContentId);
              return binaryContent;
            });
    given(messageRepository.save(any(Message.class))).willAnswer(inv -> inv.getArgument(0));
    given(messageMapper.toDto(any(Message.class))).willReturn(expected);

    // when
    MessageDto result = basicMessageService.create(request, List.of(attachment));

    // then
    assertThat(result).isEqualTo(expected);
    then(binaryContentStorage).should().put(binaryContentId, bytes);
    then(messageRepository).should().save(any(Message.class));
  }

  @Test
  @DisplayName("메시지 생성 실패 - 존재하지 않는 작성자")
  void create_fail_userNotFound() {
    // given
    UUID authorId = UUID.randomUUID();
    MessageCreateRequest request = new MessageCreateRequest("hello", authorId, UUID.randomUUID());

    given(userRepository.findById(authorId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicMessageService.create(request, List.of()))
        .isInstanceOf(UserNotFoundException.class);
    then(binaryContentRepository).should(never()).save(any());
    then(binaryContentStorage).should(never()).put(any(), any());
  }

  @Test
  @DisplayName("메시지 수정 성공")
  void update_success() {
    // given
    UUID messageId = UUID.randomUUID();
    Message message = createMessage("hello1");
    MessageUpdateRequest request = new MessageUpdateRequest("hello2");
    MessageDto expected =
        new MessageDto(
            messageId, "hello2", null, UUID.randomUUID(), List.of(), Instant.now(), null);

    given(messageRepository.findById(messageId)).willReturn(Optional.of(message));
    given(messageMapper.toDto(message)).willReturn(expected);

    // when
    MessageDto result = basicMessageService.update(messageId, request);

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(message.getContent()).isEqualTo("hello2");
  }

  @Test
  @DisplayName("메시지 수정 실패 - 존재하지 않는 메시지")
  void update_fail_messageNotFound() {
    // given
    UUID messageId = UUID.randomUUID();

    given(messageRepository.findById(messageId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(
            () -> basicMessageService.update(messageId, new MessageUpdateRequest("hello2")))
        .isInstanceOf(MessageNotFoundException.class);
    then(messageMapper).should(never()).toDto(any());
  }

  @Test
  @DisplayName("메시지 삭제 성공")
  void delete_success() {
    // given
    UUID messageId = UUID.randomUUID();

    given(messageRepository.findById(messageId)).willReturn(Optional.of(createMessage("hello1")));

    // when
    basicMessageService.delete(messageId);

    // then
    then(messageRepository).should().deleteById(messageId);
  }

  @Test
  @DisplayName("메시지 삭제 실패 - 존재하지 않는 메시지")
  void delete_fail_messageNotFound() {
    // given
    UUID messageId = UUID.randomUUID();

    given(messageRepository.findById(messageId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicMessageService.delete(messageId))
        .isInstanceOf(MessageNotFoundException.class);
    then(messageRepository).should(never()).deleteById(any());
  }

  @Test
  @DisplayName("채널 메시지 조회 성공 - 첫 페이지, 다음 페이지 존재")
  void findAllByChannelId_success() {
    // given
    UUID channelId = UUID.randomUUID();
    Pageable pageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt"));
    Message message1 = createMessage("hello1");
    Message message2 = createMessage("hello2");
    Instant time1 = Instant.parse("2026-01-02T00:00:00Z");
    Instant time2 = Instant.parse("2026-01-01T00:00:00Z");
    MessageDto dto1 =
        new MessageDto(UUID.randomUUID(), "hello1", null, channelId, List.of(), time1, null);
    MessageDto dto2 =
        new MessageDto(UUID.randomUUID(), "hello2", null, channelId, List.of(), time2, null);

    given(messageRepository.findAllByChannelId(channelId, pageable))
        .willReturn(new SliceImpl<>(List.of(message1, message2), pageable, true));
    given(messageMapper.toDto(message1)).willReturn(dto1);
    given(messageMapper.toDto(message2)).willReturn(dto2);

    // when
    PageResponse<MessageDto> result =
        basicMessageService.findAllByChannelId(channelId, null, pageable);

    // then
    assertThat(result.content()).containsExactly(dto1, dto2);
    assertThat(result.hasNext()).isTrue();
    assertThat(result.nextCursor()).isEqualTo(time2);
    then(messageRepository)
        .should(never())
        .findAllByChannelIdAndCreatedAtLessThan(any(), any(), any());
  }

  @Test
  @DisplayName("채널 메시지 조회 실패 - 조회 중 예외 발생 시 변환하지 않음.")
  void findAllByChannelId_fail_repositoryError() {
    // given
    UUID channelId = UUID.randomUUID();
    Pageable pageable = PageRequest.of(0, 2);

    given(messageRepository.findAllByChannelId(channelId, pageable))
        .willThrow(new RuntimeException("DB 오류"));

    // when & then
    assertThatThrownBy(() -> basicMessageService.findAllByChannelId(channelId, null, pageable))
        .isInstanceOf(RuntimeException.class);
    then(messageMapper).should(never()).toDto(any());
    then(pageResponseMapper).should(never()).fromSlice(any(), any());
  }

  private Message createMessage(String content) {
    return new Message(
        content,
        new User("su1", "su1@email.com", "su1111", null),
        new Channel("public", null, ChannelType.PUBLIC),
        List.of());
  }
}
