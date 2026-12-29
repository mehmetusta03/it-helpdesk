-- İlk yanıt süresi (KAN-38). Bu sürümden önce açılmış taleplerde ikisi de boş kalır:
-- o taleplere geriye dönük bir yanıt süresi verilmez.
ALTER TABLE service_requests ADD COLUMN response_deadline TIMESTAMP(6);
ALTER TABLE service_requests ADD COLUMN first_responded_at TIMESTAMP(6);
