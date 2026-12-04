package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.service.ChannelService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/channels")
public class ChannelController {

  private final ChannelService channelService;

  @RequestMapping(value = "/public", method = RequestMethod.POST)
  public ResponseEntity<ChannelDto> createPublic(
      @Valid @RequestBody PublicChannelCreateRequest request) {
    log.debug("공개 채널 생성 요청: name = {}", request.name());
    ChannelDto created = channelService.createPublic(request);
    log.info("공개 채널 생성 완료: channelId = {}", created.id());
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @RequestMapping(value = "/private", method = RequestMethod.POST)
  public ResponseEntity<ChannelDto> createPrivate(
      @Valid @RequestBody PrivateChannelCreateRequest request) {
    log.debug("비공개 채널 생성 요청: 참여자 수 = {}", request.participantIds().size());
    ChannelDto created = channelService.createPrivate(request);
    log.info("비공개 채널 생성 완료: channelId = {}", created.id());
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @RequestMapping(value = "/{channelId}", method = RequestMethod.PATCH)
  public ResponseEntity<ChannelDto> update(
      @PathVariable UUID channelId, @Valid @RequestBody ChannelUpdateRequest request) {
    log.debug("채널 수정 요청: channelId = {}", channelId);
    ChannelDto updated = channelService.update(channelId, request);
    log.info("채널 수정 완료: channelId = {}", channelId);
    return ResponseEntity.ok(updated);
  }

  @RequestMapping(value = "/{channelId}", method = RequestMethod.DELETE)
  public ResponseEntity<Void> delete(@PathVariable UUID channelId) {
    log.debug("채널 삭제 요청: channelId = {}", channelId);
    channelService.delete(channelId);
    log.info("채널 삭제 완료: channelId = {}", channelId);
    return ResponseEntity.noContent().build();
  }

  @RequestMapping(method = RequestMethod.GET)
  public ResponseEntity<List<ChannelDto>> findAllByUserId(@RequestParam UUID userId) {
    return ResponseEntity.ok(channelService.findAllByUserId(userId));
  }
}
