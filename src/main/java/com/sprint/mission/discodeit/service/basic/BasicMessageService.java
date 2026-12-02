package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicMessageService implements MessageService {

  private final MessageRepository messageRepository;
  private final UserRepository userRepository;
  private final ChannelRepository channelRepository;
  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentStorage binaryContentStorage;
  private final MessageMapper messageMapper;
  private final PageResponseMapper pageResponseMapper;

  @Override
  @Transactional
  public MessageDto create(
      MessageCreateRequest messageCreateRequest, List<BinaryContentCreateRequest> attachments) {
    User author = findUserOrThrow(messageCreateRequest.authorId());
    Channel channel = findChannelOrThrow(messageCreateRequest.channelId());
    validateContent(messageCreateRequest.content());

    List<BinaryContent> attachmentContents = saveAttachments(attachments);

    Message message =
        messageRepository.save(
            new Message(messageCreateRequest.content(), author, channel, attachmentContents));

    log.debug(
        "메시지 저장: messageId = {}, authorId = {}, channelId = {}, 첨부 수 = {}",
        message.getId(),
        author.getId(),
        channel.getId(),
        attachmentContents.size());
    return messageMapper.toDto(message);
  }

  @Override
  public MessageDto find(UUID id) {
    Message message = findMessageOrThrow(id);
    return messageMapper.toDto(message);
  }

  @Override
  public PageResponse<MessageDto> findAllByChannelId(
      UUID channelId, Instant cursor, Pageable pageable) {

    Pageable firstPage = PageRequest.of(0, pageable.getPageSize(), pageable.getSort());

    Slice<MessageDto> slice =
        (cursor == null
                ? messageRepository.findAllByChannelId(channelId, firstPage)
                : messageRepository.findAllByChannelIdAndCreatedAtLessThan(
                    channelId, cursor, pageable))
            .map(messageMapper::toDto);

    Instant nextCursor =
        slice.hasNext() ? slice.getContent().get(slice.getContent().size() - 1).createdAt() : null;

    return pageResponseMapper.fromSlice(slice, nextCursor);
  }

  @Override
  @Transactional
  public MessageDto update(UUID id, MessageUpdateRequest request) {
    Message message = findMessageOrThrow(id);
    validateContent(request.newContent());

    message.update(request.newContent());

    log.debug("메시지 내용 변경: messageId = {}", id);
    return messageMapper.toDto(message);
  }

  @Override
  @Transactional
  public void delete(UUID id) {
    findMessageOrThrow(id);
    log.debug("메시지 삭제 처리: messageId = {}", id);
    messageRepository.deleteById(id);
  }

  private List<BinaryContent> saveAttachments(List<BinaryContentCreateRequest> attachments) {
    return attachments.stream()
        .map(
            request -> {
              BinaryContent binaryContent = binaryContentRepository.save(request.toEntity());
              binaryContentStorage.put(binaryContent.getId(), request.bytes());
              log.debug(
                  "첨부 파일 저장: binaryContentId = {}, fileName = {}",
                  binaryContent.getId(),
                  binaryContent.getFileName());
              return binaryContent;
            })
        .toList();
  }

  private User findUserOrThrow(UUID userId) {
    return userRepository
        .findById(userId)
        .orElseThrow(
            () -> {
              log.warn("존재하지 않는 사용자: userId = {}", userId);
              return new NoSuchElementException("존재하지 않는 유저 id: " + userId);
            });
  }

  private Message findMessageOrThrow(UUID id) {
    return messageRepository
        .findById(id)
        .orElseThrow(
            () -> {
              log.warn("존재하지 않는 메시지: messageId = {}", id);
              return new NoSuchElementException("존재하지 않는 메시지 id: " + id);
            });
  }

  private Channel findChannelOrThrow(UUID channelId) {
    return channelRepository
        .findById(channelId)
        .orElseThrow(
            () -> {
              log.warn("존재하지 않는 채널: channelId = {}", channelId);
              return new NoSuchElementException("존재하지 않는 채널 id: " + channelId);
            });
  }

  private void validateContent(String content) {
    if (content == null || content.isBlank()) {
      log.warn("빈 메시지 내용으로 요청 거부");
      throw new IllegalArgumentException("메시지 내용이 비어있습니다.");
    }
  }
}
