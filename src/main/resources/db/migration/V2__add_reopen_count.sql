-- Add reopen_count column to track how many times a request has been reopened
ALTER TABLE service_requests ADD COLUMN reopen_count INTEGER NOT NULL DEFAULT 0;
