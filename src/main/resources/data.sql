-- ============================================
-- Seed Data - IT Help Desk
-- ============================================

-- Passwords are BCrypt-encoded "password123"
INSERT INTO users (id, username, password, full_name, role)
VALUES
    (1, 'ahmet.yilmaz', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Ahmet Yılmaz', 'EMPLOYEE'),
    (2, 'elif.demir', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Elif Demir', 'TECHNICIAN'),
    (3, 'can.ozturk', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Can Öztürk', 'TECHNICIAN'),
    (4, 'zeynep.kaya', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Zeynep Kaya', 'MANAGER')
ON CONFLICT (id) DO NOTHING;
