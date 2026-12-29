create table accounts (
    id uuid primary key,
    email varchar(254) not null unique,
    password_hash varchar(100) not null,
    created_at timestamptz not null default now()
);

create table subscriptions (
    account_id uuid primary key references accounts(id) on delete cascade,
    status varchar(24) not null check (status in ('DEMO','ACTIVE','PAYMENT_PENDING','PAST_DUE','CANCELLED','EXPIRED')),
    paid_until timestamptz,
    updated_at timestamptz not null default now(),
    check (status <> 'ACTIVE' or paid_until is not null)
);

create table websites (
    id uuid primary key,
    account_id uuid not null references accounts(id) on delete cascade,
    origin varchar(512) not null,
    created_at timestamptz not null default now(),
    unique(account_id, origin)
);

create table visitor_sessions (
    site_id uuid not null references websites(id) on delete cascade,
    session_id uuid not null,
    visitor_id uuid not null,
    started_at timestamptz not null,
    last_observed_at timestamptz not null,
    landing_page varchar(1024) not null,
    referrer varchar(512),
    source varchar(100) not null,
    medium varchar(100) not null,
    campaign varchar(128),
    primary key(site_id, session_id),
    check (last_observed_at >= started_at)
);
create index idx_sessions_site_started on visitor_sessions(site_id, started_at);
create index idx_sessions_site_visitor on visitor_sessions(site_id, visitor_id, started_at);
create index idx_sessions_retention on visitor_sessions(last_observed_at);

create table page_views (
    site_id uuid not null,
    session_id uuid not null,
    page_view_id uuid not null,
    path varchar(1024) not null,
    first_observed_at timestamptz not null,
    last_observed_at timestamptz not null,
    entered_at timestamptz,
    exited_at timestamptz,
    active_duration_ms bigint not null default 0 check (active_duration_ms >= 0),
    primary key(site_id, session_id, page_view_id),
    foreign key(site_id, session_id) references visitor_sessions(site_id, session_id) on delete cascade
);
create index idx_pages_site_observed on page_views(site_id, first_observed_at);

-- Idempotency ledger, not a copy of the full browser payload.
create table tracking_events (
    site_id uuid not null,
    event_id uuid not null,
    session_id uuid not null,
    received_at timestamptz not null default now(),
    primary key(site_id, event_id),
    foreign key(site_id, session_id) references visitor_sessions(site_id, session_id) on delete cascade
);
create index idx_events_session on tracking_events(site_id, session_id);
