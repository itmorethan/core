--liquibase formatted sql
--changeset itmo-team:28-resume-form-created-at-name-archive

ALTER TABLE resume
    ADD COLUMN created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN archived_at TIMESTAMPTZ,
    ADD CONSTRAINT chk_resume_archived_at CHECK (archived_at >= created_at);

ALTER TABLE form
    ADD COLUMN name        VARCHAR(100)
        CONSTRAINT chk_form_name CHECK (btrim(name) <> ''),
    ADD COLUMN created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN archived_at TIMESTAMPTZ,
    ADD CONSTRAINT chk_form_archived_at CHECK (archived_at >= created_at);

-- Existing rows get their creation time from the UUIDv7 key
UPDATE resume
SET created_at = to_timestamp(('x' || replace(substr(resume_id::text, 1, 13), '-', ''))::bit(48)::bigint / 1000.0)
WHERE substr(resume_id::text, 15, 1) = '7';

UPDATE form
SET created_at = to_timestamp(('x' || replace(substr(form_id::text, 1, 13), '-', ''))::bit(48)::bigint / 1000.0)
WHERE substr(form_id::text, 15, 1) = '7';

CREATE INDEX idx_resume_candidate_active ON resume (candidate_id, created_at DESC) WHERE archived_at IS NULL;
CREATE INDEX idx_form_candidate_active ON form (candidate_id, created_at DESC) WHERE archived_at IS NULL;

CREATE INDEX idx_application_resume_id ON application (resume_id);
CREATE INDEX idx_application_form_id ON application (form_id);
