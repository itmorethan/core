--liquibase formatted sql
--changeset itmo-team:27-vacancy-summary-experience-salary-range

ALTER TABLE vacancy
    RENAME COLUMN salary TO salary_from;

ALTER TABLE vacancy
    RENAME CONSTRAINT vacancy_salary_check TO chk_vacancy_salary_from;

ALTER TABLE vacancy
    ADD COLUMN salary_to INTEGER
        CONSTRAINT chk_vacancy_salary_to CHECK (salary_to >= 0),
    ADD COLUMN summary VARCHAR(300)
        CONSTRAINT chk_vacancy_summary CHECK (btrim(summary) <> ''),
    ADD COLUMN experience_from INTEGER
        CONSTRAINT chk_vacancy_experience_from CHECK (experience_from BETWEEN 0 AND 50),
    ADD COLUMN experience_to INTEGER
        CONSTRAINT chk_vacancy_experience_to CHECK (experience_to BETWEEN 0 AND 50),
    ADD CONSTRAINT chk_vacancy_salary_range
        CHECK (salary_from IS NULL OR salary_to IS NULL OR salary_from <= salary_to),
    ADD CONSTRAINT chk_vacancy_experience_range
        CHECK (experience_from IS NULL OR experience_to IS NULL OR experience_from <= experience_to);
