-- Seed 4 Mochi Pet Spa/Grooming/Hotel services and weight-tiered price rules for DOG and CAT.
-- Users and staff shifts are never seeded with credentials in Flyway SQL.

INSERT INTO services (name, type, description, is_active) VALUES
    (
        'Tắm Vệ Sinh Giáng Sinh',
        'SPA',
        'Tắm sữa tắm thảo mộc dịu nhẹ, vệ sinh tai, cắt mài móng, sấy tạo phồng và xịt dưỡng hương quế thông Giáng Sinh tại Mochi Pet.',
        TRUE
    ),
    (
        'Cắt Tỉa Tạo Kiểu Mochi',
        'GROOMING',
        'Tắm sạch, chải gỡ rối và cắt tỉa tạo kiểu theo dáng chuẩn giống (Teddy, Poodle, Pomeranian, mèo lông dài) cùng nơ Giáng Sinh.',
        TRUE
    ),
    (
        'Gói Spa Thư Giãn Toàn Diện',
        'SPA',
        'Combo tắm bùn khoáng, massage thư giãn, ủ dưỡng lông collagen, vệ sinh răng miệng và cắt tỉa gọn gàng toàn thân.',
        TRUE
    ),
    (
        'Khách Sạn Thú Cưng 1 Ngày',
        'HOTEL',
        'Phòng riêng điều hòa ấm áp 24/7, 2 bữa ăn dinh dưỡng theo cân nặng, dắt dạo vui chơi và cập nhật hình ảnh định kỳ.',
        TRUE
    );

WITH seed_rules (service_name, species, min_weight_kg, max_weight_kg, price, duration_minutes) AS (
    VALUES
        -- 1. Tắm Vệ Sinh Giáng Sinh (60 phút)
        ('Tắm Vệ Sinh Giáng Sinh', 'DOG', 0.00, 5.00, 180000, 60),
        ('Tắm Vệ Sinh Giáng Sinh', 'DOG', 5.01, 15.00, 260000, 60),
        ('Tắm Vệ Sinh Giáng Sinh', 'DOG', 15.01, 100.00, 360000, 90),
        ('Tắm Vệ Sinh Giáng Sinh', 'CAT', 0.00, 4.00, 160000, 60),
        ('Tắm Vệ Sinh Giáng Sinh', 'CAT', 4.01, 100.00, 230000, 60),

        -- 2. Cắt Tỉa Tạo Kiểu Mochi (90 - 120 phút)
        ('Cắt Tỉa Tạo Kiểu Mochi', 'DOG', 0.00, 5.00, 350000, 90),
        ('Cắt Tỉa Tạo Kiểu Mochi', 'DOG', 5.01, 15.00, 480000, 90),
        ('Cắt Tỉa Tạo Kiểu Mochi', 'DOG', 15.01, 100.00, 650000, 120),
        ('Cắt Tỉa Tạo Kiểu Mochi', 'CAT', 0.00, 4.00, 320000, 90),
        ('Cắt Tỉa Tạo Kiểu Mochi', 'CAT', 4.01, 100.00, 420000, 90),

        -- 3. Gói Spa Thư Giãn Toàn Diện (120 phút)
        ('Gói Spa Thư Giãn Toàn Diện', 'DOG', 0.00, 5.00, 520000, 120),
        ('Gói Spa Thư Giãn Toàn Diện', 'DOG', 5.01, 15.00, 690000, 120),
        ('Gói Spa Thư Giãn Toàn Diện', 'DOG', 15.01, 100.00, 890000, 150),
        ('Gói Spa Thư Giãn Toàn Diện', 'CAT', 0.00, 4.00, 460000, 120),
        ('Gói Spa Thư Giãn Toàn Diện', 'CAT', 4.01, 100.00, 590000, 120),

        -- 4. Khách Sạn Thú Cưng 1 Ngày (1440 phút)
        ('Khách Sạn Thú Cưng 1 Ngày', 'DOG', 0.00, 5.00, 220000, 1440),
        ('Khách Sạn Thú Cưng 1 Ngày', 'DOG', 5.01, 15.00, 300000, 1440),
        ('Khách Sạn Thú Cưng 1 Ngày', 'DOG', 15.01, 100.00, 420000, 1440),
        ('Khách Sạn Thú Cưng 1 Ngày', 'CAT', 0.00, 4.00, 190000, 1440),
        ('Khách Sạn Thú Cưng 1 Ngày', 'CAT', 4.01, 100.00, 260000, 1440)
)
INSERT INTO service_price_rules (service_id, species, min_weight_kg, max_weight_kg, price, duration_minutes)
SELECT s.id, r.species, r.min_weight_kg, r.max_weight_kg, r.price, r.duration_minutes
FROM seed_rules r
JOIN services s ON s.name = r.service_name;
