create table wallets (
    id varchar(36) primary key,
    customer_id varchar(255) not null unique,
    balance numeric(19, 2) not null,
    hold_balance numeric(19, 2) not null,
    status varchar(30) not null,
    user_type varchar(30) not null,
    version bigint,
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

create index idx_wallet_outbox_status_created_at on outbox_events(status, created_at);
