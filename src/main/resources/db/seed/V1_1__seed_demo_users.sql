-- ============================================
-- V1_1 - Demo kullanıcıları (yalnızca geliştirme / demo)
-- ============================================
-- Eski data.sql'in yerini alır. Bu dosya db/seed klasöründedir ve yalnızca
-- spring.flyway.locations bu klasörü içerdiğinde çalışır (varsayılan: içerir).
-- Üretimde FLYWAY_LOCATIONS=classpath:db/migration vererek demo kullanıcılarını kapatın.
--
-- Tüm kullanıcıların şifresi: password123
-- (BCryptPasswordEncoder, strength 10 ile üretildi ve doğrulandı.)
--
-- id verilmez: IDENTITY sayacı kendisi ilerler, sonradan /register ile açılan
-- hesaplar id çakışması yaşamaz. Aynı kullanıcı adı zaten varsa satır atlanır.
-- ON CONFLICT PostgreSQL'e özgüdür; bu klasör testlerde (H2) kullanılmaz.

INSERT INTO users (username, password, full_name, role, email_notifications_enabled)
VALUES
    ('ahmet.yilmaz', '$2a$10$.VyoLp96mJtnv27IOSxvk.pYj6dYciLrN.tfVuOxp09BvkUKISK1S', 'Ahmet Yılmaz', 'EMPLOYEE', TRUE),
    ('elif.demir',   '$2a$10$.VyoLp96mJtnv27IOSxvk.pYj6dYciLrN.tfVuOxp09BvkUKISK1S', 'Elif Demir',   'TECHNICIAN', TRUE),
    ('can.ozturk',   '$2a$10$.VyoLp96mJtnv27IOSxvk.pYj6dYciLrN.tfVuOxp09BvkUKISK1S', 'Can Öztürk',   'TECHNICIAN', TRUE),
    ('zeynep.kaya',  '$2a$10$.VyoLp96mJtnv27IOSxvk.pYj6dYciLrN.tfVuOxp09BvkUKISK1S', 'Zeynep Kaya',  'MANAGER', TRUE)
ON CONFLICT (username) DO NOTHING;
