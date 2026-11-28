package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, UUID> {

  Optional<Message> findTopByChannelIdOrderByCreatedAtDesc(UUID channelId);

  @EntityGraph(attributePaths = {"author", "author.profile", "author.status"})
  Slice<Message> findAllByChannelId(UUID channelId, Pageable pageable);

  @EntityGraph(attributePaths = {"author", "author.profile", "author.status"})
  Slice<Message> findAllByChannelIdAndCreatedAtLessThan(
      UUID channelId, Instant createdAt, Pageable pageable);

  void deleteByChannelId(UUID channelId);
}
