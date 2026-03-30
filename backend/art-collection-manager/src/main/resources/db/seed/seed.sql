-- =============================================================================
-- Seed data for development
-- User: admin@test.cz / password: Test1234!
-- =============================================================================

-- ── Organization ──────────────────────────────────────────────────────────────
insert into organization (id, created_at, updated_at, name, type) values
    ('aaaaaaaa-0000-0000-0000-000000000001', now(), now(), 'Galerie moderního umění', 'ORGANIZATION');

-- ── User ──────────────────────────────────────────────────────────────────────
-- password: 123456789
-- To regenerate: new BCryptPasswordEncoder().encode("123456789")
insert into app_user (id, created_at, updated_at, email, email_verified, first_name, last_name, password_hash) values
    ('aaaaaaaa-0000-0000-0000-000000000002', now(), now(), 'bohm.marian71@gmail.com', true, 'Admin', 'Správce',
     '$2a$10$Nv4xaGIC8Js2ckUgwPScAul.WBMUa3SOlF0MsxOx3GTnGqwaWggQa');

insert into organization_member (created_at, updated_at, role, organization_id, user_id) values
    (now(), now(), 'ADMIN', 'aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000002');

-- ── Collections ───────────────────────────────────────────────────────────────
-- root_collection_id: self for roots, root's id for children
insert into collection (id, created_at, updated_at, name, description, type, organization_id, parent_id, root_collection_id) values
    -- Root: Obrazy
    ('cccccccc-0000-0000-0000-000000000001', now(), now(),
     'Obrazy', 'Sbírka malířských děl různých epoch a stylů.', 'ARTWORK',
     'aaaaaaaa-0000-0000-0000-000000000001', null, 'cccccccc-0000-0000-0000-000000000001'),
    -- Sub: Impresionismus
    ('cccccccc-0000-0000-0000-000000000002', now(), now(),
     'Impresionismus', 'Díla impresionistických malířů 19. století.', 'ARTWORK',
     'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    -- Sub: Moderna
    ('cccccccc-0000-0000-0000-000000000003', now(), now(),
     'Moderna', 'Moderní umění 20. a 21. století.', 'ARTWORK',
     'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    -- Root: Numismatika
    ('cccccccc-0000-0000-0000-000000000004', now(), now(),
     'Numismatika', 'Sbírka mincí, medailí a platidel.', 'NUMISMATICS',
     'aaaaaaaa-0000-0000-0000-000000000001', null, 'cccccccc-0000-0000-0000-000000000004');

-- ── Items — Impresionismus (10) ───────────────────────────────────────────────
insert into item (id, created_at, updated_at, name, inventory_number, custom_values, organization_id, collection_id) values
    ('11111111-0000-0000-0000-000000000001', now(), now(), 'Západ slunce nad řekou',   'INV-2024-001', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000002', now(), now(), 'Zahrada v létě',           'INV-2024-002', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000003', now(), now(), 'Pařížský bulvár',          'INV-2024-003', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000004', now(), now(), 'Ranní mlha',               'INV-2024-004', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000005', now(), now(), 'Děti na louce',            'INV-2024-005', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000006', now(), now(), 'Přístav za soumraku',      'INV-2024-006', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000007', now(), now(), 'Pole vlčích máků',         'INV-2024-007', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000008', now(), now(), 'Tančírna',                 'INV-2024-008', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000009', now(), now(), 'Koupačky',                 'INV-2024-009', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002'),
    ('11111111-0000-0000-0000-000000000010', now(), now(), 'Most přes Seinu',          'INV-2024-010', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000002');

-- ── Items — Moderna (8) ───────────────────────────────────────────────────────
insert into item (id, created_at, updated_at, name, inventory_number, custom_values, organization_id, collection_id) values
    ('11111111-0000-0000-0000-000000000011', now(), now(), 'Kompozice č. 1',           'INV-2024-011', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000012', now(), now(), 'Červený čtverec',          'INV-2024-012', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000013', now(), now(), 'Abstrakce v modrém',       'INV-2024-013', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000014', now(), now(), 'Studie světla',            'INV-2024-014', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000015', now(), now(), 'Geometrická fantazie',     'INV-2024-015', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000016', now(), now(), 'Noční město',              'INV-2024-016', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000017', now(), now(), 'Portrét neznámého',        'INV-2024-017', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003'),
    ('11111111-0000-0000-0000-000000000018', now(), now(), 'Zátiší s ovocem',          'INV-2024-018', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000003');

-- ── Items — Obrazy root (5) ───────────────────────────────────────────────────
insert into item (id, created_at, updated_at, name, inventory_number, custom_values, organization_id, collection_id) values
    ('11111111-0000-0000-0000-000000000019', now(), now(), 'Krajina s mlýnem',         'INV-2024-019', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    ('11111111-0000-0000-0000-000000000020', now(), now(), 'Zimní večer',              'INV-2024-020', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    ('11111111-0000-0000-0000-000000000021', now(), now(), 'Portrét dámy',             'INV-2024-021', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    ('11111111-0000-0000-0000-000000000022', now(), now(), 'Zátiší s květinami',       'INV-2024-022', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001'),
    ('11111111-0000-0000-0000-000000000023', now(), now(), 'Venkovská scéna',          'INV-2024-023', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001');

-- ── Items — Numismatika (12) ──────────────────────────────────────────────────
insert into item (id, created_at, updated_at, name, inventory_number, custom_values, organization_id, collection_id) values
    ('11111111-0000-0000-0000-000000000024', now(), now(), 'Stříbrný tolar 1620',      'INV-2024-024', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000025', now(), now(), 'Zlatý dukát 1750',         'INV-2024-025', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000026', now(), now(), 'Měděný krejcar 1800',      'INV-2024-026', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000027', now(), now(), 'Zlatý florén 1380',        'INV-2024-027', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000028', now(), now(), 'Stříbrný groš 1500',       'INV-2024-028', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000029', now(), now(), 'Pamětní medaile 1918',     'INV-2024-029', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000030', now(), now(), 'Zlatý dvacetifrank 1900',  'INV-2024-030', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000031', now(), now(), 'Stříbrná marka 1875',      'INV-2024-031', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000032', now(), now(), 'Bronzový sestercius',      'INV-2024-032', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000033', now(), now(), 'Zlatý solidus',            'INV-2024-033', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000034', now(), now(), 'Stříbrný denár',           'INV-2024-034', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004'),
    ('11111111-0000-0000-0000-000000000035', now(), now(), 'Pamětní mince 1968',       'INV-2024-035', '{}', 'aaaaaaaa-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000004');

-- ── System attributes ─────────────────────────────────────────────────────────
-- Mirrors SystemAttributeTemplates.forType() — keep in sync with CollectionType.java.
-- Only root collections get attributes (service creates them only when parent == null).

-- ARTWORK (Obrazy root: cccccccc-...-0001)
insert into collection_attribute (id, created_at, updated_at, name, key, data_type, position, system, required, section, collection_id) values
    ('a0000000-0000-0000-0000-000000000001', now(), now(), 'Description',      'description',      'TEXT',   0, true, false, 'GENERAL',    'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000002', now(), now(), 'Year of creation', 'year_of_creation', 'NUMBER', 1, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000003', now(), now(), 'Technique',        'technique',        'SELECT', 2, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000004', now(), now(), 'Width (mm)',       'width_mm',         'NUMBER', 3, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000005', now(), now(), 'Height (mm)',      'height_mm',        'NUMBER', 4, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000006', now(), now(), 'Depth (mm)',       'depth_mm',         'NUMBER', 5, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-000000000007', now(), now(), 'Storage location', 'storage_location', 'TEXT',   6, true, false, 'CONDITION',  'cccccccc-0000-0000-0000-000000000001');

insert into collection_attribute_option (id, label, value, position, attribute_id) values
    ('b0000000-0000-0000-0000-000000000001', 'Oil on canvas', 'oil_on_canvas', 0, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000002', 'Acrylic',       'acrylic',       1, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000003', 'Watercolor',    'watercolor',    2, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000004', 'Drawing',       'drawing',       3, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000005', 'Print',         'print',         4, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000006', 'Sculpture',     'sculpture',     5, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000007', 'Photography',   'photography',   6, 'a0000000-0000-0000-0000-000000000003'),
    ('b0000000-0000-0000-0000-000000000008', 'Other',         'other',         7, 'a0000000-0000-0000-0000-000000000003');

-- NUMISMATICS (Numismatika root: cccccccc-...-0004)
insert into collection_attribute (id, created_at, updated_at, name, key, data_type, position, system, required, section, collection_id) values
    ('a0000000-0000-0000-0000-000000000008', now(), now(), 'Description',   'description',   'TEXT',   0, true, false, 'GENERAL',    'cccccccc-0000-0000-0000-000000000004'),
    ('a0000000-0000-0000-0000-000000000009', now(), now(), 'Year of issue', 'year_of_issue', 'NUMBER', 1, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000004'),
    ('a0000000-0000-0000-0000-00000000000a', now(), now(), 'Mint',          'mint',          'TEXT',   2, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000004'),
    ('a0000000-0000-0000-0000-00000000000b', now(), now(), 'Material',      'material',      'SELECT', 3, true, false, 'PARAMETERS', 'cccccccc-0000-0000-0000-000000000004');

insert into collection_attribute_option (id, label, value, position, attribute_id) values
    ('b0000000-0000-0000-0000-000000000009', 'Gold',   'gold',   0, 'a0000000-0000-0000-0000-00000000000b'),
    ('b0000000-0000-0000-0000-00000000000a', 'Silver', 'silver', 1, 'a0000000-0000-0000-0000-00000000000b'),
    ('b0000000-0000-0000-0000-00000000000b', 'Bronze', 'bronze', 2, 'a0000000-0000-0000-0000-00000000000b'),
    ('b0000000-0000-0000-0000-00000000000c', 'Copper', 'copper', 3, 'a0000000-0000-0000-0000-00000000000b'),
    ('b0000000-0000-0000-0000-00000000000d', 'Nickel', 'nickel', 4, 'a0000000-0000-0000-0000-00000000000b'),
    ('b0000000-0000-0000-0000-00000000000e', 'Other',  'other',  5, 'a0000000-0000-0000-0000-00000000000b');

-- ── Groups ────────────────────────────────────────────────────────────────────
insert into item_group (id, created_at, updated_at, name, description, organization_id) values
    ('eeeeeeee-0000-0000-0000-000000000001', now(), now(),
     'Výstava jaro 2026', 'Výběr děl pro jarní výstavu.', 'aaaaaaaa-0000-0000-0000-000000000001'),
    ('eeeeeeee-0000-0000-0000-000000000002', now(), now(),
     'Stálá expozice', 'Klíčová díla stálé expozice galerie.', 'aaaaaaaa-0000-0000-0000-000000000001');

-- ── Group members ─────────────────────────────────────────────────────────────
-- Výstava jaro 2026: mix impresionismu a moderny
insert into item_group_member (group_id, item_id, created_at, updated_at) values
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000001', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000003', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000007', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000011', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000013', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000016', now(), now());

-- Stálá expozice: výběr z celé sbírky
insert into item_group_member (group_id, item_id, created_at, updated_at) values
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000002', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000005', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000009', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000012', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000019', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000025', now(), now()),
    ('eeeeeeee-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000029', now(), now());
