package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicChannelService implements ChannelService {

  private final ChannelRepository channelRepository;
  private final ReadStatusRepository readStatusRepository;
  private final MessageRepository messageRepository;
  private final UserRepository userRepository;
  private final ChannelMapper channelMapper;

  @Override
  @Transactional
  public ChannelDto createPublic(PublicChannelCreateRequest request) {
    Channel channel =
        channelRepository.save(
            new Channel(request.name(), request.description(), ChannelType.PUBLIC));

    log.debug("공개 채널 저장: channelId = {}", channel.getId());
    return channelMapper.toDto(channel);
  }

  @Override
  @Transactional
  public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
    Channel channel = channelRepository.save(new Channel(null, null, ChannelType.PRIVATE));

    request
        .participantIds()
        .forEach(
            userId ->
                readStatusRepository.save(
                    new ReadStatus(findUserOrThrow(userId), channel, channel.getCreatedAt())));

    log.debug(
        "비공개 채널 저장: channelId = {}, 참여자 수 = {}", channel.getId(), request.participantIds().size());
    return channelMapper.toDto(channel);
  }

  @Override
  public ChannelDto find(UUID id) {
    Channel channel = findChannelOrThrow(id);

    return channelMapper.toDto(channel);
  }

  @Override
  public List<ChannelDto> findAllByUserId(UUID userId) {
    List<UUID> joinedChannelIds =
        readStatusRepository.findAllByUserId(userId).stream()
            .map(readStatus -> readStatus.getChannel().getId())
            .toList();
    return channelRepository.findAll().stream()
        .filter(
            channel ->
                channel.getType() == ChannelType.PUBLIC
                    || joinedChannelIds.contains(channel.getId()))
        .map(channelMapper::toDto)
        .toList();
  }

  @Override
  @Transactional
  public ChannelDto update(UUID id, ChannelUpdateRequest request) {
    Channel channel = findChannelOrThrow(id);

    if (channel.getType() == ChannelType.PRIVATE) {
      throw new PrivateChannelUpdateException(id);
    }

    channel.update(request.newName(), request.newDescription());

    log.debug(
        "채널 정보 변경: channelId = {}, 이름 변경 = {}, 설명 변경 = {}",
        id,
        request.newName() != null,
        request.newDescription() != null);
    return channelMapper.toDto(channel);
  }

  @Override
  @Transactional
  public void delete(UUID id) {
    findChannelOrThrow(id);

    log.debug("채널 삭제 처리: channelId = {}", id);
    messageRepository.deleteByChannelId(id);
    channelRepository.deleteById(id);
  }

  private User findUserOrThrow(UUID id) {
    return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
  }

  private Channel findChannelOrThrow(UUID id) {
    return channelRepository.findById(id).orElseThrow(() -> new ChannelNotFoundException(id));
  }
}
