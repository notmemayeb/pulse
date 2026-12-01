CREATE TABLE monitor (
                         id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         name             VARCHAR(100) NOT NULL,
                         url              TEXT         NOT NULL,
                         method           VARCHAR(10)  NOT NULL DEFAULT 'GET',
                         expected_status  INT          NOT NULL DEFAULT 200,
                         interval_seconds INT          NOT NULL DEFAULT 60,
                         timeout_ms       INT          NOT NULL DEFAULT 5000,
                         state            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                         created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
                         updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

                         CONSTRAINT monitor_method_chk           CHECK (method IN ('GET', 'HEAD')),
                         CONSTRAINT monitor_expected_status_chk  CHECK (expected_status BETWEEN 100 AND 599),
                         CONSTRAINT monitor_interval_seconds_chk CHECK (interval_seconds BETWEEN 10 AND 3600),
                         CONSTRAINT monitor_timeout_ms_chk       CHECK (timeout_ms BETWEEN 100 AND 30000),
                         CONSTRAINT monitor_state_chk            CHECK (state IN ('ACTIVE', 'PAUSED'))
);