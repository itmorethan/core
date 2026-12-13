--liquibase formatted sql
--changeset itmo-team:25-contest-company splitStatements:false

ALTER TABLE contest
    ADD COLUMN company_id UUID NULL REFERENCES company(company_id) ON DELETE CASCADE;

UPDATE contest c
SET company_id = sub.company_id
FROM (
    SELECT DISTINCT ON (vc.contest_id)
        vc.contest_id,
        t.company_id
    FROM vacancy_contest vc
    JOIN vacancy v ON v.vacancy_id = vc.vacancy_id
    JOIN team t ON t.team_id = v.team_id
    ORDER BY vc.contest_id, vc.vacancy_id
) sub
WHERE c.contest_id = sub.contest_id
  AND c.company_id IS NULL;

UPDATE contest
SET company_id = (SELECT company_id FROM company ORDER BY company_id LIMIT 1)
WHERE company_id IS NULL
  AND EXISTS (SELECT 1 FROM company);

ALTER TABLE contest
    ALTER COLUMN company_id SET NOT NULL;

CREATE INDEX idx_contest_company_id
    ON contest (company_id);
