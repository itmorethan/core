--liquibase formatted sql
--changeset itmo-team:30-notifications splitStatements:false

CREATE TABLE domain_event_outbox (
    event_id UUID PRIMARY KEY DEFAULT uuid_generate_v7(),
    event_type VARCHAR(64) NOT NULL CHECK (btrim(event_type) <> ''),
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    retry_count SMALLINT NOT NULL DEFAULT 0 CHECK (retry_count >= 0)
);

CREATE INDEX idx_domain_event_outbox_occurred_at
    ON domain_event_outbox (occurred_at, event_id);

CREATE OR REPLACE FUNCTION notify_domain_event_outbox()
RETURNS TRIGGER
AS $$
BEGIN
    PERFORM pg_notify('domain_event_outbox', 'new');
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_notify_domain_event_outbox
    AFTER INSERT ON domain_event_outbox
    FOR EACH STATEMENT
EXECUTE FUNCTION notify_domain_event_outbox();

CREATE OR REPLACE PROCEDURE archive_vacancies()
AS $$
BEGIN
    WITH archived AS (
        UPDATE vacancy
        SET status = 'ARCHIVE'
        WHERE status = 'CLOSED'
          AND NOW() - closed_at >= INTERVAL '6 Months'
        RETURNING vacancy_id, title, team_id
    )
    INSERT INTO domain_event_outbox (event_id, event_type, payload, occurred_at)
    SELECT
        uuid_generate_v7(),
        'VACANCY_STATUS_CHANGED',
        jsonb_build_object(
            'vacancyId', a.vacancy_id,
            'vacancyTitle', a.title,
            'companyId', t.company_id,
            'teamId', a.team_id,
            'oldStatus', 'CLOSED',
            'newStatus', 'ARCHIVE',
            'actorId', NULL
        ),
        NOW()
    FROM archived a
    JOIN team t ON t.team_id = a.team_id;
END;
$$ LANGUAGE plpgsql;

CREATE TABLE notification (
    notification_id UUID PRIMARY KEY DEFAULT uuid_generate_v7(),
    recipient_id UUID NOT NULL REFERENCES person(person_id) ON DELETE CASCADE,
    type VARCHAR(64) NOT NULL CHECK (btrim(type) <> ''),
    title VARCHAR(255) NOT NULL CHECK (btrim(title) <> ''),
    message TEXT NOT NULL CHECK (btrim(message) <> ''),
    link VARCHAR(255) NOT NULL CHECK (btrim(link) <> ''),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_recipient_created
    ON notification (recipient_id, created_at DESC, notification_id DESC);

CREATE INDEX idx_notification_recipient_unread
    ON notification (recipient_id)
    WHERE is_read = FALSE;
