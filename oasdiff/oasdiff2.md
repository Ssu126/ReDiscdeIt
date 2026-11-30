# API 변경 내역: v0 → 1.2

## API 변경 사항

### POST /api/auth/login

- API 태그 `Auth` 추가
- API 태그 `auth-controller` 제거
- 실패 응답 `400` 추가
- 실패 응답 `404` 추가

### GET /api/binaryContents

- API 태그 `BinaryContent` 추가
- API 태그 `binary-content-controller` 제거

### GET /api/binaryContents/{binaryContentId}

- API 태그 `BinaryContent` 추가
- API 태그 `binary-content-controller` 제거
- 실패 응답 `404` 추가

### GET /api/binaryContents/{binaryContentId}/download

- ⚠️ `200` 응답 본문의 타입/형식이 `object`에서 `string/binary`로 변경
- API 태그 `BinaryContent` 추가
- API 태그 `binary-content-controller` 제거

### GET /api/channels

- API operation id `findAllByUserId_1`이 제거되고 `findAll_1`로 대체
- API 태그 `Channel` 추가
- API 태그 `channel-controller` 제거

### POST /api/channels/private

- ⚠️ 성공 응답 `200` 제거
- API operation id `createPrivate`가 제거되고 `create_4`로 대체
- API 태그 `Channel` 추가
- API 태그 `channel-controller` 제거
- 성공 응답 `201` 추가

### POST /api/channels/public

- ⚠️ 성공 응답 `200` 제거
- API operation id `createPublic`이 제거되고 `create_3`으로 대체
- API 태그 `Channel` 추가
- API 태그 `channel-controller` 제거
- 성공 응답 `201` 추가

### DELETE /api/channels/{channelId}

- ⚠️ 성공 응답 `200` 제거
- API 태그 `Channel` 추가
- API 태그 `channel-controller` 제거
- 실패 응답 `404` 추가
- 성공 응답 `204` 추가

### PATCH /api/channels/{channelId}

- API 태그 `Channel` 추가
- API 태그 `channel-controller` 제거
- 실패 응답 `400` 추가
- 실패 응답 `404` 추가

### GET /api/messages

- API 태그 `Message` 추가
- API 태그 `message-controller` 제거
- 선택 쿼리 파라미터 `cursor` 추가
- `200` 응답에 선택 속성 `nextCursor` 추가
- `200` 응답에서 선택 속성 `content/items/attachments` 제거
- `200` 응답에서 선택 속성 `content/items/author` 제거
- `200` 응답에서 선택 속성 `content/items/channelId` 제거
- `200` 응답에서 선택 속성 `content/items/content` 제거
- `200` 응답에서 선택 속성 `content/items/createdAt` 제거
- `200` 응답에서 선택 속성 `content/items/id` 제거
- `200` 응답에서 선택 속성 `content/items/updatedAt` 제거
- `200` 응답에서 선택 속성 `number` 제거

### POST /api/messages

- ⚠️ 성공 응답 `200` 제거
- API 태그 `Message` 추가
- API 태그 `message-controller` 제거
- 실패 응답 `404` 추가
- 성공 응답 `201` 추가

### DELETE /api/messages/{messageId}

- ⚠️ 성공 응답 `200` 제거
- API 태그 `Message` 추가
- API 태그 `message-controller` 제거
- 실패 응답 `404` 추가
- 성공 응답 `204` 추가

### PATCH /api/messages/{messageId}

- API 태그 `Message` 추가
- API 태그 `message-controller` 제거
- 실패 응답 `404` 추가

### GET /api/readStatuses

- API 태그 `ReadStatus` 추가
- API 태그 `read-status-controller` 제거

### POST /api/readStatuses

- ⚠️ 성공 응답 `200` 제거
- API 태그 `ReadStatus` 추가
- API 태그 `read-status-controller` 제거
- 실패 응답 `400` 추가
- 실패 응답 `404` 추가
- 성공 응답 `201` 추가

### PATCH /api/readStatuses/{readStatusId}

- API 태그 `ReadStatus` 추가
- API 태그 `read-status-controller` 제거
- 실패 응답 `404` 추가

### GET /api/users

- API 태그 `User` 추가
- API 태그 `user-controller` 제거

### POST /api/users

- ⚠️ 성공 응답 `200` 제거
- API 태그 `User` 추가
- API 태그 `user-controller` 제거
- 실패 응답 `400` 추가
- 성공 응답 `201` 추가

### DELETE /api/users/{userId}

- ⚠️ 성공 응답 `200` 제거
- API 태그 `User` 추가
- API 태그 `user-controller` 제거
- 실패 응답 `404` 추가
- 성공 응답 `204` 추가

### PATCH /api/users/{userId}

- API 태그 `User` 추가
- API 태그 `user-controller` 제거
- 실패 응답 `400` 추가
- 실패 응답 `404` 추가

### PATCH /api/users/{userId}/userStatus

- API operation id `updateUserStatus`가 제거되고 `updateUserStatusByUserId`로 대체
- API 태그 `User` 추가
- API 태그 `user-controller` 제거
- 실패 응답 `404` 추가

## 컴포넌트 (스키마)

- 스키마 `ChannelUpdateRequest` 제거
- 스키마 `PageResponseMessageDto` 제거

## 정보

- API 버전이 `v0`에서 `1.2`로 변경