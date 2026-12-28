-- Seed 6 categories (root + child hierarchy), 6 brands, 50 active products,
-- 70 variants, product images, and initial IMPORT inventory movements.

INSERT INTO categories (parent_id, name, slug) VALUES
    (NULL, 'Thức ăn thú cưng', 'thuc-an-thu-cung'),
    (NULL, 'Chăm sóc & Vệ sinh', 'cham-soc-ve-sinh'),
    (NULL, 'Phụ kiện & Đồ chơi', 'phu-kien-do-choi');

INSERT INTO categories (parent_id, name, slug)
SELECT c.id, v.name, v.slug
FROM (VALUES
    ('thuc-an-thu-cung', 'Thức ăn cho chó', 'thuc-an-cho-cho'),
    ('thuc-an-thu-cung', 'Thức ăn cho mèo', 'thuc-an-cho-meo'),
    ('cham-soc-ve-sinh', 'Sữa tắm & Dưỡng lông', 'sua-tam-duong-long')
) AS v(parent_slug, name, slug)
JOIN categories c ON c.slug = v.parent_slug;

INSERT INTO brands (name, logo_url) VALUES
    ('Royal Canin', '/images/photo-f31382266.jpg'),
    ('SmartHeart', '/images/photo-f68608952-960.jpg'),
    ('Whiskas', '/images/photo-f31406612.jpg'),
    ('Me-O', '/images/photo-f75144721.jpg'),
    ('SOS', '/images/photo-f59315584-1280.jpg'),
    ('Mochi Pet Studio', '/images/photo-f31382266.jpg');

WITH seed_products (
    category_slug,
    brand_name,
    name,
    slug,
    description,
    target_species,
    target_age_group,
    is_consumable,
    allergen_tags,
    ingredients
) AS (
    VALUES
    -- 1..14: Thức ăn cho chó (14 sản phẩm)
    ('thuc-an-cho-cho', 'Royal Canin', 'Hạt Royal Canin Poodle Adult', 'hat-royal-canin-poodle-adult',
     'Thức ăn hạt khô chuyên biệt cho chó Poodle trưởng thành giúp duy trì độ xoăn mượt của bộ lông và bảo vệ sức khỏe răng miệng.',
     'DOG', 'ADULT', TRUE, ARRAY['CHICKEN', 'GRAIN', 'SOY', 'EGG']::text[],
     'Protein gia cầm, bắp, gạo, mỡ động vật, dầu cá hồi, dầu đậu nành, vitamin và khoáng chất.'),

    ('thuc-an-cho-cho', 'Royal Canin', 'Hạt Royal Canin Mini Puppy', 'hat-royal-canin-mini-puppy',
     'Công thức dinh dưỡng giàu năng lượng cho chó con giống nhỏ từ 2 đến 10 tháng tuổi, hỗ trợ đề kháng và tiêu hóa khỏe mạnh.',
     'DOG', 'PUPPY_KITTEN', TRUE, ARRAY['CHICKEN', 'GRAIN', 'DAIRY', 'SOY']::text[],
     'Thịt gà khử nước, gạo, bắp, protein sữa, dầu cá, chất xơ prebiotic FOS.'),

    ('thuc-an-cho-cho', 'Royal Canin', 'Hạt Royal Canin Maxi Adult', 'hat-royal-canin-maxi-adult',
     'Hạt khô cân bằng dưỡng chất cho chó giống lớn trên 26kg, bổ sung glucosamine bảo vệ xương khớp.',
     'DOG', 'ADULT', TRUE, ARRAY['CHICKEN', 'PORK', 'GRAIN', 'FISH']::text[],
     'Protein gia cầm, thịt heo khử nước, lúa mì, dầu cá, sụn thủy phân.'),

    ('thuc-an-cho-cho', 'Royal Canin', 'Hạt Royal Canin Medium Ageing 10+', 'hat-royal-canin-medium-ageing-10',
     'Dinh dưỡng chống oxy hóa cho chó lớn tuổi trên 10 tuổi, giảm áp lực thận và duy trì sự linh hoạt.',
     'DOG', 'SENIOR', TRUE, ARRAY['CHICKEN', 'GRAIN', 'FISH']::text[],
     'Gạo, thịt gà khử nước, yến mạch, dầu cá giàu EPA/DHA, chiết xuất cúc vạn thọ.'),

    ('thuc-an-cho-cho', 'SmartHeart', 'Hạt SmartHeart Vị Bò Nướng Cho Chó Trưởng Thành', 'hat-smartheart-vi-bo-nuong-cho-cho',
     'Hạt giòn thơm vị thịt bò nướng giúp chó ăn ngon miệng, cung cấp omega 3 & 6 cho làn da khỏe mạnh.',
     'DOG', 'ADULT', TRUE, ARRAY['BEEF', 'GRAIN', 'SOY', 'CHICKEN']::text[],
     'Bột thịt bò, bột phụ phẩm gia cầm, ngô, cám gạo, dầu đậu nành, vitamin E.'),

    ('thuc-an-cho-cho', 'SmartHeart', 'Hạt SmartHeart Gold Puppy Vị Gà & Trứng', 'hat-smartheart-gold-puppy-ga-trung',
     'Dòng cao cấp dành cho chó con đang phát triển, bổ sung sữa non và DHA từ dầu cá biển.',
     'DOG', 'PUPPY_KITTEN', TRUE, ARRAY['CHICKEN', 'EGG', 'DAIRY', 'GRAIN']::text[],
     'Thịt gà, bột trứng nguyên quả, sữa tách béo, gạo lứt, dầu cá biển.'),

    ('thuc-an-cho-cho', 'SmartHeart', 'Pate SmartHeart Thịt Cừu & Gạo Cho Chó', 'pate-smartheart-thit-cuu-gao-cho-cho',
     'Pate mềm mịn hương thịt cừu thơm ngon, dễ tiêu hóa cho chó kén ăn hoặc chó lớn tuổi.',
     'DOG', 'ALL', TRUE, ARRAY['LAMB', 'GRAIN']::text[],
     'Thịt cừu, gan cừu, gạo trắng, nước dùng hầm xương, taurine và kẽm.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Hạt Mochi Grain-Free Cá Hồi & Khoai Lang Cho Chó', 'hat-mochi-grain-free-ca-hoi-khoai-lang-cho',
     'Công thức không ngũ cốc, không thịt gà, phù hợp cho chó có cơ địa nhạy cảm hoặc dị ứng đạm gia cầm.',
     'DOG', 'ADULT', TRUE, ARRAY['FISH']::text[],
     'Cá hồi Na Uy tươi, khoai lang mật, đậu Hà Lan, dầu hạt lanh, men vi sinh.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Pate Mochi Thịt Bò Hầm Rau Củ Cho Chó', 'pate-mochi-thit-bo-ham-rau-cu-cho-cho',
     'Pate tươi chế biến từ thịt bò nạc và cà rốt, bí đỏ, không chất bảo quản nhân tạo.',
     'DOG', 'ALL', TRUE, ARRAY['BEEF']::text[],
     'Thịt bò nạc, cà rốt, bí đỏ, dầu ô liu, canxi tự nhiên.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Xương Gặm Sạch Răng Vị Bạc Hà Mochi', 'xuong-gam-sach-rang-vi-bac-ha-mochi',
     'Thanh gặm hình sao giúp làm sạch mảng bám, thơm miệng và giảm stress cho chó mọi lứa tuổi.',
     'DOG', 'ALL', TRUE, ARRAY['GRAIN']::text[],
     'Tinh bột gạo, bột yến mạch, chiết xuất bạc hà, glycerin thực vật.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Bánh Thưởng Sấy Lạnh Ức Gà Mochi Cho Chó', 'banh-thuong-say-lanh-uc-ga-mochi-cho',
     'Ức gà nguyên chất sấy thăng hoa giữ trọn dinh dưỡng, dùng huấn luyện và thưởng cho cún cưng.',
     'DOG', 'ALL', TRUE, ARRAY['CHICKEN']::text[],
     '100% ức gà tươi chọn lọc.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Bánh Thưởng Thịt Cừu Viên Mềm Cho Chó Lớn Tuổi', 'banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi',
     'Viên thưởng mềm dễ nhai, bổ sung nghệ và chondroitin hỗ trợ khớp cho chó cao tuổi.',
     'DOG', 'SENIOR', TRUE, ARRAY['LAMB']::text[],
     'Thịt cừu tươi, khoai tây, tinh bột sắn, bột nghệ, chondroitin.'),

    ('thuc-an-cho-cho', 'SmartHeart', 'Pate SmartHeart Thịt Heo & Gan Cho Chó Con', 'pate-smartheart-thit-heo-gan-cho-cho-con',
     'Thức ăn ướt giàu sắt và đạm động vật, kích thích vị giác cho chó con tập ăn dặm.',
     'DOG', 'PUPPY_KITTEN', TRUE, ARRAY['PORK']::text[],
     'Thịt heo, gan heo, nước dùng tự nhiên, dầu thực vật, vitamin A & D3.'),

    ('thuc-an-cho-cho', 'Mochi Pet Studio', 'Sữa Bột Dinh Dưỡng Mochi Puppy Milk', 'sua-bot-dinh-duong-mochi-puppy-milk',
     'Sữa thay thế sữa mẹ ít lactose, bổ sung taurine và canxi giúp chó con tăng cân đều.',
     'DOG', 'PUPPY_KITTEN', TRUE, ARRAY['DAIRY', 'SOY']::text[],
     'Bột whey ít lactose, đạm đậu nành tinh chế, dầu thực vật, taurine, DHA.'),

    -- 15..28: Thức ăn cho mèo (14 sản phẩm)
    ('thuc-an-cho-meo', 'Royal Canin', 'Hạt Royal Canin Indoor 27 Cho Mèo Nuôi Trong Nhà', 'hat-royal-canin-indoor-27-meo-trong-nha',
     'Kiểm soát mùi phân và hỗ trợ đào thải búi lông tự nhiên cho mèo trưởng thành sống trong nhà.',
     'CAT', 'ADULT', TRUE, ARRAY['CHICKEN', 'GRAIN', 'SOY']::text[],
     'Protein gia cầm, gạo, lúa mì, bắp, chất xơ psyllium, dầu đậu nành.'),

    ('thuc-an-cho-meo', 'Royal Canin', 'Hạt Royal Canin Kitten 36 Cho Mèo Con', 'hat-royal-canin-kitten-36-meo-con',
     'Hạt nhỏ dễ nhai với phức hợp chống oxy hóa và đạm L.I.P dễ hấp thu cho mèo con dưới 12 tháng.',
     'CAT', 'PUPPY_KITTEN', TRUE, ARRAY['CHICKEN', 'GRAIN', 'FISH', 'EGG']::text[],
     'Protein gia cầm, gạo, bột trứng, dầu cá, men bia, prebiotic MOS.'),

    ('thuc-an-cho-meo', 'Royal Canin', 'Hạt Royal Canin British Shorthair Adult', 'hat-royal-canin-british-shorthair-adult',
     'Thiết kế hạt hình bán nguyệt đặc biệt cho cấu trúc hàm mèo Anh lông ngắn, hỗ trợ tim mạch và cơ bắp.',
     'CAT', 'ADULT', TRUE, ARRAY['CHICKEN', 'GRAIN', 'FISH', 'SEAFOOD']::text[],
     'Protein gia cầm, gạo, dầu cá, dầu nhuyễn thể, L-carnitine, taurine.'),

    ('thuc-an-cho-meo', 'Royal Canin', 'Hạt Royal Canin Ageing 12+ Cho Mèo Cao Tuổi', 'hat-royal-canin-ageing-12-meo-cao-tuoi',
     'Hạt nhân mềm bên trong dễ nhai, hàm lượng phốt pho tối ưu giúp bảo vệ chức năng thận cho mèo trên 12 tuổi.',
     'CAT', 'SENIOR', TRUE, ARRAY['CHICKEN', 'GRAIN', 'FISH']::text[],
     'Gạo, bắp, protein gia cầm, dầu cá, chiết xuất trà xanh, glucosamine.'),

    ('thuc-an-cho-meo', 'Whiskas', 'Hạt Whiskas Vị Cá Ngừ Cho Mèo Trưởng Thành', 'hat-whiskas-vi-ca-ngu-meo-truong-thanh',
     'Hạt nhân kem thơm ngon kết hợp vị cá ngừ đại dương giàu omega 3 giúp lông mèo bóng mượt.',
     'CAT', 'ADULT', TRUE, ARRAY['FISH', 'GRAIN', 'SOY']::text[],
     'Cá ngừ, ngũ cốc nguyên hạt, bột đậu nành, dầu cọ, taurine, vitamin E.'),

    ('thuc-an-cho-meo', 'Whiskas', 'Hạt Whiskas Junior Vị Cá Biển & Sữa Cho Mèo Con', 'hat-whiskas-junior-ca-bien-sua-meo-con',
     'Bổ sung canxi, phốt pho và sữa cho mèo con từ 2 đến 12 tháng phát triển khung xương chắc khỏe.',
     'CAT', 'PUPPY_KITTEN', TRUE, ARRAY['FISH', 'SEAFOOD', 'DAIRY', 'GRAIN']::text[],
     'Cá biển, bột tôm, bột sữa tách béo, bắp, gạo, taurine.'),

    ('thuc-an-cho-meo', 'Whiskas', 'Pate Whiskas Túi 80g Vị Cá Thu & Cá Ngừ', 'pate-whiskas-tui-80g-ca-thu-ca-ngu',
     'Sốt cá thu cá ngừ đậm đà cấp nước tốt cho mèo, hạn chế nguy cơ sỏi tiết niệu.',
     'CAT', 'ALL', TRUE, ARRAY['FISH']::text[],
     'Cá thu, cá ngừ, nước dùng cá, chất làm đặc tự nhiên, vitamin B1 & E.'),

    ('thuc-an-cho-meo', 'Me-O', 'Hạt Me-O Vị Hải Sản Cho Mèo Trưởng Thành', 'hat-me-o-vi-hai-san-meo-truong-thanh',
     'Cân bằng natri thấp giúp bảo vệ thận, bổ sung taurine nuôi dưỡng thị lực sắc bén cho mèo.',
     'CAT', 'ADULT', TRUE, ARRAY['SEAFOOD', 'FISH', 'GRAIN', 'SOY']::text[],
     'Bột cá biển, bột tôm cua, bắp, gạo, bột đậu nành, vitamin C & taurine.'),

    ('thuc-an-cho-meo', 'Me-O', 'Súp Thưởng Me-O Creamy Treats Vị Cá Ngừ & Sò Điệp', 'sup-thuong-me-o-creamy-ca-ngu-so-diep',
     'Súp kem mịn dễ liếm, giúp gắn kết với mèo và bổ sung độ ẩm tức thì sau khi vận động.',
     'CAT', 'ALL', TRUE, ARRAY['FISH', 'SEAFOOD']::text[],
     'Cá ngừ, sò điệp, tinh bột biến tính, dầu cá, taurine.'),

    ('thuc-an-cho-meo', 'Me-O', 'Pate Me-O Vị Gà & Gan Cho Mèo Con', 'pate-me-o-vi-ga-gan-meo-con',
     'Pate nhuyễn mịn dễ tiêu hóa cho mèo con cai sữa, giàu đạm gà và khoáng chất.',
     'CAT', 'PUPPY_KITTEN', TRUE, ARRAY['CHICKEN']::text[],
     'Thịt gà, gan gà, nước hầm, dầu hướng dương, vitamin E và taurine.'),

    ('thuc-an-cho-meo', 'Mochi Pet Studio', 'Hạt Mochi Grain-Free Thịt Vịt & Cá Tuyết Cho Mèo', 'hat-mochi-grain-free-thit-vit-ca-tuyet-meo',
     'Công thức không ngũ cốc, ít gây kích ứng tiêu hóa, giàu đạm động vật tự nhiên cho mèo nhạy cảm.',
     'CAT', 'ADULT', TRUE, ARRAY['FISH']::text[],
     'Thịt vịt khử nước, cá tuyết, đậu gà, khoai lang, nam việt quất.'),

    ('thuc-an-cho-meo', 'Mochi Pet Studio', 'Pate Mochi Cá Hồi Tươi & Bí Đỏ Cho Mèo', 'pate-mochi-ca-hoi-tuoi-bi-do-meo',
     'Pate nấu chậm từ phi lê cá hồi và bí đỏ giúp đẹp lông và hỗ trợ tiêu hóa.',
     'CAT', 'ALL', TRUE, ARRAY['FISH']::text[],
     'Phi lê cá hồi, bí đỏ hấp, nước dùng cá, taurine.'),

    ('thuc-an-cho-meo', 'Mochi Pet Studio', 'Súp Thưởng Mochi Ức Gà & Trứng Cút Sấy Nhuyễn', 'sup-thuong-mochi-uc-ga-trung-cut',
     'Súp thưởng giàu đạm động vật, thích hợp trộn cùng hạt khô để kích thích mèo biếng ăn.',
     'CAT', 'ALL', TRUE, ARRAY['CHICKEN', 'EGG']::text[],
     'Ức gà, lòng đỏ trứng cút, nước hầm gà, prebiotic.'),

    ('thuc-an-cho-meo', 'Mochi Pet Studio', 'Gel Dinh Dưỡng Tiêu Búi Lông Mochi Hairball Care', 'gel-dinh-duong-tieu-bui-long-mochi',
     'Gel mạch nha hỗ trợ bôi trơn đường ruột, đẩy búi lông ra ngoài nhẹ nhàng cho mèo lông dài và mèo lớn tuổi.',
     'CAT', 'SENIOR', TRUE, ARRAY['GRAIN']::text[],
     'Chiết xuất mạch nha, dầu hạt lanh, chất xơ táo, vitamin E.'),

    -- 29..32: Thức ăn & Bổ sung chung (4 sản phẩm)
    ('thuc-an-thu-cung', 'Mochi Pet Studio', 'Men Vi Sinh Tiêu Hóa Mochi Probiotic Gut Care', 'men-vi-sinh-tieu-hoa-mochi-probiotic',
     'Bột men vi sinh chứa 5 tỷ lợi khuẩn giúp cân bằng hệ vi sinh đường ruột và giảm mùi phân cho cả chó và mèo.',
     'ALL', 'ALL', TRUE, ARRAY[]::text[],
     'Bacillus subtilis, Lactobacillus acidophilus, chất xơ hòa tan inulin.'),

    ('thuc-an-thu-cung', 'Mochi Pet Studio', 'Dầu Cá Hồi Na Uy Ép Lạnh Mochi Omega Booster', 'dau-ca-hoi-na-uy-ep-lanh-mochi-omega',
     'Tinh dầu cá hồi nguyên chất bổ sung EPA & DHA giúp giảm rụng lông và tăng đề kháng da cho chó mèo.',
     'ALL', 'ALL', TRUE, ARRAY['FISH']::text[],
     '100% dầu cá hồi Na Uy ép lạnh tinh khiết, vitamin E tự nhiên.'),

    ('thuc-an-thu-cung', 'Mochi Pet Studio', 'Viên Nhai Bổ Sung Canxi & Vitamin D3 Mochi Bone', 'vien-nhai-bo-sung-canxi-vitamin-d3-mochi',
     'Hỗ trợ phát triển hệ xương răng chắc khỏe cho thú cưng đang lớn và thú cưng cao tuổi.',
     'ALL', 'PUPPY_KITTEN', TRUE, ARRAY['DAIRY']::text[],
     'Canxi lactat, đạm sữa thủy phân, vitamin D3, phốt pho.'),

    ('thuc-an-thu-cung', 'Mochi Pet Studio', 'Bột Thịt Bò Sấy Lạnh Rắc Cơm Mochi Topper', 'bot-thit-bo-say-lanh-rac-com-mochi',
     'Gia vị rắc hạt 100% thịt bò nguyên chất giúp cải thiện khẩu vị cho chó mèo kén ăn.',
     'ALL', 'SENIOR', TRUE, ARRAY['BEEF']::text[],
     '100% thịt thăn bò sấy thăng hoa nghiền mịn.'),

    -- 33..40: Sữa tắm & Dưỡng lông (8 sản phẩm)
    ('sua-tam-duong-long', 'SOS', 'Sữa Tắm SOS Đỏ Chuyên Dụng Cho Chó Lông Nâu Đỏ', 'sua-tam-sos-do-cho-long-nau-do',
     'Giữ màu lông nâu đỏ rực rỡ, làm sạch sâu dịu nhẹ và lưu hương hoa cỏ dễ chịu suốt nhiều ngày.',
     'DOG', 'ALL', FALSE, ARRAY[]::text[],
     'Chiết xuất hoa trà, vitamin B5, glycerin dưỡng ẩm, tinh dầu thiên nhiên.'),

    ('sua-tam-duong-long', 'SOS', 'Sữa Tắm SOS Trắng Làm Sáng Lông Cho Chó Mèo', 'sua-tam-sos-trang-lam-sang-long',
     'Loại bỏ vết ố vàng trên lông trắng của Poodle, Samoyed và mèo Ba Tư mà không gây khô da.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Chiết xuất lô hội, protein tơ tằm, vitamin E, hoạt chất làm sạch dịu nhẹ.'),

    ('sua-tam-duong-long', 'SOS', 'Sữa Tắm SOS Xanh Dương Làm Mềm Mượt Lông Dài', 'sua-tam-sos-xanh-duong-mem-muot-long-dai',
     'Giảm xơ rối, hỗ trợ chải lông dễ dàng và hạn chế gãy rụng cho chó mèo lông dài.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Tinh dầu jojoba, collagen thủy phân, provitamin B5.'),

    ('sua-tam-duong-long', 'SOS', 'Sữa Tắm SOS Xanh Lá Ngừa Ve Rận & Viêm Da', 'sua-tam-sos-xanh-la-ngua-ve-ran',
     'Làm dịu vùng da mẩn ngứa, hỗ trợ loại bỏ ve bọ chét bằng tinh dầu tự nhiên an toàn.',
     'DOG', 'ADULT', FALSE, ARRAY[]::text[],
     'Tinh dầu sả chanh, tràm trà, chiết xuất cúc La Mã.'),

    ('sua-tam-duong-long', 'SOS', 'Sữa Tắm SOS Hồng Tạo Phồng Cho Chó Poodle & Bichon', 'sua-tam-sos-hong-tao-phong-poodle',
     'Giúp sợi lông bồng bềnh tự nhiên, giữ nếp cắt tỉa lâu hơn sau khi spa.',
     'DOG', 'ADULT', FALSE, ARRAY[]::text[],
     'Protein lúa mì thủy phân, tinh dầu hoa hồng, vitamin E.'),

    ('sua-tam-duong-long', 'Mochi Pet Studio', 'Sữa Tắm Khô Bọt Tuyết Mochi Không Cần Xả Nước', 'sua-tam-kho-bot-tuyet-mochi',
     'Làm sạch nhanh chân, bụng và khử mùi hôi cho chó mèo sau khi đi dạo hoặc mới tiêm phòng.',
     'ALL', 'PUPPY_KITTEN', FALSE, ARRAY[]::text[],
     'Nước tinh khiết, chiết xuất yến mạch, hoa cúc, tinh chất khử mùi thực vật.'),

    ('sua-tam-duong-long', 'Mochi Pet Studio', 'Xịt Dưỡng Lông Chống Rối Mochi Silk Mist', 'xit-duong-long-chong-roi-mochi-silk-mist',
     'Xịt dưỡng cấp ẩm tức thì trước khi chải lông, giảm tĩnh điện và giúp lông óng ả.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Tinh dầu argan, keratin thực vật, nước hoa hồng.'),

    ('sua-tam-duong-long', 'Mochi Pet Studio', 'Dầu Xả Phục Hồi Lông Hư Tổn Mochi Botanical', 'dau-xa-phuc-hoi-long-mochi-botanical',
     'Dầu xả chuyên sâu dành cho thú cưng da nhạy cảm hoặc lông khô xơ sau khi nhuộm tỉa.',
     'ALL', 'ADULT', FALSE, ARRAY[]::text[],
     'Bơ hạt mỡ, dầu dừa ép lạnh, vitamin B5.'),

    -- 41..44: Chăm sóc & Vệ sinh (4 sản phẩm)
    ('cham-soc-ve-sinh', 'Mochi Pet Studio', 'Cát Đậu Nành Mochi Tofu Vón Cục Nhanh Hương Trà Xanh', 'cat-dau-nanh-mochi-tofu-tra-xanh',
     'Cát vệ sinh từ bã đậu nành tự nhiên, ít bụi 99%, khử mùi amoniac hiệu quả và xả bồn cầu được.',
     'CAT', 'ALL', FALSE, ARRAY[]::text[],
     'Bã đậu nành thực vật, tinh bột ngô, tinh chất trà xanh khử mùi.'),

    ('cham-soc-ve-sinh', 'Mochi Pet Studio', 'Dung Dịch Vệ Sinh Tai Chó Mèo Mochi Ear Care', 'dung-dich-ve-sinh-tai-mochi-ear-care',
     'Làm sạch ráy tai nhẹ nhàng, giảm mùi hôi và ngừa viêm tai do ẩm ướt.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Chiết xuất cây phỉ, lô hội, axit lactic dịu nhẹ.'),

    ('cham-soc-ve-sinh', 'Mochi Pet Studio', 'Khăn Ướt Lau Mắt Mũi Khử Mùi Mochi 100 Tờ', 'khan-uot-lau-mat-mui-mochi-100-to',
     'Khăn ướt không cồn, không hương liệu hóa học, an toàn lau vùng mắt, miệng và bàn chân thú cưng.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Vải không dệt mềm mịn, nước RO, chiết xuất cúc La Mã.'),

    ('cham-soc-ve-sinh', 'Mochi Pet Studio', 'Xịt Khử Khuẩn & Khử Mùi Chuồng Trại Mochi Nano', 'xit-khu-khuan-khu-mui-chuong-trai-mochi',
     'Phân hủy phân tử gây mùi nước tiểu và giữ không gian sống của thú cưng sạch thoáng.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     'Enzyme sinh học thực vật, tinh dầu bạc hà, nước tinh khiết.'),

    -- 45..50: Phụ kiện & Đồ chơi (6 sản phẩm)
    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Bát Ăn Đôi Inox Đế Nhựa Chống Trượt Mochi', 'bat-an-doi-inox-chong-truot-mochi',
     'Bát ăn và uống nước inox 304 dễ tháo rời vệ sinh, chân đế cao su chống lật đổ.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     NULL),

    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Lược Chải Lông Rụng Tự Đẩy Lông Mochi Brush', 'luoc-chai-long-rung-tu-day-long-mochi',
     'Đầu kim thép bọc hạt nhựa massage êm ái, nút bấm đẩy gọn lớp lông rụng chỉ với một chạm.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     NULL),

    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Bóng Cao Su Nhồi Thức Ăn Tương Tác Cho Chó', 'bong-cao-su-nhoi-thuc-an-cho-cho',
     'Đồ chơi cao su thiên nhiên siêu bền giúp chó giảm buồn chán và rèn luyện trí thông minh.',
     'DOG', 'ADULT', FALSE, ARRAY[]::text[],
     NULL),

    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Cần Câu Mèo Gắn Lông Vũ & Chuông Nhỏ Mochi', 'can-cau-meo-gan-long-vu-mochi',
     'Kích thích bản năng săn mồi và vận động mỗi ngày cho mèo nuôi trong nhà.',
     'CAT', 'ALL', FALSE, ARRAY[]::text[],
     NULL),

    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Dây Dắt Yếm Thoáng Khí Phản Quang Cho Chó Mèo', 'day-dat-yem-thoang-khi-phan-quang-mochi',
     'Thiết kế lưới 3D thoáng khí không siết cổ, có dải phản quang an toàn khi dạo phố buổi tối.',
     'ALL', 'ALL', FALSE, ARRAY[]::text[],
     NULL),

    ('phu-kien-do-choi', 'Mochi Pet Studio', 'Đệm Nằm Mùa Hè Vải Lanh Mát Lưng Mochi Cushion', 'dem-nam-mua-he-vai-lanh-mochi-cushion',
     'Đệm êm ái nâng đỡ cột sống cho thú cưng, vỏ đệm tháo khóa kéo giặt máy tiện lợi.',
     'ALL', 'SENIOR', FALSE, ARRAY[]::text[],
     NULL)
)
INSERT INTO products (
    category_id,
    brand_id,
    name,
    slug,
    description,
    target_species,
    target_age_group,
    is_consumable,
    allergen_tags,
    ingredients,
    status
)
SELECT
    c.id,
    b.id,
    s.name,
    s.slug,
    s.description,
    s.target_species,
    s.target_age_group,
    s.is_consumable,
    s.allergen_tags,
    s.ingredients,
    'ACTIVE'
FROM seed_products s
JOIN categories c ON c.slug = s.category_slug
JOIN brands b ON b.name = s.brand_name;

WITH seed_variants (product_slug, sku, name, price, stock_qty) AS (
    VALUES
    -- 20 sản phẩm đầu mỗi sản phẩm 2 biến thể = 40 biến thể
    ('hat-royal-canin-poodle-adult', 'MOCHI-001', 'Túi 500g', 165000, 35),
    ('hat-royal-canin-poodle-adult', 'MOCHI-002', 'Túi 1.5kg', 445000, 20),
    ('hat-royal-canin-mini-puppy', 'MOCHI-003', 'Túi 800g', 225000, 28),
    ('hat-royal-canin-mini-puppy', 'MOCHI-004', 'Túi 2kg', 520000, 14),
    ('hat-royal-canin-maxi-adult', 'MOCHI-005', 'Túi 4kg', 790000, 12),
    ('hat-royal-canin-maxi-adult', 'MOCHI-006', 'Bao 15kg', 2450000, 4),
    ('hat-royal-canin-medium-ageing-10', 'MOCHI-007', 'Túi 3kg', 690000, 10),
    ('hat-royal-canin-medium-ageing-10', 'MOCHI-008', 'Bao 15kg', 2650000, 3),
    ('hat-smartheart-vi-bo-nuong-cho-cho', 'MOCHI-009', 'Túi 1.5kg', 125000, 40),
    ('hat-smartheart-vi-bo-nuong-cho-cho', 'MOCHI-010', 'Bao 10kg', 680000, 16),
    ('hat-smartheart-gold-puppy-ga-trung', 'MOCHI-011', 'Túi 1kg', 145000, 32),
    ('hat-smartheart-gold-puppy-ga-trung', 'MOCHI-012', 'Túi 3kg', 390000, 18),
    ('hat-mochi-grain-free-ca-hoi-khoai-lang-cho', 'MOCHI-013', 'Túi 1.5kg', 320000, 22),
    ('hat-mochi-grain-free-ca-hoi-khoai-lang-cho', 'MOCHI-014', 'Túi 5kg', 950000, 9),
    ('xuong-gam-sach-rang-vi-bac-ha-mochi', 'MOCHI-015', 'Gói 120g (6 thanh)', 65000, 45),
    ('xuong-gam-sach-rang-vi-bac-ha-mochi', 'MOCHI-016', 'Hộp 360g (18 thanh)', 175000, 20),
    ('banh-thuong-say-lanh-uc-ga-mochi-cho', 'MOCHI-017', 'Hũ 80g', 95000, 30),
    ('banh-thuong-say-lanh-uc-ga-mochi-cho', 'MOCHI-018', 'Hũ 200g', 210000, 15),
    ('hat-royal-canin-indoor-27-meo-trong-nha', 'MOCHI-019', 'Túi 400g', 135000, 38),
    ('hat-royal-canin-indoor-27-meo-trong-nha', 'MOCHI-020', 'Túi 2kg', 540000, 17),
    ('hat-royal-canin-kitten-36-meo-con', 'MOCHI-021', 'Túi 400g', 145000, 34),
    ('hat-royal-canin-kitten-36-meo-con', 'MOCHI-022', 'Túi 2kg', 565000, 19),
    ('hat-royal-canin-british-shorthair-adult', 'MOCHI-023', 'Túi 2kg', 590000, 16),
    ('hat-royal-canin-british-shorthair-adult', 'MOCHI-024', 'Túi 4kg', 1120000, 8),
    ('hat-whiskas-vi-ca-ngu-meo-truong-thanh', 'MOCHI-025', 'Túi 1.2kg', 118000, 42),
    ('hat-whiskas-vi-ca-ngu-meo-truong-thanh', 'MOCHI-026', 'Túi 3kg', 275000, 24),
    ('hat-me-o-vi-hai-san-meo-truong-thanh', 'MOCHI-027', 'Túi 1.2kg', 115000, 39),
    ('hat-me-o-vi-hai-san-meo-truong-thanh', 'MOCHI-028', 'Túi 7kg', 595000, 11),
    ('sup-thuong-me-o-creamy-ca-ngu-so-diep', 'MOCHI-029', 'Gói 4 tuýp (60g)', 38000, 60),
    ('sup-thuong-me-o-creamy-ca-ngu-so-diep', 'MOCHI-030', 'Hộp 20 tuýp (300g)', 175000, 25),
    ('hat-mochi-grain-free-thit-vit-ca-tuyet-meo', 'MOCHI-031', 'Túi 1.5kg', 340000, 21),
    ('hat-mochi-grain-free-thit-vit-ca-tuyet-meo', 'MOCHI-032', 'Túi 5kg', 990000, 7),
    ('dau-ca-hoi-na-uy-ep-lanh-mochi-omega', 'MOCHI-033', 'Chai 150ml', 185000, 26),
    ('dau-ca-hoi-na-uy-ep-lanh-mochi-omega', 'MOCHI-034', 'Chai 300ml', 330000, 13),
    ('sua-tam-sos-do-cho-long-nau-do', 'MOCHI-035', 'Chai 530ml', 115000, 32),
    ('sua-tam-sos-do-cho-long-nau-do', 'MOCHI-036', 'Can 3.8L', 520000, 4),
    ('cat-dau-nanh-mochi-tofu-tra-xanh', 'MOCHI-037', 'Túi 6L (2.5kg)', 95000, 50),
    ('cat-dau-nanh-mochi-tofu-tra-xanh', 'MOCHI-038', 'Thùng 6 túi x 6L', 540000, 14),
    ('day-dat-yem-thoang-khi-phan-quang-mochi', 'MOCHI-039', 'Size S (Dưới 5kg)', 125000, 24),
    ('day-dat-yem-thoang-khi-phan-quang-mochi', 'MOCHI-040', 'Size M (5-12kg)', 145000, 18),

    -- 30 sản phẩm còn lại mỗi sản phẩm 1 biến thể = 30 biến thể (Tổng 70 biến thể)
    ('pate-smartheart-thit-cuu-gao-cho-cho', 'MOCHI-041', 'Lon 400g', 42000, 48),
    ('pate-mochi-thit-bo-ham-rau-cu-cho-cho', 'MOCHI-042', 'Hộp 150g', 35000, 55),
    ('banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi', 'MOCHI-043', 'Túi 150g', 110000, 19),
    ('pate-smartheart-thit-heo-gan-cho-cho-con', 'MOCHI-044', 'Lon 400g', 40000, 36),
    ('sua-bot-dinh-duong-mochi-puppy-milk', 'MOCHI-045', 'Lon 300g', 215000, 16),
    ('hat-royal-canin-ageing-12-meo-cao-tuoi', 'MOCHI-046', 'Túi 2kg', 620000, 3),
    ('hat-whiskas-junior-ca-bien-sua-meo-con', 'MOCHI-047', 'Túi 1.1kg', 120000, 34),
    ('pate-whiskas-tui-80g-ca-thu-ca-ngu', 'MOCHI-048', 'Lốc 6 túi x 80g', 84000, 44),
    ('pate-me-o-vi-ga-gan-meo-con', 'MOCHI-049', 'Lon 400g', 39000, 42),
    ('pate-mochi-ca-hoi-tuoi-bi-do-meo', 'MOCHI-050', 'Lon 85g', 29000, 65),
    ('sup-thuong-mochi-uc-ga-trung-cut', 'MOCHI-051', 'Hộp 15 tuýp (225g)', 149000, 29),
    ('gel-dinh-duong-tieu-bui-long-mochi', 'MOCHI-052', 'Tuýp 120g', 165000, 23),
    ('men-vi-sinh-tieu-hoa-mochi-probiotic', 'MOCHI-053', 'Hộp 20 gói x 2g', 155000, 27),
    ('vien-nhai-bo-sung-canxi-vitamin-d3-mochi', 'MOCHI-054', 'Lọ 60 viên', 195000, 20),
    ('bot-thit-bo-say-lanh-rac-com-mochi', 'MOCHI-055', 'Hũ 100g', 135000, 24),
    ('sua-tam-sos-trang-lam-sang-long', 'MOCHI-056', 'Chai 530ml', 115000, 31),
    ('sua-tam-sos-xanh-duong-mem-muot-long-dai', 'MOCHI-057', 'Chai 530ml', 115000, 28),
    ('sua-tam-sos-xanh-la-ngua-ve-ran', 'MOCHI-058', 'Chai 530ml', 118000, 25),
    ('sua-tam-sos-hong-tao-phong-poodle', 'MOCHI-059', 'Chai 530ml', 118000, 22),
    ('sua-tam-kho-bot-tuyet-mochi', 'MOCHI-060', 'Chai tạo bọt 180ml', 145000, 30),
    ('xit-duong-long-chong-roi-mochi-silk-mist', 'MOCHI-061', 'Chai xịt 200ml', 135000, 26),
    ('dau-xa-phuc-hoi-long-mochi-botanical', 'MOCHI-062', 'Chai 400ml', 175000, 17),
    ('dung-dich-ve-sinh-tai-mochi-ear-care', 'MOCHI-063', 'Chai 120ml', 110000, 33),
    ('khan-uot-lau-mat-mui-mochi-100-to', 'MOCHI-064', 'Gói 100 tờ', 49000, 52),
    ('xit-khu-khuan-khu-mui-chuong-trai-mochi', 'MOCHI-065', 'Chai xịt 500ml', 129000, 21),
    ('bat-an-doi-inox-chong-truot-mochi', 'MOCHI-066', 'Bộ đôi 2 x 400ml', 159000, 24),
    ('luoc-chai-long-rung-tu-day-long-mochi', 'MOCHI-067', 'Bản tiêu chuẩn', 139000, 29),
    ('bong-cao-su-nhoi-thuc-an-cho-cho', 'MOCHI-068', 'Đường kính 7.5cm', 89000, 37),
    ('can-cau-meo-gan-long-vu-mochi', 'MOCHI-069', 'Cần 45cm + 2 đầu thay', 69000, 40),
    ('dem-nam-mua-he-vai-lanh-mochi-cushion', 'MOCHI-070', 'Size L (65x50cm)', 320000, 4)
)
INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, sv.sku, sv.name, sv.price, sv.stock_qty
FROM seed_variants sv
JOIN products p ON p.slug = sv.product_slug;

WITH numbered_products AS (
    SELECT id, target_species, is_consumable, ROW_NUMBER() OVER (ORDER BY id) AS rn
    FROM products
)
INSERT INTO product_images (product_id, url, sort_order)
SELECT
    np.id,
    CASE
        WHEN np.target_species = 'DOG' AND np.is_consumable THEN '/images/photo-f31382266.jpg'
        WHEN np.target_species = 'CAT' AND np.is_consumable THEN '/images/photo-f31406612.jpg'
        WHEN NOT np.is_consumable AND (np.rn % 2 = 0) THEN '/images/photo-f68608952-960.jpg'
        WHEN np.rn % 2 = 1 THEN '/images/photo-f75144721.jpg'
        ELSE '/images/photo-f59315584-1280.jpg'
    END,
    0
FROM numbered_products np;

INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, '/images/photo-f59315584-1280.jpg', 1
FROM products p
WHERE p.id % 5 = 0;

INSERT INTO inventory_movements (variant_id, delta, reason, note)
SELECT v.id, v.stock_qty, 'IMPORT', 'Nhập kho khởi tạo hệ thống'
FROM product_variants v
WHERE v.stock_qty > 0;
