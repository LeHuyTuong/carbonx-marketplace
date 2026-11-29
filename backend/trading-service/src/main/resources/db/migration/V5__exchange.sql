-- Exchange order book, trades and candles. Forward-fix only: V1–V4 stay untouched.
CREATE TABLE IF NOT EXISTS exchange_orders (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code       VARCHAR(64)  NOT NULL UNIQUE,
    idempotency_key  VARCHAR(128) NOT NULL UNIQUE,
    company_id       BIGINT       NOT NULL,
    user_id          BIGINT       NOT NULL,
    holding_id       BIGINT       NULL,
    side             VARCHAR(8)   NOT NULL,
    type             VARCHAR(8)   NOT NULL,
    price            DECIMAL(18,4) NULL,
    hold_amount      DECIMAL(18,4) NULL,
    quantity         BIGINT       NOT NULL,
    filled_quantity  BIGINT       NOT NULL DEFAULT 0,
    status           VARCHAR(16)  NOT NULL,
    hold_ref         VARCHAR(128) NULL,
    version          BIGINT       NOT NULL DEFAULT 0,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_exchange_order_qty CHECK (quantity > 0 AND filled_quantity >= 0 AND filled_quantity <= quantity),
    CONSTRAINT chk_exchange_order_side CHECK (side IN ('BUY','SELL')),
    CONSTRAINT chk_exchange_order_type CHECK (type IN ('LIMIT','MARKET')),
    CONSTRAINT chk_exchange_order_status CHECK (status IN ('OPEN','PARTIAL','FILLED','CANCELLED','REJECTED')),
    CONSTRAINT chk_exchange_limit_price CHECK (type <> 'LIMIT' OR price IS NOT NULL)
);

CREATE INDEX idx_exchange_order_book ON exchange_orders (side, status, price, created_at);
CREATE INDEX idx_exchange_order_company ON exchange_orders (company_id, created_at);

CREATE TABLE IF NOT EXISTS exchange_trades (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    buy_order_id  BIGINT        NOT NULL,
    sell_order_id BIGINT        NOT NULL,
    price         DECIMAL(18,4) NOT NULL,
    quantity      BIGINT        NOT NULL,
    taker_side    VARCHAR(8)    NOT NULL,
    traded_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_exchange_trade_qty CHECK (quantity > 0),
    CONSTRAINT chk_exchange_trade_taker CHECK (taker_side IN ('BUY','SELL'))
);

CREATE INDEX idx_exchange_trade_time ON exchange_trades (traded_at);
CREATE INDEX idx_exchange_trade_buy ON exchange_trades (buy_order_id);
CREATE INDEX idx_exchange_trade_sell ON exchange_trades (sell_order_id);

CREATE TABLE IF NOT EXISTS exchange_candles (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    market       VARCHAR(32)   NOT NULL,
    candle_interval VARCHAR(8) NOT NULL,
    bucket_start TIMESTAMP     NOT NULL,
    open         DECIMAL(18,4) NOT NULL,
    high         DECIMAL(18,4) NOT NULL,
    low          DECIMAL(18,4) NOT NULL,
    close        DECIMAL(18,4) NOT NULL,
    volume       BIGINT        NOT NULL,
    CONSTRAINT uq_exchange_candle UNIQUE (market, candle_interval, bucket_start),
    CONSTRAINT chk_exchange_candle CHECK (high >= low AND open > 0 AND close > 0 AND volume >= 0)
);
