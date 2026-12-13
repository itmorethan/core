--liquibase formatted sql
--changeset itmo-team:24-contest-attempts splitStatements:false

ALTER TABLE contest
    DROP COLUMN scheduled_time,
    ADD COLUMN max_attempts SMALLINT NOT NULL DEFAULT 1 CONSTRAINT chk_contest_max_attempts CHECK (max_attempts >= 1);

CREATE TABLE contest_attempt (
    contest_attempt_id UUID PRIMARY KEY DEFAULT uuid_generate_v7(),
    contest_id UUID NOT NULL REFERENCES contest(contest_id) ON DELETE CASCADE,
    person_id UUID NOT NULL REFERENCES person(person_id) ON DELETE CASCADE,
    attempt_number SMALLINT NOT NULL CHECK (attempt_number >= 1),
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ NULL,
    CONSTRAINT chk_contest_attempt_expires CHECK (expires_at > started_at),
    CONSTRAINT chk_contest_attempt_finished CHECK (finished_at IS NULL OR finished_at >= started_at),
    CONSTRAINT uq_contest_attempt_number UNIQUE (contest_id, person_id, attempt_number)
);

CREATE INDEX idx_contest_attempt_contest_person
    ON contest_attempt (contest_id, person_id);

ALTER TABLE submission
    ADD COLUMN contest_attempt_id UUID NULL REFERENCES contest_attempt(contest_attempt_id) ON DELETE CASCADE;

INSERT INTO contest_attempt (contest_id, person_id, attempt_number, started_at, expires_at, finished_at)
SELECT
    s.contest_id,
    s.sender_id,
    1,
    MIN(s.submitted_at),
    GREATEST(MIN(s.submitted_at) + c.duration, MAX(s.submitted_at) + INTERVAL '1 second'),
    MAX(s.submitted_at)
FROM submission s
JOIN contest c ON c.contest_id = s.contest_id
WHERE s.contest_attempt_id IS NULL
GROUP BY s.contest_id, s.sender_id, c.duration;

UPDATE submission s
SET contest_attempt_id = ca.contest_attempt_id
FROM contest_attempt ca
WHERE s.contest_attempt_id IS NULL
  AND ca.contest_id = s.contest_id
  AND ca.person_id = s.sender_id
  AND ca.attempt_number = 1;

ALTER TABLE submission
    ALTER COLUMN contest_attempt_id SET NOT NULL;

ALTER TABLE submission
    DROP CONSTRAINT IF EXISTS uq_submission_attempt,
    ADD CONSTRAINT uq_submission_attempt UNIQUE (contest_attempt_id, task_id, attempt);

CREATE INDEX idx_submission_contest_attempt_id
    ON submission (contest_attempt_id);

CREATE OR REPLACE FUNCTION
    increment_attempt_counter()
RETURNS TRIGGER
AS $$
BEGIN
    SELECT COALESCE(MAX(attempt), 0) + 1 INTO NEW.attempt
    FROM submission
    WHERE contest_attempt_id = NEW.contest_attempt_id
      AND task_id = NEW.task_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
