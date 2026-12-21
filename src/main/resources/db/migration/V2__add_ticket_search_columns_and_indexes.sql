ALTER TABLE ticket ADD COLUMN priority_rank INT;

UPDATE ticket SET priority_rank = CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END;

ALTER TABLE ticket ALTER COLUMN priority_rank SET NOT NULL;

ALTER TABLE ticket ADD COLUMN assigned_agent_id BIGINT REFERENCES agent (id);

CREATE INDEX ix_ticket_queue ON ticket (priority_rank DESC, created_at, id);

CREATE INDEX ix_ticket_status_queue ON ticket (status, priority_rank DESC, created_at, id);

CREATE INDEX ix_ticket_category_queue ON ticket (category_id, priority_rank DESC, created_at, id);

CREATE INDEX ix_ticket_agent_queue ON ticket (assigned_agent_id, priority_rank DESC, created_at, id);

CREATE INDEX ix_ticket_email_queue ON ticket (employee_email, priority_rank DESC, created_at, id);

ALTER TABLE ticket ADD CONSTRAINT ck_ticket_priority_rank CHECK (
    (priority = 'HIGH' AND priority_rank = 3)
    OR (priority = 'MEDIUM' AND priority_rank = 2)
    OR (priority = 'LOW' AND priority_rank = 1));
