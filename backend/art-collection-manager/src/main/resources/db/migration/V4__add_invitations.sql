-- Invitations for adding users to an organization
create table invitation (
    id              uuid         not null primary key,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null,
    token_hash      varchar(255) not null unique,
    email           varchar(255) not null,
    organization_id uuid         not null references organization (id) on delete cascade,
    role            varchar(255) not null check (role = any(array['ADMIN', 'EMPLOYEE'])),
    expires_at      timestamptz  not null,
    used            boolean      not null default false
);

create index invitation_email_idx on invitation (email);
create index invitation_org_idx   on invitation (organization_id);
