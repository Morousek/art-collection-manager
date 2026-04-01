-- ── creator ──────────────────────────────────────────────────────────────────
create table creator
(
    id              uuid         not null primary key,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    organization_id uuid         not null references organization,

    type            varchar(255) not null, -- INDIVIDUAL / ORGANIZATION
    first_name      varchar(255),
    last_name       varchar(255),
    name            varchar(255) not null,

    year_from       integer,
    year_to         integer,

    country         varchar(255),
    note            text
);

create index creator_organization_idx on creator(organization_id);

-- GIN index for search (combined via bitmap scan with B-tree organization index)
create index creator_name_trgm_idx    on creator using gin(f_unaccent(lower(name)) gin_trgm_ops);

-- ── item_creator ─────────────────────────────────────────────────────────────
create table item_creator
(
    item_id    uuid         not null references item on delete cascade,
    creator_id uuid         not null references creator on delete cascade,
    role       varchar(255),
    created_at timestamptz  not null,
    updated_at timestamptz not null,

    primary key (item_id, creator_id)
);

create index item_creator_creator_idx on item_creator(creator_id);
