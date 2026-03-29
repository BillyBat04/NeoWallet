create table customers (
    id varchar(36) primary key,
    keycloak_id varchar(255) not null unique,
    full_name varchar(255) not null,
    email varchar(255) not null unique,
    phone_number varchar(50) not null unique,
    national_id varchar(50),
    date_of_birth varchar(50),
    address varchar(500),
    kyc_status varchar(30) not null,
    status varchar(30) not null,
    created_at timestamp,
    updated_at timestamp
);
