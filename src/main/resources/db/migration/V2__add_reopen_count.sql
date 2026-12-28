-- Yeniden açma sınırı (KAN-33): bir talebin kaç kez yeniden açıldığını sayar.
-- Mevcut talepler için sayı audit log'daki REQUEST_REOPENED kayıtlarından alınır.
ALTER TABLE service_requests ADD COLUMN reopen_count INTEGER DEFAULT 0 NOT NULL;

UPDATE service_requests
SET reopen_count = (SELECT COUNT(*)
                    FROM audit_logs
                    WHERE audit_logs.entity_type = 'ServiceRequest'
                      AND audit_logs.entity_id = service_requests.id
                      AND audit_logs.action = 'REQUEST_REOPENED');
