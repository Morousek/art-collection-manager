-- ── Extensions ────────────────────────────────────────────────────────────────
create extension if not exists unaccent;
create extension if not exists pg_trgm;

-- IMMUTABLE wrapper for unaccent() — required for use in index expressions.
-- unaccent() is only STABLE because it depends on a dictionary and search_path.
-- Schema-qualifying both the function and the dictionary makes the result truly
-- deterministic, allowing us to declare it IMMUTABLE safely.
-- Reference: https://stackoverflow.com/a/11007216
create or replace function public.f_unaccent(text)
    returns text
    language sql immutable parallel safe strict
as
$func$
select public.unaccent('public.unaccent', $1)
$func$;

-- ── app_user ──────────────────────────────────────────────────────────────────
create table app_user
(
    id             uuid        not null primary key,
    created_at     timestamptz not null,
    updated_at     timestamptz not null,
    email          varchar(255) not null constraint uq_app_user_email unique,
    email_verified boolean      not null,
    first_name     varchar(255) not null,
    last_name      varchar(255) not null,
    password_hash  varchar(255) not null
);

-- ── organization ──────────────────────────────────────────────────────────────
create table organization
(
    id         uuid        not null primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    name       varchar(255) not null,
    type       varchar(255) not null
        constraint chk_organization_type
            check (type = any (array ['INDIVIDUAL', 'ORGANIZATION']))
);

-- ── organization_member ───────────────────────────────────────────────────────
create table organization_member
(
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    role            varchar(255) not null
        constraint chk_organization_member_role
            check (role = any (array ['ADMIN', 'EMPLOYEE'])),
    organization_id uuid         not null references organization,
    user_id         uuid         not null references app_user,
    primary key (organization_id, user_id)
);

create index organization_member_user_idx on organization_member(user_id);

-- ── refresh_token ─────────────────────────────────────────────────────────────
create table refresh_token
(
    id         uuid        not null primary key,
    expires_at timestamptz not null,
    revoked    boolean      not null,
    token_hash varchar(255) not null constraint uq_refresh_token_hash unique,
    user_id    uuid         not null references app_user on delete cascade
);

-- ── verification_token ────────────────────────────────────────────────────────
create table verification_token
(
    id         uuid        not null primary key,
    expires_at timestamptz not null,
    token_hash varchar(255) not null constraint uq_verification_token_hash unique,
    type       varchar(255) not null
        constraint chk_verification_token_type
            check (type = any (array ['EMAIL_VERIFICATION', 'PASSWORD_RESET'])),
    used       boolean      not null,
    user_id    uuid         not null references app_user on delete cascade
);

-- ── collection ────────────────────────────────────────────────────────────────
create table collection
(
    id                 uuid        not null primary key,
    created_at         timestamptz not null,
    updated_at         timestamptz not null,
    description        text,
    name               varchar(255) not null,
    organization_id    uuid         not null references organization,
    root_collection_id uuid,
    type               varchar(255) not null
        constraint chk_collection_type
            check (type = any (array ['ARTWORK', 'NUMISMATICS', 'PHILATELY', 'MINERALS', 'OTHER'])),
    parent_id          uuid references collection
);

create index collection_organization_parent_idx on collection(organization_id, parent_id);
create index collection_root_idx               on collection(root_collection_id);

-- ── collection_attribute ──────────────────────────────────────────────────────
create table collection_attribute
(
    id            uuid        not null primary key,
    created_at    timestamptz not null,
    updated_at    timestamptz not null,
    data_type     varchar(255) not null
        constraint chk_collection_attribute_data_type
            check (data_type = any (array ['TEXT', 'NUMBER', 'DATE', 'SELECT', 'BOOLEAN'])),
    key           varchar(255) not null,
    name          varchar(255) not null,
    position      integer      not null,
    required      boolean      not null,
    section       varchar(255) not null
        constraint chk_collection_attribute_section
            check (section = any (array ['GENERAL', 'PARAMETERS', 'CONDITION', 'OTHER'])),
    system        boolean      not null,
    collection_id uuid         not null references collection,
    constraint uq_collection_attribute_collection_key unique (collection_id, key)
);

-- ── collection_attribute_option ───────────────────────────────────────────────
create table collection_attribute_option
(
    id           uuid         not null primary key,
    label        varchar(255) not null,
    position     integer      not null,
    value        varchar(255) not null,
    attribute_id uuid         not null references collection_attribute
);

-- ── item ──────────────────────────────────────────────────────────────────────
create table item
(
    id               uuid        not null primary key,
    created_at       timestamptz not null,
    updated_at       timestamptz not null,
    custom_values    jsonb        not null,
    inventory_number varchar(255),
    name             varchar(255) not null,
    organization_id  uuid         not null references organization,
    collection_id    uuid         not null references collection,
    constraint uq_item_organization_inventory_number unique (organization_id, inventory_number)
);

-- B-tree indexes for structured queries
create index item_organization_idx            on item(organization_id);
create index item_organization_collection_idx on item(organization_id, collection_id);

-- GIN indexes for search (combined via bitmap scan with B-tree organization index)
create index item_name_trgm_idx             on item using gin(f_unaccent(lower(name)) gin_trgm_ops);
create index item_inventory_number_trgm_idx on item using gin(f_unaccent(lower(inventory_number)) gin_trgm_ops);
create index item_custom_values_gin_idx     on item using gin(custom_values);

-- ── item_photo ────────────────────────────────────────────────────────────────
create table item_photo
(
    id              uuid        not null primary key,
    created_at      timestamptz not null,
    updated_at      timestamptz not null,
    content_type    varchar(255) not null,
    item_id         uuid         not null references item on delete cascade,
    organization_id uuid         not null references organization,
    original_name   varchar(255) not null,
    position        integer      not null,
    size_bytes      bigint       not null,
    storage_key     varchar(255),
    variants        jsonb
);

create index item_photo_item_idx on item_photo(item_id);

-- ── item_group ────────────────────────────────────────────────────────────────
create table item_group
(
    id              uuid        not null primary key,
    created_at      timestamptz not null,
    updated_at      timestamptz not null,
    organization_id uuid         not null references organization,
    name            varchar(255) not null,
    description     text
);

create index item_group_organization_idx on item_group(organization_id);

-- ── item_group_member ─────────────────────────────────────────────────────────
create table item_group_member
(
    group_id   uuid        not null references item_group on delete cascade,
    item_id    uuid        not null references item on delete cascade,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    primary key (group_id, item_id)
);

create index item_group_member_item_idx on item_group_member(item_id);
