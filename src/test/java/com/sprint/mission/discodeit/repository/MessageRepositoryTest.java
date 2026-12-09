package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class MessageRepositoryTest {

  @Autowired private MessageRepository messageRepository;
  @Autowired private TestEntityManager em;

  private User author;
  private Channel channel;
  private final Pageable pageable = PageRequest.of(0, 2, Sort.by(Direction.DESC, "createdAt"));

  private static final Instant T1 = Instant.parse("2026-01-01T00:00:00Z");
  private static final Instant T2 = Instant.parse("2026-01-02T00:00:00Z");
  private static final Instant T3 = Instant.parse("2026-01-03T00:00:00Z");

  @BeforeEach
  void setUp() {
    author = em.persist(new User("su1", "su1@email.com", "su1111", null));
    channel = em.persist(new Channel("public", "잡담방", ChannelType.PUBLIC));
  }

  @Test
  @DisplayName("채널 마지막 메시지 조회 성공 - 가장 최근 메시지 반환")
  void findTopByChannelIdOrderByCreatedAtDesc_success() {
    // given
    saveMessage("hello1", channel, T1);
    saveMessage("hello2", channel, T2);
    em.clear();

    // when
    Optional<Message> result =
        messageRepository.findTopByChannelIdOrderByCreatedAtDesc(channel.getId());

    // then
    assertThat(result).isPresent();
    assertThat(result.get().getContent()).isEqualTo("hello2");
  }

  @Test
  @DisplayName("채널 마지막 메시지 조회 실패 - 메시지가 없으면 빈 결과")
  void findTopByChannelIdOrderByCreatedAtDesc_fail_noMessage() {
    // when
    Optional<Message> result =
        messageRepository.findTopByChannelIdOrderByCreatedAtDesc(channel.getId());

    // then
    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("채널 메시지 첫 페이지 조회 성공 - 최신순 정렬, 다음 페이지 존재")
  void findAllByChannelId_success() {
    // given
    saveMessage("hello1", channel, T1);
    saveMessage("hello2", channel, T2);
    saveMessage("hello3", channel, T3);
    em.clear();

    // when
    Slice<Message> result = messageRepository.findAllByChannelId(channel.getId(), pageable);

    // then
    assertThat(result.getContent())
        .extracting(Message::getContent)
        .containsExactly("hello3", "hello2");
    assertThat(result.hasNext()).isTrue();

    assertThat(Hibernate.isInitialized(result.getContent().get(0).getAuthor())).isTrue();
  }

  @Test
  @DisplayName("채널 메시지 첫 페이지 조회 실패 - 다른 채널의 메시지는 조회되지 않음")
  void findAllByChannelId_fail_otherChannel() {
    // given
    Channel otherChannel = em.persist(new Channel("other", null, ChannelType.PUBLIC));
    saveMessage("hello1", otherChannel, T1);
    em.clear();

    // when
    Slice<Message> result = messageRepository.findAllByChannelId(channel.getId(), pageable);

    // then
    assertThat(result.getContent()).isEmpty();
    assertThat(result.hasNext()).isFalse();
  }

  @Test
  @DisplayName("커서 이전 메시지 조회 성공 - 커서보다 오래된 메시지만 조회")
  void findAllByChannelIdAndCreatedAtLessThan_success() {
    // given
    saveMessage("hello1", channel, T1);
    saveMessage("hello2", channel, T2);
    saveMessage("hello3", channel, T3);
    em.clear();

    // when
    Slice<Message> result =
        messageRepository.findAllByChannelIdAndCreatedAtLessThan(channel.getId(), T3, pageable);

    // then
    assertThat(result.getContent())
        .extracting(Message::getContent)
        .containsExactly("hello2", "hello1");
    assertThat(result.hasNext()).isFalse();
  }

  @Test
  @DisplayName("커서 이전 메시지 조회 실패 - 커서보다 오래된 메시지가 없으면 빈 결과")
  void findAllByChannelIdAndCreatedAtLessThan_fail_noOlderMessage() {
    // given
    saveMessage("hello1", channel, T1);
    em.clear();

    // when
    Slice<Message> result =
        messageRepository.findAllByChannelIdAndCreatedAtLessThan(channel.getId(), T1, pageable);

    // then
    assertThat(result.getContent()).isEmpty();
    assertThat(result.hasNext()).isFalse();
  }

  @Test
  @DisplayName("채널 메시지 일괄 삭제 성공 - 해당 채널 메시지만 삭제")
  void deleteByChannelId_success() {
    // given
    Channel otherChannel = em.persist(new Channel("other", null, ChannelType.PUBLIC));
    saveMessage("hello1", channel, T1);
    saveMessage("hello2", channel, T2);
    saveMessage("other", otherChannel, T3);
    em.clear();

    // when
    messageRepository.deleteByChannelId(channel.getId());
    em.flush();
    em.clear();

    // then
    assertThat(messageRepository.findAll())
        .extracting(Message::getContent)
        .containsExactly("other");
  }

  @Test
  @DisplayName("채널 메시지 일괄 삭제 실패 - 존재하지 않는 채널 id")
  void deleteByChannelId_fail_otherChannelId() {
    // given
    saveMessage("hello1", channel, T1);
    em.clear();

    // when
    messageRepository.deleteByChannelId(UUID.randomUUID());
    em.flush();
    em.clear();

    // then
    assertThat(messageRepository.findAll()).hasSize(1);
  }

  private void saveMessage(String content, Channel channel, Instant createdAt) {
    Message message = em.persistAndFlush(new Message(content, author, channel, List.of()));
    em.getEntityManager()
        .createNativeQuery("UPDATE messages SET created_at = ?1 WHERE id = ?2")
        .setParameter(1, createdAt)
        .setParameter(2, message.getId())
        .executeUpdate();
  }
}
