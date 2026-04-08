create table counterparty
(
    id              uuid primary key,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    organization_id uuid         not null references organization,
    name            varchar(255) not null,
    type            varchar(50)  not null, -- PERSON | ORGANIZATION
    email           varchar(255),
    phone           varchar(100),
    note            text
);

create index counterparty_organization_idx on counterparty (organization_id);
create index counterparty_name_trgm_idx on counterparty using gin (f_unaccent(lower(name)) gin_trgm_ops);

create table loan
(
    id                 uuid primary key,
    created_at         timestamptz not null,
    updated_at         timestamptz not null,
    organization_id    uuid        not null references organization,
    counterparty_id    uuid        not null references counterparty,
    loan_type          varchar(50) not null, -- OUTGOING | INCOMING
    loaned_at          date        not null,
    expected_return_at date,
    returned_at        date,
    purpose            text,
    notes              text
);

create index loan_organization_idx on loan (organization_id);
create index loan_counterparty_idx on loan (counterparty_id);

create table loan_item
(
    id          uuid primary key,
    created_at  timestamptz not null,
    updated_at  timestamptz not null,
    loan_id     uuid        not null references loan on delete cascade,
    item_id     uuid        not null references item on delete restrict,
    returned_at date,
    notes       text
);

create index loan_item_loan_idx on loan_item (loan_id);
create index loan_item_item_idx on loan_item (item_id);
