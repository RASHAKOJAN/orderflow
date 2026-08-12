-- Runs once, the first time the postgres data volume is created.
-- Each service owns a schema; order-service keeps the default "public".
CREATE SCHEMA IF NOT EXISTS inventory;
