package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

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
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

  @Mock private ChannelRepository channelRepository;
  @Mock private ReadStatusRepository readStatusRepository;
  @Mock private MessageRepository messageRepository;
  @Mock private UserRepository userRepository;
  @Mock private ChannelMapper channelMapper;

  @InjectMocks private BasicChannelService basicChannelService;

  @Test
  @DisplayName("공개 채널 생성 성공")
  void createPublic_success() {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("channel1", "description1");
    ChannelDto expected =
        new ChannelDto(
            UUID.randomUUID(), "channel1", "description1", ChannelType.PUBLIC, null, List.of());

    given(channelRepository.save(any(Channel.class))).willAnswer(inv -> inv.getArgument(0));
    given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

    // when
    ChannelDto result = basicChannelService.createPublic(request);

    // then
    assertThat(result).isEqualTo(expected);
    then(channelRepository).should().save(any(Channel.class));
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 저장 중 예외 발생 시 변환하지 않음")
  void createPublic_fail_saveError() {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("public", "공개방");

    given(channelRepository.save(any(Channel.class))).willThrow(new RuntimeException("DB 오류"));

    // when & then
    assertThatThrownBy(() -> basicChannelService.createPublic(request))
        .isInstanceOf(RuntimeException.class);
    then(channelMapper).should(never()).toDto(any());
  }

  @Test
  @DisplayName("비공개 채널 생성 성공 - 참여자 수만큼 ReadStatus 생성")
  void createPrivate_success() {
    // given
    UUID userId1 = UUID.randomUUID();
    UUID userId2 = UUID.randomUUID();
    PrivateChannelCreateRequest request =
        new PrivateChannelCreateRequest(List.of(userId1, userId2));
    ChannelDto expected =
        new ChannelDto(UUID.randomUUID(), null, null, ChannelType.PRIVATE, null, List.of());

    given(channelRepository.save(any(Channel.class))).willAnswer(inv -> inv.getArgument(0));
    given(userRepository.findById(userId1))
        .willReturn(Optional.of(new User("su1", "su1@email.com", "su1111", null)));
    given(userRepository.findById(userId2))
        .willReturn(Optional.of(new User("su2", "su2@email.com", "su2222", null)));
    given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

    // when
    ChannelDto result = basicChannelService.createPrivate(request);

    // then
    assertThat(result).isEqualTo(expected);
    then(readStatusRepository).should(times(2)).save(any(ReadStatus.class));
  }

  @Test
  @DisplayName("비공개 채널 생성 실패 - 존재하지 않는 참여자")
  void createPrivate_fail_userNotFound() {
    // given
    UUID userId = UUID.randomUUID();
    PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId));

    given(channelRepository.save(any(Channel.class))).willAnswer(inv -> inv.getArgument(0));

    // when & then
    assertThatThrownBy(() -> basicChannelService.createPrivate(request))
        .isInstanceOf(UserNotFoundException.class);
    then(readStatusRepository).should(never()).save(any());
  }

  @Test
  @DisplayName("공개 채널 수정 성공")
  void update_success() {
    // given
    UUID channelId = UUID.randomUUID();
    Channel channel = new Channel("public1", "공개방", ChannelType.PUBLIC);
    ChannelUpdateRequest request = new ChannelUpdateRequest("public2", null);
    ChannelDto expected =
        new ChannelDto(channelId, "public2", "공개방", ChannelType.PUBLIC, null, List.of());

    given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
    given(channelMapper.toDto(channel)).willReturn(expected);

    // when
    ChannelDto result = basicChannelService.update(channelId, request);

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(channel.getName()).isEqualTo("public2");
    assertThat(channel.getDescription()).isEqualTo("공개방");
  }

  @Test
  @DisplayName("채널 수정 실패 - 비공개 채널 수정 불가")
  void update_fail_privateChannel() {
    // given
    UUID channelId = UUID.randomUUID();
    Channel channel = new Channel(null, null, ChannelType.PRIVATE);
    ChannelUpdateRequest request = new ChannelUpdateRequest("private1", null);

    given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

    // when & then
    assertThatThrownBy(() -> basicChannelService.update(channelId, request))
        .isInstanceOf(PrivateChannelUpdateException.class);
    assertThat(channel.getName()).isNull();
  }

  @Test
  @DisplayName("채널 삭제 성공")
  void delete_success() {
    // given
    UUID channelId = UUID.randomUUID();

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(new Channel("public", "잡답방", ChannelType.PUBLIC)));

    // when
    basicChannelService.delete(channelId);

    // then
    then(messageRepository).should().deleteByChannelId(channelId);
    then(channelRepository).should().deleteById(channelId);
  }

  @Test
  @DisplayName("채널 삭제 실패 - 존재하지 않는 채널")
  void delete_channelNotFound() {
    // given
    UUID channelId = UUID.randomUUID();

    given(channelRepository.findById(channelId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> basicChannelService.delete(channelId))
        .isInstanceOf(ChannelNotFoundException.class);
    then(messageRepository).should(never()).deleteByChannelId(any());
    then(channelRepository).should(never()).deleteById(any());
  }

  @Test
  @DisplayName("사용자 채널 조회 성공")
  void findAllByUserId_success() {
    // given
    UUID userId = UUID.randomUUID();
    User user = new User("su1", "su1@email.com", "su1111", null);
    Channel publicChannel = channelWithId(new Channel("public", "잡답방", ChannelType.PUBLIC));
    Channel privateChannel1 = channelWithId(new Channel(null, null, ChannelType.PRIVATE));
    Channel privateChannel2 = channelWithId(new Channel(null, null, ChannelType.PRIVATE));

    given(readStatusRepository.findAllByUserId(userId))
        .willReturn(List.of(new ReadStatus(user, privateChannel1, Instant.now())));
    given(channelRepository.findAll())
        .willReturn(List.of(publicChannel, privateChannel1, privateChannel2));
    given(channelMapper.toDto(any(Channel.class))).willAnswer(inv -> toDto(inv.getArgument(0)));

    // when
    List<ChannelDto> result = basicChannelService.findAllByUserId(userId);

    // then
    assertThat(result)
        // 각 dto에서 id만 뽑는
        .extracting(ChannelDto::id)
        // 해당 id가 있는지 확인
        .containsExactlyInAnyOrder(publicChannel.getId(), privateChannel1.getId());
  }

  @Test
  @DisplayName("사용자 채널 조회 실패 - ReadStatus 조회 중 예외 발생 시 채널 조회하지 않음.")
  void findAllByUserId_fail_readStatusError() {
    // given
    UUID userId = UUID.randomUUID();

    given(readStatusRepository.findAllByUserId(userId)).willThrow(new RuntimeException("DB 오류"));

    // when & then
    assertThatThrownBy(() -> basicChannelService.findAllByUserId(userId))
        .isInstanceOf(RuntimeException.class);
    then(channelRepository).should(never()).findAll();
  }

  private Channel channelWithId(Channel channel) {
    ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
    return channel;
  }

  private ChannelDto toDto(Channel channel) {
    return new ChannelDto(
        channel.getId(),
        channel.getName(),
        channel.getDescription(),
        channel.getType(),
        null,
        List.of());
  }
}
