-- Module invoicing: one invoice per placed order, created by reacting to OrderPlaced.
CREATE SCHEMA invoicing;

CREATE SEQUENCE invoicing.invoice_number_seq;

CREATE TABLE invoicing.invoice (
    id             uuid          PRIMARY KEY,
    version        integer       NOT NULL,
    number         varchar(20)   NOT NULL UNIQUE,   -- INV-2026-000001
    order_id       uuid          NOT NULL UNIQUE,   -- at most one invoice per order, even if the event is delivered twice
    customer_code  varchar(3)    NOT NULL,
    dealer_code    varchar(11)   NOT NULL,
    total          numeric(12,2) NOT NULL,
    issued_at      timestamptz   NOT NULL
);
CREATE INDEX invoice_dealer ON invoicing.invoice (dealer_code, issued_at DESC);
