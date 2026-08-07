-- ---------------------------------------------------------------------------
-- Bring `grievances` in line with the frontend's Grievance contract
-- (RCPL-Angular-Frontend/src/app/mock/grievances.ts): channel + priority were
-- missing, and the single free-text `summary` is split into `subject`/`detail`.
-- ---------------------------------------------------------------------------
ALTER TABLE grievances ADD channel VARCHAR(24);
ALTER TABLE grievances ADD priority VARCHAR(16);
ALTER TABLE grievances ADD subject VARCHAR(300);
ALTER TABLE grievances ADD detail VARCHAR(2000);

UPDATE grievances SET subject = summary WHERE subject IS NULL;

ALTER TABLE grievances DROP COLUMN summary;
