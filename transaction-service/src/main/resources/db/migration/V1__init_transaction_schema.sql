create table transactions (
    id varchar(36) primary key,
    sender_wallet_id varchar(36) not null,
    receiver_wallet_id varchar(36) not null,
    amount numeric(19, 2) not null,
    requested_by varchar(255) not null,
    idempotency_key varchar(255) not null unique,
    status varchar(30) not null,
    failure_reason varchar(500),
    created_at timestamp,
    updated_at timestamp
);

create table outbox_events (
    id varchar(36) primary key,
    topic varchar(255) not null,
    aggregate_id varchar(255) not null,
    event_type varchar(255) not null,
    payload text not null,
    status varchar(30) not null,
    created_at timestamp,
    published_at timestamp
);

create index idx_transaction_outbox_status_created_at on outbox_events(status, created_at);
