-- Module ordering: a dealer's order and its lines. One aggregate: Order owns its lines.
CREATE SCHEMA ordering;

CREATE TABLE ordering.orders (
    id             uuid          PRIMARY KEY,
    version        integer       NOT NULL,          -- optimistic locking; also tells Spring Data JDBC "new or existing"
    customer_code  varchar(3)    NOT NULL,
    dealer_code    varchar(11)   NOT NULL,          -- DNN-34-0012, from the access token
    status         varchar(20)   NOT NULL CHECK (status IN ('PLACED', 'CANCELLED')),
    placed_at      timestamptz   NOT NULL,
    total          numeric(12,2) NOT NULL
);
CREATE INDEX orders_dealer ON ordering.orders (dealer_code, placed_at DESC);

CREATE TABLE ordering.order_line (
    order_id       uuid          NOT NULL REFERENCES ordering.orders (id) ON DELETE CASCADE,
    line_no        integer       NOT NULL,
    line_id        uuid          NOT NULL UNIQUE,   -- stable id per line: the key reporting will use later
    sku            varchar(12)   NOT NULL,          -- copied, not a foreign key: catalog is another module
    product_name   text          NOT NULL,          -- the name and price as they were when ordered
    quantity       integer       NOT NULL CHECK (quantity > 0),
    unit_price     numeric(10,2) NOT NULL,
    line_total     numeric(12,2) NOT NULL,
    PRIMARY KEY (order_id, line_no)
);
