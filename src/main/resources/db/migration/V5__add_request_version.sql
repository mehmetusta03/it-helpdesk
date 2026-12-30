-- KAN-46: optimistic locking for service requests.
ALTER TABLE service_requests ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
