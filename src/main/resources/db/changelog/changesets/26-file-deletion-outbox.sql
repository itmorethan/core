--liquibase formatted sql
--changeset itmo-team:26-file-deletion-outbox

CREATE TABLE file_deletion_outbox (
    outbox_id UUID PRIMARY KEY,
    s3key VARCHAR(1024) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_file_deletion_outbox_created_at
    ON file_deletion_outbox (created_at);
