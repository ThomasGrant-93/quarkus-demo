CREATE TABLE job_lock
(
    name     VARCHAR(255)                NOT NULL,
    holder   VARCHAR(255)                NOT NULL,
    until_ts TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    version  BIGINT                      NOT NULL,
    CONSTRAINT pk_job_lock PRIMARY KEY (name)
);
