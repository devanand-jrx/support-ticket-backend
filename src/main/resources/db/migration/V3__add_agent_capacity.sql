ALTER TABLE agent ADD COLUMN max_active_tickets INT DEFAULT 5 NOT NULL;

ALTER TABLE agent ADD CONSTRAINT ck_agent_max_active_tickets CHECK (max_active_tickets BETWEEN 1 AND 50);
