ALTER TABLE routes ADD COLUMN submission_id UUID UNIQUE;
ALTER TABLE routes ADD COLUMN submission_request_hash VARCHAR(64);