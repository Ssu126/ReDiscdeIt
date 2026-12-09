create table binary_contents
(
    id           uuid primary key,
    created_at   timestamp with time zone not null,
    file_name    varchar(255)             not null,
    size         bigint                   not null,
    content_type varchar(100)             not null
);

create table users
(
    id         uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone,
    username   varchar(50) unique       not null,
    email      varchar(100) unique      not null,
    password   varchar(60)              not null,
    profile_id uuid unique              references binary_contents (id) on delete set null
);

create table user_statuses
(
    id             uuid primary key,
    created_at     timestamp with time zone not null,
    updated_at     timestamp with time zone,
    user_id        uuid unique              not null references users (id) on delete cascade,
    last_active_at timestamp with time zone not null
);

create table channels
(
    id          uuid primary key,
    created_at  timestamp with time zone not null,
    updated_at  timestamp with time zone,
    name        varchar(100),
    description varchar(500),
    type        varchar(10)              not null check ( type in ('PUBLIC', 'PRIVATE'))
);

create table messages
(
    id         uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone,
    content    text,
    channel_id uuid                     not null references channels (id) on delete cascade,
    author_id  uuid                     references users (id) on delete set null
);

create table read_statuses
(
    id           uuid primary key,
    created_at   timestamp with time zone not null,
    updated_at   timestamp with time zone,
    user_id      uuid                     not null references users (id) on delete cascade,
    channel_id   uuid                     not null references channels (id) on delete cascade,
    last_read_at timestamp with time zone not null,
    unique (user_id, channel_id)
);

create table message_attachments
(
    message_id    uuid not null references messages (id) on delete cascade,
    attachment_id uuid not null references binary_contents (id) on delete cascade
);