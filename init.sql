-- ─────────────────────────────────────────────────────────────
-- init.sql
-- Runs once when the postgres container is first created
-- (mounted at /docker-entrypoint-initdb.d/).
--
-- Hibernate is set to ddl-auto=validate, so every table and
-- column here must match the JPA entities exactly or the app
-- will refuse to start.
--
-- Price alerts are stored in Redis (not Postgres), so there is
-- no price_alerts table here.
-- ─────────────────────────────────────────────────────────────

-- ── users ────────────────────────────────────────────────────
-- Matches entity: User.java
CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── stock_prices ─────────────────────────────────────────────
-- Matches entity: StockTick.java  (table name = stock_prices)
-- Written by the Kafka postgres-consumer; read by this API.
CREATE TABLE IF NOT EXISTS stock_prices (
    id          BIGSERIAL      PRIMARY KEY,
    symbol      VARCHAR(10)    NOT NULL,
    price       DECIMAL(12, 4) NOT NULL,
    volume      DECIMAL(18, 4),
    recorded_at TIMESTAMP      NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stock_prices_symbol
    ON stock_prices (symbol);

CREATE INDEX IF NOT EXISTS idx_stock_prices_recorded_at
    ON stock_prices (recorded_at DESC);

CREATE INDEX IF NOT EXISTS idx_stock_prices_symbol_recorded_at
    ON stock_prices (symbol, recorded_at DESC);

-- ── user_subscriptions ───────────────────────────────────────
-- Matches entities: UserSubscription.java + UserSubscriptionId.java
-- Composite PK (user_id, symbol).
CREATE TABLE IF NOT EXISTS user_subscriptions (
    user_id       BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    symbol        VARCHAR(10) NOT NULL,
    subscribed_at TIMESTAMP   NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, symbol)
);

CREATE INDEX IF NOT EXISTS idx_user_subscriptions_user_id
    ON user_subscriptions (user_id);
