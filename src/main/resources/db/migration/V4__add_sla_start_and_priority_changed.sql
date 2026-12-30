-- KAN-46: a manager may restart the SLA time when changing the priority.
-- Null means that the time started when the request was created, so existing rows need no update.
ALTER TABLE service_requests ADD COLUMN sla_started_at TIMESTAMP(6);

ALTER TABLE audit_logs DROP CONSTRAINT audit_logs_action_check;

ALTER TABLE audit_logs ADD CONSTRAINT audit_logs_action_check CHECK (action IN (
    'REQUEST_CREATED', 'STATUS_CHANGED', 'TECHNICIAN_ASSIGNED', 'PRIORITY_ESCALATED',
    'RESOLUTION_ADDED', 'SLA_BREACHED', 'REQUEST_REOPENED', 'COMMENT_ADDED',
    'ROLE_CHANGED', 'PRIORITY_CHANGED'));
