--liquibase formatted sql
--changeset itmo-team:29-purge-orphaned-archived-documents splitStatements:false

CREATE OR REPLACE FUNCTION purge_orphaned_archived_documents()
    RETURNS TRIGGER AS
$$
BEGIN
    WITH purged AS (
        DELETE FROM resume r
            USING (SELECT DISTINCT resume_id FROM deleted_applications) d
            WHERE r.resume_id = d.resume_id
                AND r.archived_at IS NOT NULL
                AND NOT EXISTS (SELECT 1 FROM application a WHERE a.resume_id = r.resume_id)
            RETURNING r.s3key)
    INSERT
    INTO file_deletion_outbox (outbox_id, s3key)
    SELECT uuid_generate_v7(), s3key
    FROM purged;

    DELETE
    FROM form f
        USING (SELECT DISTINCT form_id FROM deleted_applications) d
    WHERE f.form_id = d.form_id
      AND f.archived_at IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM application a WHERE a.form_id = f.form_id);

    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_purge_orphaned_archived_documents
    AFTER DELETE
    ON application
    REFERENCING OLD TABLE AS deleted_applications
    FOR EACH STATEMENT
EXECUTE FUNCTION purge_orphaned_archived_documents();

WITH purged AS (
    DELETE FROM resume r
        WHERE r.archived_at IS NOT NULL
            AND NOT EXISTS (SELECT 1 FROM application a WHERE a.resume_id = r.resume_id)
        RETURNING r.s3key)
INSERT
INTO file_deletion_outbox (outbox_id, s3key)
SELECT uuid_generate_v7(), s3key
FROM purged;

DELETE
FROM form f
WHERE f.archived_at IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM application a WHERE a.form_id = f.form_id);
