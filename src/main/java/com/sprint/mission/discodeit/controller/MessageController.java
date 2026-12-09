package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.service.MessageService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/messages")
public class MessageController {

  private final MessageService messageService;

  @RequestMapping(method = RequestMethod.POST, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<MessageDto> create(
      @Valid @RequestPart("messageCreateRequest") MessageCreateRequest request,
      @RequestPart(value = "attachments", required = false) List<MultipartFile> attachments)
      throws IOException {
    log.debug(
        "메시지 생성 요청: authorId = {}, channelId = {}, 첨부 수 = {}",
        request.authorId(),
        request.channelId(),
        attachments != null ? attachments.size() : 0);
    MessageDto created = messageService.create(request, toAttachmentRequests(attachments));
    log.info("메시지 생성 완료: messageId = {}", created.id());
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @RequestMapping(value = "/{messageId}", method = RequestMethod.PATCH)
  public ResponseEntity<MessageDto> update(
      @PathVariable UUID messageId, @Valid @RequestBody MessageUpdateRequest request) {
    log.debug("메시지 수정 요청: messageId = {}", messageId);
    MessageDto updated = messageService.update(messageId, request);
    log.info("메시지 수정 완료: messageId = {}", messageId);
    return ResponseEntity.ok(updated);
  }

  @RequestMapping(value = "/{messageId}", method = RequestMethod.DELETE)
  public ResponseEntity<Void> delete(@PathVariable UUID messageId) {
    log.debug("메시지 삭제 요청: messageId = {}", messageId);
    messageService.delete(messageId);
    log.info("메시지 삭제 완료: messageId = {}", messageId);
    return ResponseEntity.noContent().build();
  }

  @RequestMapping(method = RequestMethod.GET)
  public ResponseEntity<PageResponse<MessageDto>> findAllByChannelId(
      @RequestParam UUID channelId,
      @RequestParam(required = false) Instant cursor,
      @PageableDefault(size = 50, sort = "createdAt", direction = Direction.DESC)
          Pageable pageable) {
    return ResponseEntity.ok(messageService.findAllByChannelId(channelId, cursor, pageable));
  }

  private List<BinaryContentCreateRequest> toAttachmentRequests(List<MultipartFile> files)
      throws IOException {
    List<BinaryContentCreateRequest> requests = new ArrayList<>();
    if (files == null) {
      return requests;
    }
    for (MultipartFile file : files) {
      if (!file.isEmpty()) {
        requests.add(
            new BinaryContentCreateRequest(
                file.getOriginalFilename(), file.getContentType(), file.getBytes()));
      }
    }
    return requests;
  }
}
