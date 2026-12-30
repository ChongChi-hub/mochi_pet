-- Idempotent seed for Mochi Pet's 12 Popular Categories and sample sellable products.
-- Safe to run multiple times on local PostgreSQL or VPS PostgreSQL.

BEGIN;

-- 1. Ensure 3 root parent categories exist
INSERT INTO categories (name, slug, parent_id) VALUES
  ('Thức ăn thú cưng', 'thuc-an-thu-cung', NULL),
  ('Chăm sóc & Vệ sinh', 'cham-soc-ve-sinh', NULL),
  ('Phụ kiện & Đồ chơi', 'phu-kien-do-choi', NULL)
ON CONFLICT (slug) DO NOTHING;

-- 2. Ensure all 12 popular categories exist under their parent groups
INSERT INTO categories (name, slug, parent_id)
SELECT v.name, v.slug, p.id
FROM (
  VALUES
    ('Thẻ Tên', 'the-ten', 'phu-kien-do-choi'),
    ('Quần Áo', 'quan-ao', 'phu-kien-do-choi'),
    ('Đồ Chơi', 'do-choi', 'phu-kien-do-choi'),
    ('Vật Dụng', 'vat-dung', 'phu-kien-do-choi'),
    ('Dây Dắt', 'day-dat', 'phu-kien-do-choi'),
    ('Sữa Tắm', 'sua-tam', 'cham-soc-ve-sinh'),
    ('Ve rận & Giun', 've-ran-giun', 'cham-soc-ve-sinh'),
    ('Cát Vệ Sinh', 'cat-ve-sinh', 'cham-soc-ve-sinh'),
    ('Hạt cho Chó', 'hat-cho-cho', 'thuc-an-thu-cung'),
    ('Hạt cho Mèo', 'hat-cho-meo', 'thuc-an-thu-cung'),
    ('Pate', 'pate', 'thuc-an-thu-cung'),
    ('Bánh Thưởng', 'banh-thuong', 'thuc-an-thu-cung')
) AS v(name, slug, parent_slug)
JOIN categories p ON p.slug = v.parent_slug
ON CONFLICT (slug) DO NOTHING;

-- 3. Ensure Mochi Pet Studio brand exists
INSERT INTO brands (name)
SELECT 'Mochi Pet Studio'
WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Mochi Pet Studio');

-- 4. Insert sellable products across all 12 categories
WITH b AS (
  SELECT id FROM brands WHERE name = 'Mochi Pet Studio' LIMIT 1
),
seed_products AS (
  SELECT * FROM (
    VALUES
      ('the-ten', 'Thẻ Tên Khắc Laser Hình Xương Mochi mTag', 'the-ten-khac-laser-hinh-xuong-mochi', 'Thẻ tên inox chống gỉ khắc tên bé và SĐT chủ nuôi giúp tìm lại thú cưng nhanh chóng.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Thép không gỉ 304, khoen tròn chịu lực', 'MTAG-BONE-S', 'Size S (Chó mèo nhỏ)', 89000, 45, '/images/photo-f31382266-500.jpg'),
      ('quan-ao', 'Áo Thun Cotton Mochi Paw Thoáng Mát', 'ao-thun-cotton-mochi-paw-thoang-mat', 'Áo thun 100% cotton co giãn 4 chiều in hình chân cún, thấm hút mồ hôi tốt cho mùa hè.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Cotton tự nhiên 100%', 'CLO-PAW-M', 'Size M (3 - 5kg)', 125000, 30, '/images/photo-f31406612-500.jpg'),
      ('sua-tam', 'Sữa Tắm Thảo Mộc Dưỡng Lông Mochi Spa', 'sua-tam-thao-moc-duong-long-mochi-spa', 'Sữa tắm chiết xuất cúc La Mã và yến mạch giúp làm sạch dịu nhẹ, giảm ngứa và mượt lông.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chiết xuất yến mạch, cúc La Mã, vitamin E', 'SHP-MOCHI-500', 'Chai 500ml', 185000, 35, '/images/photo-f59315584-500.jpg'),
      ('do-choi', 'Trụ Cào Móng Kèm Bóng Lăn Mochi Play', 'tru-cao-mong-kem-bong-lan-mochi-play', 'Trụ cào dây thừng sisal tự nhiên kết hợp bóng lăn giúp mèo giải tỏa stress và bảo vệ sofa.', 'CAT', 'ALL', false, ARRAY[]::text[], 'Dây thừng sisal tự nhiên, gỗ ép bọc nỉ', 'TOY-SCRATCH-01', 'Bản tiêu chuẩn 45cm', 240000, 18, '/images/photo-f68608952-500.jpg'),
      ('ve-ran-giun', 'Vòng Cổ & Nhỏ Gáy Phòng Ve Rận Mochi Shield', 'vong-co-nho-gay-phong-ve-ran-mochi-shield', 'Bảo vệ thú cưng khỏi ve, bọ chét và ký sinh trùng ngoài da an toàn suốt 30 ngày.', 'ALL', 'ADULT', false, ARRAY[]::text[], 'Tinh dầu sả chanh thiên nhiên & hoạt chất dịu nhẹ', 'SHD-TICK-01', 'Hộp 3 tuýp', 195000, 28, '/images/photo-f31382266-500.jpg'),
      ('vat-dung', 'Nhà Vải Ấm Áp Mochi Cozy House', 'nha-vai-am-ap-mochi-cozy-house', 'Ổ nệm mái nhà êm ái có thể tháo rời vệ sinh, giữ ấm và tạo không gian riêng tư cho bé.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Vải canvas, bông PP đàn hồi', 'SUP-HOUSE-M', 'Size M (Dưới 7kg)', 320000, 15, '/images/photo-f68608952-500.jpg'),
      ('hat-cho-cho', 'Hạt Dinh Dưỡng Cho Chó Trưởng Thành Mochi Dog Care', 'hat-dinh-duong-cho-cho-mochi-dog-care', 'Công thức cân bằng đạm thịt cừu và gạo lứt giúp tiêu hóa khỏe, hạn chế dị ứng da.', 'DOG', 'ADULT', true, ARRAY['GRAIN']::text[], 'Thịt cừu, gạo lứt, dầu cá hồi, prebiotic', 'FOOD-DOG-2KG', 'Túi 2kg', 265000, 40, '/images/photo-f31382266-500.jpg'),
      ('hat-cho-meo', 'Hạt Cá Hồi & Gà Tươi Cho Mèo Mochi Cat', 'hat-ca-hoi-ga-tuoi-cho-meo-mochi-cat', 'Giàu Omega-3 từ cá hồi giúp mèo mượt lông, giảm búi lông và bảo vệ đường tiết niệu.', 'CAT', 'ADULT', true, ARRAY['FISH', 'CHICKEN']::text[], 'Cá hồi Na Uy, thịt gà, taurine, chất xơ tự nhiên', 'FOOD-CAT-15KG', 'Túi 1.5kg', 235000, 38, '/images/photo-f68608952-500.jpg'),
      ('pate', 'Pate Cá Ngừ & Bí Đỏ Mềm Mịn Mochi Tin', 'pate-ca-ngu-bi-do-mem-min-mochi-tin', 'Pate tươi đóng lon giữ trọn hương vị cá ngừ đại dương, cấp nước tốt cho chó mèo biếng uống.', 'ALL', 'ALL', true, ARRAY['FISH']::text[], 'Cá ngừ, bí đỏ, nước dùng cá, taurine', 'PATE-TUNA-400', 'Lon 400g', 45000, 80, '/images/photo-f68608952-500.jpg'),
      ('banh-thuong', 'Bánh Thưởng Xương Sữa & Gà Mochi Biscuit', 'banh-thuong-xuong-sua-ga-mochi-biscuit', 'Bánh quy giòn vị sữa non và ức gà ít béo, thích hợp dùng thưởng khi huấn luyện bé.', 'DOG', 'ALL', true, ARRAY['CHICKEN', 'DAIRY']::text[], 'Bột yến mạch, ức gà sấy, sữa tách béo', 'TRT-BONE-200', 'Hũ 200g', 75000, 55, '/images/photo-f31382266-500.jpg'),
      ('cat-ve-sinh', 'Cát Đậu Nành Khử Mùi Nhanh Mochi Tofu', 'cat-dau-nanh-khu-mui-nhanh-mochi-tofu', 'Cát vệ sinh từ bã đậu nành tự nhiên, vón cục trong 3 giây, không bụi và xả được bồn cầu.', 'CAT', 'ALL', false, ARRAY['SOY']::text[], 'Bã đậu nành tự nhiên, than hoạt tính', 'LIT-TOFU-6L', 'Túi 6L (2.5kg)', 115000, 60, '/images/photo-f68608952-500.jpg'),
      ('day-dat', 'Bộ Vòng Cổ Kèm Dây Dắt Đệm Êm Mochi Walk', 'bo-vong-co-kem-day-dat-dem-em-mochi-walk', 'Dây dắt dù dệt mật độ cao kèm vòng cổ có chuông và lớp đệm thoáng khí chống siết cổ.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Dù nylon dệt, khóa hợp kim kẽm, đệm lưới', 'LSH-WALK-M', 'Size M (Dây 1.5m)', 145000, 32, '/images/photo-f31406612-500.jpg')
  ) AS t(cat_slug, name, slug, description, species, age_group, is_consumable, allergens, ingredients, sku, variant_name, price, stock_qty, image_url)
),
ins_products AS (
  INSERT INTO products (
    category_id, brand_id, name, slug, description,
    target_species, target_age_group, is_consumable, allergen_tags, ingredients, status
  )
  SELECT
    c.id, b.id, s.name, s.slug, s.description,
    s.species, s.age_group, s.is_consumable, s.allergens, s.ingredients, 'ACTIVE'
  FROM seed_products s
  JOIN categories c ON c.slug = s.cat_slug
  CROSS JOIN b
  ON CONFLICT (slug) DO NOTHING
  RETURNING id, slug
)
INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, s.sku, s.variant_name, s.price, s.stock_qty
FROM seed_products s
JOIN products p ON p.slug = s.slug
ON CONFLICT (sku) DO NOTHING;

INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, s.image_url, 0
FROM (
  VALUES
    ('the-ten-khac-laser-hinh-xuong-mochi', '/images/photo-f31382266-500.jpg'),
    ('ao-thun-cotton-mochi-paw-thoang-mat', '/images/photo-f31406612-500.jpg'),
    ('sua-tam-thao-moc-duong-long-mochi-spa', '/images/photo-f59315584-500.jpg'),
    ('tru-cao-mong-kem-bong-lan-mochi-play', '/images/photo-f68608952-500.jpg'),
    ('vong-co-nho-gay-phong-ve-ran-mochi-shield', '/images/photo-f31382266-500.jpg'),
    ('nha-vai-am-ap-mochi-cozy-house', '/images/photo-f68608952-500.jpg'),
    ('hat-dinh-duong-cho-cho-mochi-dog-care', '/images/photo-f31382266-500.jpg'),
    ('hat-ca-hoi-ga-tuoi-cho-meo-mochi-cat', '/images/photo-f68608952-500.jpg'),
    ('pate-ca-ngu-bi-do-mem-min-mochi-tin', '/images/photo-f68608952-500.jpg'),
    ('banh-thuong-xuong-sua-ga-mochi-biscuit', '/images/photo-f31382266-500.jpg'),
    ('cat-dau-nanh-khu-mui-nhanh-mochi-tofu', '/images/photo-f68608952-500.jpg'),
    ('bo-vong-co-kem-day-dat-dem-em-mochi-walk', '/images/photo-f31406612-500.jpg')
) AS s(slug, image_url)
JOIN products p ON p.slug = s.slug
WHERE NOT EXISTS (
  SELECT 1 FROM product_images pi WHERE pi.product_id = p.id
);

COMMIT;
