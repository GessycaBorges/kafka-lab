create table transferencia (
    id              uuid primary key,
    idempotency_key varchar(100) not null unique,
    conta_origem    varchar(40)  not null,
    conta_destino   varchar(40)  not null,
    valor           numeric(19,2) not null,
    criada_em       timestamptz  not null default now()
);

create table outbox_event (
    id           uuid primary key,
    aggregate_id varchar(40) not null,
    tipo         varchar(60) not null,
    payload      text        not null,
    criado_em    timestamptz not null default now(),
    publicado_em timestamptz
);
create index idx_outbox_pendentes on outbox_event (criado_em) where publicado_em is null;

create table processed_event (
    event_id      uuid primary key,
    processado_em timestamptz not null default now()
);

create table extrato_entry (
    id        bigserial primary key,
    event_id  uuid          not null,
    conta     varchar(40)   not null,
    tipo      varchar(10)   not null,
    valor     numeric(19,2) not null,
    criado_em timestamptz   not null default now()
);
create index idx_extrato_conta on extrato_entry (conta, id);
