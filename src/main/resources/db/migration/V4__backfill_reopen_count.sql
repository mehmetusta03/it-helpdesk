-- V2 mevcut talepler için reopen_count değerini 0 bırakır. Sınırın (KAN-33) onlara da doğru
-- uygulanması için sayı audit log'daki REQUEST_REOPENED kayıtlarından alınır.
UPDATE service_requests
SET reopen_count = (SELECT COUNT(*)
                    FROM audit_logs
                    WHERE audit_logs.entity_type = 'ServiceRequest'
                      AND audit_logs.entity_id = service_requests.id
                      AND audit_logs.action = 'REQUEST_REOPENED');
