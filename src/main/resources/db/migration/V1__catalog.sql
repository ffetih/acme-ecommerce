-- Module catalog: what each customer sells to its dealers, and at what price.
-- One schema per module, so the module boundary also holds in the database.
CREATE SCHEMA catalog;

CREATE TABLE catalog.product (
    sku            varchar(12)   PRIMARY KEY,
    customer_code  varchar(3)    NOT NULL,          -- DNN, NST: a dealer only sees its customer's catalogue
    name           text          NOT NULL,
    category       text          NOT NULL,
    unit_price     numeric(10,2) NOT NULL CHECK (unit_price > 0),
    active         boolean       NOT NULL DEFAULT true
);
CREATE INDEX product_customer ON catalog.product (customer_code) WHERE active;

-- The same products as acme-reporting's fake data, so the two can be joined later.
INSERT INTO catalog.product (sku, customer_code, name, category, unit_price) VALUES
    ('DNN-YOG-001', 'DNN', 'Yoghurt 1 kg',           'Dairy',      45.00),
    ('DNN-MLK-001', 'DNN', 'Milk 1 L',               'Dairy',      32.50),
    ('DNN-CHS-001', 'DNN', 'White cheese 500 g',     'Dairy',     120.00),
    ('DNN-AYR-001', 'DNN', 'Ayran 300 ml',           'Drinks',     12.00),
    ('DNN-KFR-001', 'DNN', 'Kefir 1 L',              'Drinks',     55.00),
    ('DNN-BTR-001', 'DNN', 'Butter 250 g',           'Dairy',      95.00),
    ('NST-WTR-001', 'NST', 'Spring water 1.5 L',     'Water',      10.00),
    ('NST-COF-001', 'NST', 'Instant coffee 100 g',   'Coffee',    180.00),
    ('NST-CRM-001', 'NST', 'Coffee creamer 170 g',   'Coffee',     75.00),
    ('NST-CHC-001', 'NST', 'Chocolate bar 80 g',     'Snacks',     35.00),
    ('NST-CER-001', 'NST', 'Breakfast cereal 375 g', 'Breakfast', 110.00),
    ('NST-ICT-001', 'NST', 'Iced tea 1 L',           'Drinks',     30.00);
