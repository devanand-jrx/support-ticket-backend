ALTER TABLE ticket ADD COLUMN resolved_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE ticket ADD COLUMN resolution_note VARCHAR(2000);

ALTER TABLE ticket ADD CONSTRAINT ck_ticket_resolution_recorded CHECK (
    (status = 'RESOLVED' AND resolved_at IS NOT NULL AND resolution_note IS NOT NULL)
    OR (status <> 'RESOLVED' AND resolved_at IS NULL AND resolution_note IS NULL));

CREATE INDEX ix_ticket_resolved_at ON ticket (resolved_at);
