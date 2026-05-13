-- Migrate item_photo: drop variants JSONB column (URLs are now generated on-the-fly via presigned URLs)
alter table item_photo drop column if exists variants;

-- Documents attached to items
create table item_document (
    id              uuid         not null primary key,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    organization_id uuid         not null references organization (id),
    item_id         uuid         not null references item (id) on delete cascade,
    title           varchar(255) not null,
    storage_key     varchar(255),
    file_name       varchar(255) not null,
    file_size       bigint       not null,
    mime_type       varchar(100) not null,
    note            text
);

create index item_document_item_idx         on item_document (item_id);
create index item_document_organization_idx on item_document (organization_id);
