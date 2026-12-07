package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class ChannelRepositoryTest {

  @Autowired private ChannelRepository channelRepository;
  @Autowired private TestEntityManager em;

  @Test
  @DisplayName("채널 저장 성공 - id의 생성 시간이 자동으로 채워짐.")
  void save_success() {
    // given
    Channel channel = new Channel("public", "잡담방", ChannelType.PUBLIC);

    // when
    Channel saved = channelRepository.saveAndFlush(channel);
    em.clear();

    // then
    Channel found = em.find(Channel.class, saved.getId());
    assertThat(found).isNotNull();
    assertThat(found.getName()).isEqualTo("public");
    assertThat(found.getDescription()).isEqualTo("잡담방");
    assertThat(found.getType()).isEqualTo(ChannelType.PUBLIC);
    assertThat(found.getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName("채널 저장 실패 - 채널 타입이 없으면 예외 발생")
  void save_fail_nullType() {
    // given
    Channel channel = new Channel("public", "잡담방", null);

    // when & then
    assertThatThrownBy(() -> channelRepository.saveAndFlush(channel))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("채널 조회 성공")
  void findById_success() {
    // given
    Channel channel = em.persistFlushFind(new Channel("public", "잡담방", ChannelType.PUBLIC));
    em.clear();

    // when
    Optional<Channel> result = channelRepository.findById(channel.getId());

    // then
    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("public");
  }

  @Test
  @DisplayName("채널 조회 실패 - 존재하지 않는 id")
  void findById_fail_notFound() {
    // when
    Optional<Channel> result = channelRepository.findById(UUID.randomUUID());

    // then
    assertThat(result).isEmpty();
  }
}
