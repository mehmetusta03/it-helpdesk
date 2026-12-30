-- KAN-46: role changes are written to the audit log as ROLE_CHANGED.
-- The check constraint from V1 lists the allowed actions, so it is recreated with the new value.
ALTER TABLE audit_logs DROP CONSTRAINT audit_logs_action_check;

ALTER TABLE audit_logs ADD CONSTRAINT audit_logs_action_check CHECK (action IN (
    'REQUEST_CREATED', 'STATUS_CHANGED', 'TECHNICIAN_ASSIGNED', 'PRIORITY_ESCALATED',
    'RESOLUTION_ADDED', 'SLA_BREACHED', 'REQUEST_REOPENED', 'COMMENT_ADDED',
    'ROLE_CHANGED'));
