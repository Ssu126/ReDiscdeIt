package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicBinaryContentServiceTest {

  @Mock private BinaryContentRepository binaryContentRepository;
  @Mock private BinaryContentStorage binaryContentStorage;
  @Mock private BinaryContentMapper binaryContentMapper;

  @InjectMocks private BasicBinaryContentService binaryContentService;

  @Test
  @DisplayName("파일 생성 성공 - DB 저장 후 저장소에 파일 저장")
  void create_success() {
    // given
    byte[] bytes = "file".getBytes();
    BinaryContentCreateRequest request =
        new BinaryContentCreateRequest("a.png", "image/png", bytes);
    BinaryContentDto expected = new BinaryContentDto(UUID.randomUUID(), "a.png", "image/png", 4L);

    given(binaryContentRepository.save(any(BinaryContent.class)))
        .willAnswer(inv -> inv.getArgument(0));
    given(binaryContentMapper.toDto(any(BinaryContent.class))).willReturn(expected);

    // when
    BinaryContentDto result = binaryContentService.create(request);

    // then
    assertThat(result).isEqualTo(expected);
    then(binaryContentStorage).should().put(any(), eq(bytes));
  }

  @Test
  @DisplayName("파일 생성 실패 - 저장소에 파일 저장 중 오류")
  void create_fail_storageError() {
    // given
    BinaryContentCreateRequest request =
        new BinaryContentCreateRequest("a.png", "image/png", "file".getBytes());

    given(binaryContentRepository.save(any(BinaryContent.class)))
        .willAnswer(inv -> inv.getArgument(0));
    given(binaryContentStorage.put(any(), any()))
        .willThrow(new UncheckedIOException(new IOException("디스크 오류")));

    // when & then
    assertThatThrownBy(() -> binaryContentService.create(request))
        .isInstanceOf(UncheckedIOException.class);
    then(binaryContentMapper).should(never()).toDto(any());
  }

  @Test
  @DisplayName("파일 삭제 성공")
  void delete_success() {
    // given
    UUID id = UUID.randomUUID();

    given(binaryContentRepository.findById(id))
        .willReturn(Optional.of(new BinaryContent("a.png", "image/png", 4L)));

    // when
    binaryContentService.delete(id);

    // then
    then(binaryContentRepository).should().deleteById(id);
  }

  @Test
  @DisplayName("파일 삭제 실패 - 존재하지 않는 파일")
  void delete_fail_notFound() {
    // given
    UUID id = UUID.randomUUID();

    given(binaryContentRepository.findById(id)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> binaryContentService.delete(id))
        .isInstanceOf(BinaryContentNotFoundException.class);
    then(binaryContentRepository).should(never()).deleteById(id);
  }
}
