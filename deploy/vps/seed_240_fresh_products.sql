-- Fresh 240-product catalog (20 products x 12 categories) with Cloudinary HTTPS images.
BEGIN;

-- 1. Ensure parent and 12 popular categories exist
INSERT INTO categories (name, slug, parent_id) VALUES ('Thức ăn thú cưng', 'thuc-an-thu-cung', NULL), ('Chăm sóc & Vệ sinh', 'cham-soc-ve-sinh', NULL), ('Phụ kiện & Đồ chơi', 'phu-kien-do-choi', NULL) ON CONFLICT (slug) DO NOTHING;
INSERT INTO categories (name, slug, parent_id)
SELECT v.name, v.slug, p.id
FROM (VALUES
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

-- 2. Ensure all 19 partner brands exist
INSERT INTO brands (name) SELECT 'Catsan' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Catsan');
INSERT INTO brands (name) SELECT 'Ciao' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Ciao');
INSERT INTO brands (name) SELECT 'Drontal' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Drontal');
INSERT INTO brands (name) SELECT 'Flexi' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Flexi');
INSERT INTO brands (name) SELECT 'Frontline' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Frontline');
INSERT INTO brands (name) SELECT 'GiGwi' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'GiGwi');
INSERT INTO brands (name) SELECT 'KONG' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'KONG');
INSERT INTO brands (name) SELECT 'Me-O' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Me-O');
INSERT INTO brands (name) SELECT 'Mochi Studio' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Mochi Studio');
INSERT INTO brands (name) SELECT 'NexGard' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'NexGard');
INSERT INTO brands (name) SELECT 'Orijen' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Orijen');
INSERT INTO brands (name) SELECT 'PETKIT' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'PETKIT');
INSERT INTO brands (name) SELECT 'Royal Canin' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Royal Canin');
INSERT INTO brands (name) SELECT 'SOS Pet' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'SOS Pet');
INSERT INTO brands (name) SELECT 'SmartHeart' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'SmartHeart');
INSERT INTO brands (name) SELECT 'TropiClean' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'TropiClean');
INSERT INTO brands (name) SELECT 'Wanpy' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Wanpy');
INSERT INTO brands (name) SELECT 'Whiskas' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Whiskas');
INSERT INTO brands (name) SELECT 'Zenith' WHERE NOT EXISTS (SELECT 1 FROM brands WHERE name = 'Zenith');

-- 3. Retire legacy products outside the fresh 240-product catalog (preserves historical order FKs)
UPDATE products SET status = 'HIDDEN', deleted_at = COALESCE(deleted_at, NOW()) WHERE slug NOT IN ('the-ten-mochi-studio-inox-khac-laser-hinh-xuong-vang-01', 'the-ten-mochi-studio-hinh-tron-phoi-chuong-dong-02', 'the-ten-mochi-studio-hinh-trai-tim-hong-pastel-03', 'the-ten-mochi-studio-mat-meo-tai-nhon-bac-04', 'the-ten-mochi-studio-dinh-day-da-bo-that-cho-boss-05', 'the-ten-mochi-studio-hinh-dau-chan-cun-xanh-mint-06', 'the-ten-mochi-studio-chong-on-vien-silicon-den-07', 'the-ten-mochi-studio-hinh-ca-hoi-cho-meo-08', 'the-ten-mochi-studio-khac-qr-dinh-vi-that-lac-09', 'the-ten-mochi-studio-hinh-ngoi-sao-vang-gold-10', 'the-ten-mochi-studio-dang-ong-dung-giay-thong-tin-11', 'the-ten-mochi-studio-hinh-vuong-mien-hoang-gia-12', 'the-ten-mochi-studio-doi-sen-boss-hinh-manh-ghep-13', 'the-ten-mochi-studio-moc-khoa-sen-hinh-chan-cun-14', 'the-ten-mochi-studio-hinh-bong-hoa-cuc-trang-15', 'the-ten-mochi-studio-phan-quang-ban-dem-cho-boss-16', 'the-ten-mochi-studio-hinh-dam-may-xanh-duong-17', 'the-ten-mochi-studio-titan-sieu-nhe-cho-meo-con-18', 'the-ten-mochi-studio-hinh-banh-donut-de-thuong-19', 'the-ten-mochi-studio-bo-the-doi-sen-boss-da-nau-20', 'ao-hoodie-mochi-studio-tai-tho-hong-cho-boss-01', 'ao-thun-mochi-studio-ke-soc-thuy-thu-xanh-trang-02', 'ao-khoac-phao-mochi-studio-giu-am-mua-dong-do-03', 'vay-cong-chua-mochi-studio-ren-trang-cho-cun-meo-04', 'ao-len-mochi-studio-co-lo-nau-am-ap-05', 'ao-mua-mochi-studio-trong-suot-vien-vang-chong-nuoc-06', 'ao-ba-lo-mochi-studio-luoi-thoang-khi-mua-he-07', 'ao-yem-jean-mochi-studio-phoi-tui-xinh-xan-08', 'bo-do-ngu-mochi-studio-pyjama-hoa-tiet-gau-bong-09', 'ao-polo-mochi-studio-co-be-xanh-navy-lich-lam-10', 'ao-giang-sinh-mochi-studio-tuan-loc-do-co-mu-11', 'ao-dai-tet-mochi-studio-gam-do-hoa-tiet-vang-12', 'ao-hoodie-mochi-studio-khung-long-xanh-la-13', 'khan-bandana-mochi-studio-ke-caro-do-deo-co-14', 'giay-the-thao-mochi-studio-chong-truot-cho-cun-15', 'mu-luoi-trai-mochi-studio-che-nang-mau-be-16', 'ao-phan-quang-mochi-studio-di-dao-buoi-toi-cam-17', 'ao-so-mi-mochi-studio-hoa-cuc-hawaii-di-bien-18', 'ao-gile-long-cuu-mochi-studio-kem-sua-sieu-mem-19', 'tat-vo-mochi-studio-chong-tron-hinh-chan-meo-20', 'sua-tam-sos-pet-chai-hong-tao-phong-long-poodle-530ml-01', 'sua-tam-sos-pet-chai-trang-lam-sang-long-trang-530ml-02', 'sua-tam-sos-pet-chai-xanh-duong-mem-muot-long-dai-530ml-03', 'sua-tam-sos-pet-chai-xanh-la-ngua-ve-ran-diu-nhe-530ml-04', 'sua-tam-sos-pet-chai-nau-do-giu-mau-long-nau-530ml-05', 'sua-tam-tropiclean-dua-yen-mach-diu-da-nhay-cam-355ml-06', 'sua-tam-tropiclean-hoa-chamomile-danh-cho-cun-con-355ml-07', 'sua-tam-tropiclean-khu-mui-hoi-du-du-dua-355ml-08', 'sua-tam-tropiclean-tram-tra-giam-ngua-da-355ml-09', 'dau-xa-tropiclean-to-tam-duong-bong-muot-long-355ml-10', 'sua-tam-kho-tropiclean-bot-tuyet-khong-can-xa-nuoc-220ml-11', 'xit-duong-long-tropiclean-chong-roi-huong-dua-236ml-12', 'sua-tam-sos-pet-danh-rieng-cho-meo-long-dai-530ml-13', 'sua-tam-kho-mochi-studio-bot-nano-hoa-cuc-150ml-14', 'dung-dich-ve-sinh-tai-tropiclean-chiet-xuat-tu-nhien-118ml-15', 'nuoc-hoa-khu-mui-mochi-studio-huong-phan-em-be-100ml-16', 'khan-uot-tam-kho-mochi-studio-lo-hoi-goi-80-to-17', 'kem-duong-dem-chan-mochi-studio-sap-ong-tu-nhien-50g-18', 'bot-rua-chan-mochi-studio-dau-co-silicon-tien-loi-150ml-19', 'sua-tam-tropiclean-2-trong-1-berry-dua-tuoi-mat-355ml-20', 'do-choi-kong-classic-cao-su-do-nhoi-thuc-an-size-m-01', 'do-choi-kong-puppy-cao-su-mem-hong-cho-cun-con-02', 'do-choi-kong-extreme-den-sieu-ben-cho-cun-lon-03', 'do-choi-kong-wubba-xanh-duong-duoi-vai-phat-tieng-04', 'do-choi-gigwi-thu-nhoi-bong-vit-vang-keu-chit-chit-05', 'do-choi-gigwi-bong-gai-cao-su-xanh-phat-sang-06', 'do-choi-gigwi-can-cau-long-vu-bay-mau-cho-meo-07', 'do-choi-gigwi-chuot-nhoi-bac-ha-meo-catnip-08', 'do-choi-gigwi-thap-bong-3-tang-tu-lan-cho-meo-09', 'do-choi-gigwi-day-thung-ben-doi-keo-co-cho-cun-10', 'do-choi-kong-cozie-cuu-bong-trang-mem-mai-11', 'do-choi-gigwi-xuong-cao-su-huong-bac-ha-sach-rang-12', 'do-choi-gigwi-dia-bay-cao-su-cam-tap-bat-bong-13', 'do-choi-gigwi-ban-cao-mong-bia-carton-hinh-sofa-14', 'do-choi-gigwi-duong-ham-vai-gap-gon-3-nga-cho-meo-15', 'do-choi-gigwi-bong-lan-tu-dong-sac-usb-cho-meo-16', 'do-choi-gigwi-ca-hoi-nhoi-bong-giat-duoi-cho-meo-17', 'do-choi-kong-goodie-bone-do-nhoi-banh-thuong-18', 'do-choi-gigwi-khay-tim-thuc-an-tang-iq-cho-boss-19', 'do-choi-gigwi-tru-cao-mong-qua-dua-vang-cho-meo-20', 'vien-nhai-nexgard-cho-cho-2-4kg-vi-bo-ham-hop-1-vien-01', 'vien-nhai-nexgard-cho-cho-4-10kg-diet-ve-ran-hop-1-vien-02', 'vien-nhai-nexgard-cho-cho-10-25kg-diet-ve-ran-hop-1-vien-03', 'vien-nhai-nexgard-spectra-cho-cho-3-5-7-5kg-tay-giun-ve-04', 'vien-nhai-nexgard-spectra-cho-cho-7-5-15kg-tay-giun-ve-05', 'nho-gay-frontline-plus-cho-meo-diet-ve-bo-chet-1-tuyp-06', 'nho-gay-frontline-plus-cho-cho-duoi-10kg-1-tuyp-07', 'nho-gay-frontline-plus-cho-cho-10-20kg-1-tuyp-08', 'nho-gay-frontline-plus-cho-cho-20-40kg-1-tuyp-09', 'xit-ve-ran-frontline-spray-cho-cho-meo-chai-100ml-10', 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-cun-11', 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-meo-12', 'vien-tay-giun-san-drontal-vi-thit-cho-cho-1-vien-13', 'vien-tay-giun-san-drontal-cho-meo-1-vien-14', 'xit-diet-ve-ran-khu-trung-chuong-trai-mochi-250ml-15', 'luoc-chai-ve-ran-rang-khit-thep-khong-gi-mochi-16', 'nhip-gap-ve-ran-chuyen-dung-mochi-studio-bo-2-cay-17', 'nho-gay-nexgard-combo-toan-dien-cho-meo-duoi-2-5kg-18', 'nho-gay-nexgard-combo-toan-dien-cho-meo-2-5-7-5kg-19', 'bot-phan-thao-duoc-ngua-ve-ran-tam-kho-mochi-150g-20', 'may-cho-an-tu-dong-petkit-fresh-element-mini-camera-01', 'may-loc-nuoc-tuan-hoan-petkit-eversweet-3-pro-inox-02', 'nha-ve-sinh-meo-tu-dong-petkit-pura-x-thong-minh-03', 'bat-an-doi-petkit-nghieng-15-do-bao-ve-cot-song-co-04', 'balo-phi-hanh-gia-petkit-breezy-co-quat-gio-den-led-05', 'can-dien-tu-kiem-bat-an-petkit-cybertail-do-khau-phan-06', 'chen-an-chong-gu-mochi-studio-gom-su-tai-meo-hong-07', 'nem-ngu-mochi-studio-vai-nhung-tron-em-ai-size-m-08', 'nha-ngu-mochi-studio-hinh-leu-vai-canvas-cho-boss-09', 'long-van-chuyen-hang-khong-petkit-cua-sat-chac-chan-10', 'binh-nuoc-du-lich-petkit-eversweet-travel-400ml-11', 'luoc-chai-long-tu-day-long-rung-petkit-cao-cap-12', 'kim-cat-mong-mochi-studio-co-den-led-soi-mach-mau-13', 'tong-do-cao-long-mochi-studio-khong-day-em-ai-14', 'tham-mat-gel-lanh-mochi-studio-mua-he-size-l-15', 'khay-ve-sinh-cun-co-coc-tieu-mochi-studio-xam-16', 'cay-lan-bui-long-quan-ao-mochi-studio-tu-lam-sach-17', 'tui-dung-phan-mochi-studio-kem-hop-treo-hinh-xuong-18', 'ro-mom-silicon-mo-vit-mochi-studio-mem-mai-cho-cun-19', 'may-say-long-yen-tinh-mochi-studio-chong-hoang-so-20', 'hat-royal-canin-poodle-adult-cham-soc-long-xoan-1-5kg-01', 'hat-royal-canin-mini-puppy-cho-cun-con-giong-nho-2kg-02', 'hat-royal-canin-mini-adult-cho-cun-truong-thanh-2kg-03', 'hat-royal-canin-pomeranian-adult-cho-phoc-soc-1-5kg-04', 'hat-royal-canin-chihuahua-adult-cho-cun-sieu-nho-1-5kg-05', 'hat-smartheart-vi-bo-nuong-cho-cho-truong-thanh-1-5kg-06', 'hat-smartheart-gold-puppy-vi-ga-trung-1kg-07', 'hat-smartheart-vi-ga-gan-cho-cun-con-1-5kg-08', 'hat-smartheart-gold-holistic-khong-ngu-coc-1-5kg-09', 'hat-mem-zenith-adult-thit-cuu-khoai-tay-1-2kg-10', 'hat-mem-zenith-puppy-thit-ga-gao-lut-1-2kg-11', 'hat-mem-zenith-senior-cho-cho-lon-tuoi-de-tieu-1-2kg-12', 'hat-orijen-original-khong-ngu-coc-85-thit-tuoi-2kg-13', 'hat-orijen-six-fish-ca-bien-giau-omega-cho-cho-2kg-14', 'hat-orijen-puppy-cho-cun-con-phat-trien-toan-dien-2kg-15', 'hat-orijen-small-breed-hat-nho-cho-cun-mini-1-8kg-16', 'hat-royal-canin-pug-adult-bao-ve-da-nep-nhan-1-5kg-17', 'hat-royal-canin-shih-tzu-adult-giu-mau-long-mat-1-5kg-18', 'hat-smartheart-power-pack-tang-co-cho-cho-lon-3kg-19', 'hat-mem-zenith-hair-skin-ca-hoi-duong-long-1-2kg-20', 'hat-royal-canin-indoor-27-cho-meo-nuoi-trong-nha-2kg-01', 'hat-royal-canin-kitten-36-cho-meo-con-duoi-12-thang-2kg-02', 'hat-royal-canin-british-shorthair-meo-anh-long-ngan-2kg-03', 'hat-royal-canin-hairball-care-tieu-bui-long-cho-meo-2kg-04', 'hat-royal-canin-urinary-care-bao-ve-tiet-nieu-meo-2kg-05', 'hat-whiskas-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-06', 'hat-whiskas-vi-ca-bien-cho-meo-truong-thanh-1-2kg-07', 'hat-whiskas-junior-ca-bien-sua-cho-meo-con-1-1kg-08', 'hat-whiskas-pocket-nhan-sua-vi-ca-thu-nuong-1-2kg-09', 'hat-me-o-vi-hai-san-cho-meo-truong-thanh-1-2kg-10', 'hat-me-o-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-11', 'hat-me-o-vi-ca-thu-cho-meo-truong-thanh-1-2kg-12', 'hat-me-o-kitten-ca-bien-sua-cho-meo-con-1-1kg-13', 'hat-me-o-gold-indoor-giam-mui-phan-cho-meo-1-2kg-14', 'hat-orijen-cat-kitten-85-thit-tuoi-cho-meo-1-8kg-15', 'hat-orijen-six-fish-ca-bien-duong-long-cho-meo-1-8kg-16', 'hat-orijen-fit-trim-kiem-soat-can-nang-cho-meo-1-8kg-17', 'hat-royal-canin-mother-babycat-meo-me-be-2kg-18', 'hat-royal-canin-persian-adult-meo-ba-tu-long-dai-2kg-19', 'hat-me-o-gold-persian-chong-bui-long-cho-meo-1-2kg-20', 'pate-whiskas-tui-80g-vi-ca-thu-ca-ngu-cho-meo-01', 'pate-whiskas-tui-80g-vi-ca-bien-cho-meo-lon-02', 'pate-whiskas-junior-tui-80g-ca-ngu-cho-meo-con-03', 'pate-whiskas-lon-400g-vi-ca-bien-tiet-kiem-cho-meo-04', 'pate-ciao-lon-85g-thit-ga-ca-ngu-sot-thom-cho-meo-05', 'pate-ciao-lon-85g-ca-ngu-so-diep-thuong-hang-06', 'pate-ciao-tui-60g-sup-ga-xe-soi-cho-meo-ken-an-07', 'pate-me-o-tui-80g-vi-ca-ngu-ga-xe-sot-thach-08', 'pate-me-o-delite-lon-80g-ca-ngu-ca-hoi-cho-meo-09', 'pate-me-o-kitten-tui-80g-vi-ca-ngu-de-tieu-hoa-10', 'pate-smartheart-lon-400g-thit-bo-ham-cho-cho-11', 'pate-smartheart-lon-400g-thit-ga-gan-cho-cun-con-12', 'pate-smartheart-tui-130g-thit-cuu-gao-cho-cho-13', 'pate-smartheart-tui-130g-thit-bo-nuong-sot-nau-14', 'pate-royal-canin-recovery-hoi-phuc-suc-khoe-195g-15', 'pate-royal-canin-mother-babycat-mousse-min-195g-16', 'pate-royal-canin-mini-puppy-tui-85g-sot-thit-cho-cun-17', 'pate-royal-canin-hairball-tui-85g-tieu-bui-long-meo-18', 'pate-wanpy-lon-95g-ca-ngu-tuoi-tom-bien-cho-meo-19', 'pate-wanpy-hop-100g-uc-ga-ham-bi-do-cho-cun-yeu-20', 'sup-thuong-ciao-churu-tuyp-ca-ngu-4x14g-cho-meo-01', 'sup-thuong-ciao-churu-tuyp-ga-so-diep-4x14g-02', 'sup-thuong-ciao-churu-tuyp-ca-hoi-ho-tro-long-4x14g-03', 'sup-thuong-ciao-churu-danh-cho-cho-vi-ga-pho-mai-4x14g-04', 'banh-thuong-wanpy-uc-ga-say-deo-tu-nhien-100g-05', 'banh-thuong-wanpy-thanh-ga-quan-canxi-sach-rang-100g-06', 'banh-thuong-wanpy-sup-thuong-meo-5-thanh-mix-vi-07', 'banh-thuong-wanpy-vien-thit-vit-mem-huan-luyen-100g-08', 'banh-thuong-wanpy-ca-tuyet-say-lanh-cho-boss-100g-09', 'sup-thuong-me-o-creamy-vi-ca-ngu-so-diep-4x15g-10', 'sup-thuong-me-o-creamy-vi-ga-gan-thom-beo-4x15g-11', 'sup-thuong-me-o-creamy-vi-ca-hoi-muot-long-4x15g-12', 'banh-thuong-smartheart-xuong-gam-sach-rang-bac-ha-13', 'banh-thuong-smartheart-banh-quy-vi-bo-sua-100g-14', 'banh-thuong-wanpy-que-nhai-thit-bo-say-kho-100g-15', 'banh-thuong-ciao-thit-ga-nuong-nguyen-mieng-25g-16', 'banh-thuong-ciao-ca-ngu-nuong-thom-lung-25g-17', 'banh-thuong-wanpy-xuc-xich-ga-pho-mai-cho-boss-10-cay-18', 'banh-thuong-royal-canin-educ-it-calo-huan-luyen-cun-19', 'banh-thuong-wanpy-dong-kho-uc-ga-nguyen-chat-50g-20', 'cat-ve-sinh-catsan-dat-set-khang-khuan-bao-5l-01', 'cat-ve-sinh-catsan-von-cuc-nhanh-ultra-clumping-5l-02', 'cat-dau-nanh-petkit-everclean-xa-bon-cau-6l-03', 'cat-hon-hop-petkit-dau-nanh-bentonite-than-hoat-tinh-04', 'cat-ve-sinh-me-o-dat-set-huong-chanh-tuoi-mat-5l-05', 'cat-ve-sinh-me-o-dat-set-huong-tao-xanh-5l-06', 'cat-ve-sinh-me-o-dat-set-huong-ca-phe-khu-mui-5l-07', 'cat-dau-nanh-mochi-studio-huong-tra-xanh-nhat-ban-6l-08', 'cat-dau-nanh-mochi-studio-huong-dao-ngot-ngao-6l-09', 'cat-dau-nanh-mochi-studio-huong-sua-bap-tu-nhien-6l-10', 'cat-dau-nanh-mochi-studio-huong-oai-huong-thu-gian-6l-11', 'cat-thuy-tinh-silica-mochi-studio-sieu-tham-hut-3-8l-12', 'hat-khu-mui-cat-ve-sinh-mochi-studio-than-hoat-tinh-450g-13', 'cat-go-thong-tu-nhien-mochi-studio-khong-bui-5l-14', 'tham-hung-cat-meo-mochi-studio-2-lop-to-ong-xam-15', 'xeng-xuc-cat-meo-mochi-studio-nhom-duc-kem-de-dung-16', 'cat-ve-sinh-me-o-huong-hoa-hong-diu-nhe-10l-17', 'cat-dau-nanh-hat-nhuyen-petkit-khong-bam-chan-6l-18', 'xit-khu-mui-khay-cat-sinh-hoc-tropiclean-236ml-19', 'combo-3-tui-cat-dau-nanh-mochi-studio-mix-3-mui-18l-20', 'day-dat-tu-thu-flexi-new-classic-day-du-5m-do-01', 'day-dat-tu-thu-flexi-new-classic-day-ban-det-5m-den-02', 'day-dat-tu-thu-flexi-design-xanh-mint-5m-thoi-trang-03', 'day-dat-tu-thu-flexi-neon-phan-quang-vang-5m-04', 'day-dat-tu-thu-flexi-giant-cho-cho-lon-tren-50kg-8m-05', 'yem-nguc-mochi-studio-phan-quang-thoang-khi-xanh-navy-06', 'yem-nguc-mochi-studio-kem-day-dat-hinh-canh-thien-than-07', 'day-dat-du-tron-mochi-studio-khoa-moc-leo-nui-sieu-ben-08', 'yem-nguc-mochi-studio-chong-giat-co-tay-cam-cho-cun-lon-09', 'vong-co-da-bo-that-mochi-studio-khoa-dong-nau-co-dien-10', 'vong-co-chuong-nhat-ban-mochi-studio-vai-gam-do-cho-meo-11', 'vong-co-den-led-sac-usb-mochi-studio-phat-sang-ban-dem-12', 'day-dat-doi-mochi-studio-dat-2-boss-cung-luc-khong-roi-13', 'yem-nguc-hoa-tiet-dau-tay-mochi-studio-de-thuong-14', 'day-dat-ranh-tay-deo-hong-mochi-studio-cho-sen-chay-bo-15', 'vong-co-no-buom-mochi-studio-lich-lam-cho-boss-du-tiec-16', 'day-an-toan-cai-ghe-o-to-mochi-studio-bao-ve-boss-17', 'yem-luoi-mochi-studio-mat-me-mua-he-mau-cam-san-ho-18', 'vong-co-vai-denim-mochi-studio-phoi-khan-bandana-19', 'hop-den-pin-gan-day-dat-flexi-led-lighting-system-20');

-- 4. Upsert all 240 fresh products, variants, and Cloudinary images
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Inox Khắc Laser Hình Xương Vàng', 'the-ten-mochi-studio-inox-khac-laser-hinh-xuong-vang-01', 'Thẻ Tên Mochi Studio Inox Khắc Laser Hình Xương Vàng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-001', 'Tiêu chuẩn', 89000, 42
FROM products p WHERE p.slug = 'the-ten-mochi-studio-inox-khac-laser-hinh-xuong-vang-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-inox-khac-laser-hinh-xuong-vang-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655263/mochi_pet/products_v2/the-ten-01.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-inox-khac-laser-hinh-xuong-vang-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Tròn Phối Chuông Đồng', 'the-ten-mochi-studio-hinh-tron-phoi-chuong-dong-02', 'Thẻ Tên Mochi Studio Hình Tròn Phối Chuông Đồng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-002', 'Tiêu chuẩn', 79000, 44
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-tron-phoi-chuong-dong-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-tron-phoi-chuong-dong-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655265/mochi_pet/products_v2/the-ten-02.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-tron-phoi-chuong-dong-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Trái Tim Hồng Pastel', 'the-ten-mochi-studio-hinh-trai-tim-hong-pastel-03', 'Thẻ Tên Mochi Studio Hình Trái Tim Hồng Pastel chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-003', 'Tiêu chuẩn', 85000, 46
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-trai-tim-hong-pastel-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-trai-tim-hong-pastel-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655266/mochi_pet/products_v2/the-ten-03.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-trai-tim-hong-pastel-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Mặt Mèo Tai Nhọn Bạc', 'the-ten-mochi-studio-mat-meo-tai-nhon-bac-04', 'Thẻ Tên Mochi Studio Mặt Mèo Tai Nhọn Bạc chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-004', 'Tiêu chuẩn', 95000, 48
FROM products p WHERE p.slug = 'the-ten-mochi-studio-mat-meo-tai-nhon-bac-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-mat-meo-tai-nhon-bac-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655268/mochi_pet/products_v2/the-ten-04.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-mat-meo-tai-nhon-bac-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Đính Dây Da Bò Thật Cho Boss', 'the-ten-mochi-studio-dinh-day-da-bo-that-cho-boss-05', 'Thẻ Tên Mochi Studio Đính Dây Da Bò Thật Cho Boss chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-005', 'Tiêu chuẩn', 129000, 50
FROM products p WHERE p.slug = 'the-ten-mochi-studio-dinh-day-da-bo-that-cho-boss-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-dinh-day-da-bo-that-cho-boss-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673745/mochi_pet/products_v2/the-ten-05.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-dinh-day-da-bo-that-cho-boss-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Dấu Chân Cún Xanh Mint', 'the-ten-mochi-studio-hinh-dau-chan-cun-xanh-mint-06', 'Thẻ Tên Mochi Studio Hình Dấu Chân Cún Xanh Mint chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-006', 'Tiêu chuẩn', 89000, 52
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-dau-chan-cun-xanh-mint-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-dau-chan-cun-xanh-mint-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673747/mochi_pet/products_v2/the-ten-06.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-dau-chan-cun-xanh-mint-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Chống Ồn Viền Silicon Đen', 'the-ten-mochi-studio-chong-on-vien-silicon-den-07', 'Thẻ Tên Mochi Studio Chống Ồn Viền Silicon Đen chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-007', 'Tiêu chuẩn', 99000, 54
FROM products p WHERE p.slug = 'the-ten-mochi-studio-chong-on-vien-silicon-den-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-chong-on-vien-silicon-den-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673749/mochi_pet/products_v2/the-ten-07.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-chong-on-vien-silicon-den-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Cá Hồi Cho Mèo', 'the-ten-mochi-studio-hinh-ca-hoi-cho-meo-08', 'Thẻ Tên Mochi Studio Hình Cá Hồi Cho Mèo chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-008', 'Tiêu chuẩn', 89000, 56
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-ca-hoi-cho-meo-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-ca-hoi-cho-meo-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673750/mochi_pet/products_v2/the-ten-08.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-ca-hoi-cho-meo-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Khắc QR Định Vị Thất Lạc', 'the-ten-mochi-studio-khac-qr-dinh-vi-that-lac-09', 'Thẻ Tên Mochi Studio Khắc QR Định Vị Thất Lạc chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-009', 'Tiêu chuẩn', 119000, 58
FROM products p WHERE p.slug = 'the-ten-mochi-studio-khac-qr-dinh-vi-that-lac-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-khac-qr-dinh-vi-that-lac-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673752/mochi_pet/products_v2/the-ten-09.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-khac-qr-dinh-vi-that-lac-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Ngôi Sao Vàng Gold', 'the-ten-mochi-studio-hinh-ngoi-sao-vang-gold-10', 'Thẻ Tên Mochi Studio Hình Ngôi Sao Vàng Gold chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-010', 'Tiêu chuẩn', 95000, 60
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-ngoi-sao-vang-gold-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-ngoi-sao-vang-gold-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673754/mochi_pet/products_v2/the-ten-10.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-ngoi-sao-vang-gold-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Dạng Ống Đựng Giấy Thông Tin', 'the-ten-mochi-studio-dang-ong-dung-giay-thong-tin-11', 'Thẻ Tên Mochi Studio Dạng Ống Đựng Giấy Thông Tin chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-011', 'Tiêu chuẩn', 69000, 62
FROM products p WHERE p.slug = 'the-ten-mochi-studio-dang-ong-dung-giay-thong-tin-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-dang-ong-dung-giay-thong-tin-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673755/mochi_pet/products_v2/the-ten-11.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-dang-ong-dung-giay-thong-tin-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Vương Miện Hoàng Gia', 'the-ten-mochi-studio-hinh-vuong-mien-hoang-gia-12', 'Thẻ Tên Mochi Studio Hình Vương Miện Hoàng Gia chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-012', 'Tiêu chuẩn', 109000, 64
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-vuong-mien-hoang-gia-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-vuong-mien-hoang-gia-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673757/mochi_pet/products_v2/the-ten-12.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-vuong-mien-hoang-gia-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Đôi Sen & Boss Hình Mảnh Ghép', 'the-ten-mochi-studio-doi-sen-boss-hinh-manh-ghep-13', 'Thẻ Tên Mochi Studio Đôi Sen & Boss Hình Mảnh Ghép chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-013', 'Tiêu chuẩn', 149000, 66
FROM products p WHERE p.slug = 'the-ten-mochi-studio-doi-sen-boss-hinh-manh-ghep-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-doi-sen-boss-hinh-manh-ghep-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673759/mochi_pet/products_v2/the-ten-13.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-doi-sen-boss-hinh-manh-ghep-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Móc Khóa Sen Hình Chân Cún', 'the-ten-mochi-studio-moc-khoa-sen-hinh-chan-cun-14', 'Thẻ Tên Mochi Studio Móc Khóa Sen Hình Chân Cún chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-014', 'Tiêu chuẩn', 75000, 68
FROM products p WHERE p.slug = 'the-ten-mochi-studio-moc-khoa-sen-hinh-chan-cun-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-moc-khoa-sen-hinh-chan-cun-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673760/mochi_pet/products_v2/the-ten-14.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-moc-khoa-sen-hinh-chan-cun-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Bông Hoa Cúc Trắng', 'the-ten-mochi-studio-hinh-bong-hoa-cuc-trang-15', 'Thẻ Tên Mochi Studio Hình Bông Hoa Cúc Trắng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-015', 'Tiêu chuẩn', 85000, 70
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-bong-hoa-cuc-trang-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-bong-hoa-cuc-trang-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673762/mochi_pet/products_v2/the-ten-15.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-bong-hoa-cuc-trang-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Phản Quang Ban Đêm Cho Boss', 'the-ten-mochi-studio-phan-quang-ban-dem-cho-boss-16', 'Thẻ Tên Mochi Studio Phản Quang Ban Đêm Cho Boss chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-016', 'Tiêu chuẩn', 99000, 72
FROM products p WHERE p.slug = 'the-ten-mochi-studio-phan-quang-ban-dem-cho-boss-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-phan-quang-ban-dem-cho-boss-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673764/mochi_pet/products_v2/the-ten-16.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-phan-quang-ban-dem-cho-boss-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Đám Mây Xanh Dương', 'the-ten-mochi-studio-hinh-dam-may-xanh-duong-17', 'Thẻ Tên Mochi Studio Hình Đám Mây Xanh Dương chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-017', 'Tiêu chuẩn', 85000, 74
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-dam-may-xanh-duong-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-dam-may-xanh-duong-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673767/mochi_pet/products_v2/the-ten-17.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-dam-may-xanh-duong-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Titan Siêu Nhẹ Cho Mèo Con', 'the-ten-mochi-studio-titan-sieu-nhe-cho-meo-con-18', 'Thẻ Tên Mochi Studio Titan Siêu Nhẹ Cho Mèo Con chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-018', 'Tiêu chuẩn', 115000, 76
FROM products p WHERE p.slug = 'the-ten-mochi-studio-titan-sieu-nhe-cho-meo-con-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-titan-sieu-nhe-cho-meo-con-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673769/mochi_pet/products_v2/the-ten-18.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-titan-sieu-nhe-cho-meo-con-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Hình Bánh Donut Dễ Thương', 'the-ten-mochi-studio-hinh-banh-donut-de-thuong-19', 'Thẻ Tên Mochi Studio Hình Bánh Donut Dễ Thương chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-019', 'Tiêu chuẩn', 92000, 78
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-banh-donut-de-thuong-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-hinh-banh-donut-de-thuong-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673772/mochi_pet/products_v2/the-ten-19.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-hinh-banh-donut-de-thuong-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thẻ Tên Mochi Studio Bộ Thẻ Đôi Sen Boss Da Nâu', 'the-ten-mochi-studio-bo-the-doi-sen-boss-da-nau-20', 'Thẻ Tên Mochi Studio Bộ Thẻ Đôi Sen Boss Da Nâu chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'the-ten' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-THE-020', 'Tiêu chuẩn', 159000, 80
FROM products p WHERE p.slug = 'the-ten-mochi-studio-bo-the-doi-sen-boss-da-nau-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'the-ten-mochi-studio-bo-the-doi-sen-boss-da-nau-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673773/mochi_pet/products_v2/the-ten-20.jpg', 0
FROM products p WHERE p.slug = 'the-ten-mochi-studio-bo-the-doi-sen-boss-da-nau-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Hoodie Mochi Studio Tai Thỏ Hồng Cho Boss', 'ao-hoodie-mochi-studio-tai-tho-hong-cho-boss-01', 'Áo Hoodie Mochi Studio Tai Thỏ Hồng Cho Boss chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-001', 'Tiêu chuẩn', 165000, 42
FROM products p WHERE p.slug = 'ao-hoodie-mochi-studio-tai-tho-hong-cho-boss-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-hoodie-mochi-studio-tai-tho-hong-cho-boss-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673722/mochi_pet/products_v2/quan-ao-01.jpg', 0
FROM products p WHERE p.slug = 'ao-hoodie-mochi-studio-tai-tho-hong-cho-boss-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Thun Mochi Studio Kẻ Sọc Thủy Thủ Xanh Trắng', 'ao-thun-mochi-studio-ke-soc-thuy-thu-xanh-trang-02', 'Áo Thun Mochi Studio Kẻ Sọc Thủy Thủ Xanh Trắng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-002', 'Tiêu chuẩn', 115000, 44
FROM products p WHERE p.slug = 'ao-thun-mochi-studio-ke-soc-thuy-thu-xanh-trang-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-thun-mochi-studio-ke-soc-thuy-thu-xanh-trang-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673724/mochi_pet/products_v2/quan-ao-02.jpg', 0
FROM products p WHERE p.slug = 'ao-thun-mochi-studio-ke-soc-thuy-thu-xanh-trang-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Khoác Phao Mochi Studio Giữ Ấm Mùa Đông Đỏ', 'ao-khoac-phao-mochi-studio-giu-am-mua-dong-do-03', 'Áo Khoác Phao Mochi Studio Giữ Ấm Mùa Đông Đỏ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-003', 'Tiêu chuẩn', 225000, 46
FROM products p WHERE p.slug = 'ao-khoac-phao-mochi-studio-giu-am-mua-dong-do-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-khoac-phao-mochi-studio-giu-am-mua-dong-do-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673726/mochi_pet/products_v2/quan-ao-03.jpg', 0
FROM products p WHERE p.slug = 'ao-khoac-phao-mochi-studio-giu-am-mua-dong-do-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Váy Công Chúa Mochi Studio Ren Trắng Cho Cún Mèo', 'vay-cong-chua-mochi-studio-ren-trang-cho-cun-meo-04', 'Váy Công Chúa Mochi Studio Ren Trắng Cho Cún Mèo chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-004', 'Tiêu chuẩn', 189000, 48
FROM products p WHERE p.slug = 'vay-cong-chua-mochi-studio-ren-trang-cho-cun-meo-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vay-cong-chua-mochi-studio-ren-trang-cho-cun-meo-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673728/mochi_pet/products_v2/quan-ao-04.jpg', 0
FROM products p WHERE p.slug = 'vay-cong-chua-mochi-studio-ren-trang-cho-cun-meo-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Len Mochi Studio Cổ Lọ Nâu Ấm Áp', 'ao-len-mochi-studio-co-lo-nau-am-ap-05', 'Áo Len Mochi Studio Cổ Lọ Nâu Ấm Áp chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-005', 'Tiêu chuẩn', 175000, 50
FROM products p WHERE p.slug = 'ao-len-mochi-studio-co-lo-nau-am-ap-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-len-mochi-studio-co-lo-nau-am-ap-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698404/mochi_pet/products_v2/quan-ao-05.jpg', 0
FROM products p WHERE p.slug = 'ao-len-mochi-studio-co-lo-nau-am-ap-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Mưa Mochi Studio Trong Suốt Viền Vàng Chống Nước', 'ao-mua-mochi-studio-trong-suot-vien-vang-chong-nuoc-06', 'Áo Mưa Mochi Studio Trong Suốt Viền Vàng Chống Nước chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-006', 'Tiêu chuẩn', 135000, 52
FROM products p WHERE p.slug = 'ao-mua-mochi-studio-trong-suot-vien-vang-chong-nuoc-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-mua-mochi-studio-trong-suot-vien-vang-chong-nuoc-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698406/mochi_pet/products_v2/quan-ao-06.jpg', 0
FROM products p WHERE p.slug = 'ao-mua-mochi-studio-trong-suot-vien-vang-chong-nuoc-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Ba Lỗ Mochi Studio Lưới Thoáng Khí Mùa Hè', 'ao-ba-lo-mochi-studio-luoi-thoang-khi-mua-he-07', 'Áo Ba Lỗ Mochi Studio Lưới Thoáng Khí Mùa Hè chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-007', 'Tiêu chuẩn', 89000, 54
FROM products p WHERE p.slug = 'ao-ba-lo-mochi-studio-luoi-thoang-khi-mua-he-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-ba-lo-mochi-studio-luoi-thoang-khi-mua-he-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698408/mochi_pet/products_v2/quan-ao-07.jpg', 0
FROM products p WHERE p.slug = 'ao-ba-lo-mochi-studio-luoi-thoang-khi-mua-he-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Yếm Jean Mochi Studio Phối Túi Xinh Xắn', 'ao-yem-jean-mochi-studio-phoi-tui-xinh-xan-08', 'Áo Yếm Jean Mochi Studio Phối Túi Xinh Xắn chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-008', 'Tiêu chuẩn', 195000, 56
FROM products p WHERE p.slug = 'ao-yem-jean-mochi-studio-phoi-tui-xinh-xan-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-yem-jean-mochi-studio-phoi-tui-xinh-xan-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698410/mochi_pet/products_v2/quan-ao-08.jpg', 0
FROM products p WHERE p.slug = 'ao-yem-jean-mochi-studio-phoi-tui-xinh-xan-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bộ Đồ Ngủ Mochi Studio Pyjama Họa Tiết Gấu Bông', 'bo-do-ngu-mochi-studio-pyjama-hoa-tiet-gau-bong-09', 'Bộ Đồ Ngủ Mochi Studio Pyjama Họa Tiết Gấu Bông chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-009', 'Tiêu chuẩn', 145000, 58
FROM products p WHERE p.slug = 'bo-do-ngu-mochi-studio-pyjama-hoa-tiet-gau-bong-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'bo-do-ngu-mochi-studio-pyjama-hoa-tiet-gau-bong-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698412/mochi_pet/products_v2/quan-ao-09.jpg', 0
FROM products p WHERE p.slug = 'bo-do-ngu-mochi-studio-pyjama-hoa-tiet-gau-bong-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Polo Mochi Studio Cổ Bẻ Xanh Navy Lịch Lãm', 'ao-polo-mochi-studio-co-be-xanh-navy-lich-lam-10', 'Áo Polo Mochi Studio Cổ Bẻ Xanh Navy Lịch Lãm chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-010', 'Tiêu chuẩn', 139000, 60
FROM products p WHERE p.slug = 'ao-polo-mochi-studio-co-be-xanh-navy-lich-lam-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-polo-mochi-studio-co-be-xanh-navy-lich-lam-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698414/mochi_pet/products_v2/quan-ao-10.jpg', 0
FROM products p WHERE p.slug = 'ao-polo-mochi-studio-co-be-xanh-navy-lich-lam-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Giáng Sinh Mochi Studio Tuần Lộc Đỏ Có Mũ', 'ao-giang-sinh-mochi-studio-tuan-loc-do-co-mu-11', 'Áo Giáng Sinh Mochi Studio Tuần Lộc Đỏ Có Mũ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-011', 'Tiêu chuẩn', 179000, 62
FROM products p WHERE p.slug = 'ao-giang-sinh-mochi-studio-tuan-loc-do-co-mu-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-giang-sinh-mochi-studio-tuan-loc-do-co-mu-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698416/mochi_pet/products_v2/quan-ao-11.jpg', 0
FROM products p WHERE p.slug = 'ao-giang-sinh-mochi-studio-tuan-loc-do-co-mu-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Dài Tết Mochi Studio Gấm Đỏ Họa Tiết Vàng', 'ao-dai-tet-mochi-studio-gam-do-hoa-tiet-vang-12', 'Áo Dài Tết Mochi Studio Gấm Đỏ Họa Tiết Vàng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-012', 'Tiêu chuẩn', 210000, 64
FROM products p WHERE p.slug = 'ao-dai-tet-mochi-studio-gam-do-hoa-tiet-vang-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-dai-tet-mochi-studio-gam-do-hoa-tiet-vang-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698418/mochi_pet/products_v2/quan-ao-12.jpg', 0
FROM products p WHERE p.slug = 'ao-dai-tet-mochi-studio-gam-do-hoa-tiet-vang-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Hoodie Mochi Studio Khủng Long Xanh Lá', 'ao-hoodie-mochi-studio-khung-long-xanh-la-13', 'Áo Hoodie Mochi Studio Khủng Long Xanh Lá chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-013', 'Tiêu chuẩn', 169000, 66
FROM products p WHERE p.slug = 'ao-hoodie-mochi-studio-khung-long-xanh-la-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-hoodie-mochi-studio-khung-long-xanh-la-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698420/mochi_pet/products_v2/quan-ao-13.jpg', 0
FROM products p WHERE p.slug = 'ao-hoodie-mochi-studio-khung-long-xanh-la-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Khăn Bandana Mochi Studio Kẻ Caro Đỏ Đeo Cổ', 'khan-bandana-mochi-studio-ke-caro-do-deo-co-14', 'Khăn Bandana Mochi Studio Kẻ Caro Đỏ Đeo Cổ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-014', 'Tiêu chuẩn', 59000, 68
FROM products p WHERE p.slug = 'khan-bandana-mochi-studio-ke-caro-do-deo-co-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'khan-bandana-mochi-studio-ke-caro-do-deo-co-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698422/mochi_pet/products_v2/quan-ao-14.jpg', 0
FROM products p WHERE p.slug = 'khan-bandana-mochi-studio-ke-caro-do-deo-co-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Giày Thể Thao Mochi Studio Chống Trượt Cho Cún', 'giay-the-thao-mochi-studio-chong-truot-cho-cun-15', 'Giày Thể Thao Mochi Studio Chống Trượt Cho Cún chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-015', 'Tiêu chuẩn', 149000, 70
FROM products p WHERE p.slug = 'giay-the-thao-mochi-studio-chong-truot-cho-cun-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'giay-the-thao-mochi-studio-chong-truot-cho-cun-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698424/mochi_pet/products_v2/quan-ao-15.jpg', 0
FROM products p WHERE p.slug = 'giay-the-thao-mochi-studio-chong-truot-cho-cun-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Mũ Lưỡi Trai Mochi Studio Che Nắng Màu Be', 'mu-luoi-trai-mochi-studio-che-nang-mau-be-16', 'Mũ Lưỡi Trai Mochi Studio Che Nắng Màu Be chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-016', 'Tiêu chuẩn', 79000, 72
FROM products p WHERE p.slug = 'mu-luoi-trai-mochi-studio-che-nang-mau-be-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'mu-luoi-trai-mochi-studio-che-nang-mau-be-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698425/mochi_pet/products_v2/quan-ao-16.jpg', 0
FROM products p WHERE p.slug = 'mu-luoi-trai-mochi-studio-che-nang-mau-be-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Phản Quang Mochi Studio Đi Dạo Buổi Tối Cam', 'ao-phan-quang-mochi-studio-di-dao-buoi-toi-cam-17', 'Áo Phản Quang Mochi Studio Đi Dạo Buổi Tối Cam chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-017', 'Tiêu chuẩn', 129000, 74
FROM products p WHERE p.slug = 'ao-phan-quang-mochi-studio-di-dao-buoi-toi-cam-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-phan-quang-mochi-studio-di-dao-buoi-toi-cam-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698427/mochi_pet/products_v2/quan-ao-17.jpg', 0
FROM products p WHERE p.slug = 'ao-phan-quang-mochi-studio-di-dao-buoi-toi-cam-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Sơ Mi Mochi Studio Hoa Cúc Hawaii Đi Biển', 'ao-so-mi-mochi-studio-hoa-cuc-hawaii-di-bien-18', 'Áo Sơ Mi Mochi Studio Hoa Cúc Hawaii Đi Biển chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-018', 'Tiêu chuẩn', 135000, 76
FROM products p WHERE p.slug = 'ao-so-mi-mochi-studio-hoa-cuc-hawaii-di-bien-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-so-mi-mochi-studio-hoa-cuc-hawaii-di-bien-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698429/mochi_pet/products_v2/quan-ao-18.jpg', 0
FROM products p WHERE p.slug = 'ao-so-mi-mochi-studio-hoa-cuc-hawaii-di-bien-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Áo Gile Lông Cừu Mochi Studio Kem Sữa Siêu Mềm', 'ao-gile-long-cuu-mochi-studio-kem-sua-sieu-mem-19', 'Áo Gile Lông Cừu Mochi Studio Kem Sữa Siêu Mềm chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-019', 'Tiêu chuẩn', 159000, 78
FROM products p WHERE p.slug = 'ao-gile-long-cuu-mochi-studio-kem-sua-sieu-mem-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ao-gile-long-cuu-mochi-studio-kem-sua-sieu-mem-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698431/mochi_pet/products_v2/quan-ao-19.jpg', 0
FROM products p WHERE p.slug = 'ao-gile-long-cuu-mochi-studio-kem-sua-sieu-mem-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Tất Vớ Mochi Studio Chống Trơn Hình Chân Mèo', 'tat-vo-mochi-studio-chong-tron-hinh-chan-meo-20', 'Tất Vớ Mochi Studio Chống Trơn Hình Chân Mèo chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'quan-ao' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-QUA-020', 'Tiêu chuẩn', 65000, 80
FROM products p WHERE p.slug = 'tat-vo-mochi-studio-chong-tron-hinh-chan-meo-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'tat-vo-mochi-studio-chong-tron-hinh-chan-meo-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698433/mochi_pet/products_v2/quan-ao-20.jpg', 0
FROM products p WHERE p.slug = 'tat-vo-mochi-studio-chong-tron-hinh-chan-meo-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Chai Hồng Tạo Phồng Lông Poodle 530ml', 'sua-tam-sos-pet-chai-hong-tao-phong-long-poodle-530ml-01', 'Sữa Tắm SOS Pet Chai Hồng Tạo Phồng Lông Poodle 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-001', 'Gói tiêu chuẩn', 145000, 42
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-hong-tao-phong-long-poodle-530ml-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-chai-hong-tao-phong-long-poodle-530ml-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655256/mochi_pet/products_v2/sua-tam-01.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-hong-tao-phong-long-poodle-530ml-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Chai Trắng Làm Sáng Lông Trắng 530ml', 'sua-tam-sos-pet-chai-trang-lam-sang-long-trang-530ml-02', 'Sữa Tắm SOS Pet Chai Trắng Làm Sáng Lông Trắng 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-002', 'Gói tiêu chuẩn', 145000, 44
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-trang-lam-sang-long-trang-530ml-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-chai-trang-lam-sang-long-trang-530ml-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655258/mochi_pet/products_v2/sua-tam-02.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-trang-lam-sang-long-trang-530ml-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Chai Xanh Dương Mềm Mượt Lông Dài 530ml', 'sua-tam-sos-pet-chai-xanh-duong-mem-muot-long-dai-530ml-03', 'Sữa Tắm SOS Pet Chai Xanh Dương Mềm Mượt Lông Dài 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-003', 'Gói tiêu chuẩn', 145000, 46
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-xanh-duong-mem-muot-long-dai-530ml-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-chai-xanh-duong-mem-muot-long-dai-530ml-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655260/mochi_pet/products_v2/sua-tam-03.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-xanh-duong-mem-muot-long-dai-530ml-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Chai Xanh Lá Ngừa Ve Rận Dịu Nhẹ 530ml', 'sua-tam-sos-pet-chai-xanh-la-ngua-ve-ran-diu-nhe-530ml-04', 'Sữa Tắm SOS Pet Chai Xanh Lá Ngừa Ve Rận Dịu Nhẹ 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-004', 'Gói tiêu chuẩn', 155000, 48
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-xanh-la-ngua-ve-ran-diu-nhe-530ml-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-chai-xanh-la-ngua-ve-ran-diu-nhe-530ml-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655261/mochi_pet/products_v2/sua-tam-04.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-xanh-la-ngua-ve-ran-diu-nhe-530ml-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Chai Nâu Đỏ Giữ Màu Lông Nâu 530ml', 'sua-tam-sos-pet-chai-nau-do-giu-mau-long-nau-530ml-05', 'Sữa Tắm SOS Pet Chai Nâu Đỏ Giữ Màu Lông Nâu 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-005', 'Gói tiêu chuẩn', 145000, 50
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-nau-do-giu-mau-long-nau-530ml-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-chai-nau-do-giu-mau-long-nau-530ml-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698435/mochi_pet/products_v2/sua-tam-05.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-chai-nau-do-giu-mau-long-nau-530ml-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm TropiClean Dừa & Yến Mạch Dịu Da Nhạy Cảm 355ml', 'sua-tam-tropiclean-dua-yen-mach-diu-da-nhay-cam-355ml-06', 'Sữa Tắm TropiClean Dừa & Yến Mạch Dịu Da Nhạy Cảm 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-006', 'Gói tiêu chuẩn', 245000, 52
FROM products p WHERE p.slug = 'sua-tam-tropiclean-dua-yen-mach-diu-da-nhay-cam-355ml-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-tropiclean-dua-yen-mach-diu-da-nhay-cam-355ml-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698437/mochi_pet/products_v2/sua-tam-06.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-tropiclean-dua-yen-mach-diu-da-nhay-cam-355ml-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm TropiClean Hoa Chamomile Dành Cho Cún Con 355ml', 'sua-tam-tropiclean-hoa-chamomile-danh-cho-cun-con-355ml-07', 'Sữa Tắm TropiClean Hoa Chamomile Dành Cho Cún Con 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-007', 'Gói tiêu chuẩn', 245000, 54
FROM products p WHERE p.slug = 'sua-tam-tropiclean-hoa-chamomile-danh-cho-cun-con-355ml-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-tropiclean-hoa-chamomile-danh-cho-cun-con-355ml-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698439/mochi_pet/products_v2/sua-tam-07.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-tropiclean-hoa-chamomile-danh-cho-cun-con-355ml-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm TropiClean Khử Mùi Hôi Đu đủ & Dừa 355ml', 'sua-tam-tropiclean-khu-mui-hoi-du-du-dua-355ml-08', 'Sữa Tắm TropiClean Khử Mùi Hôi Đu đủ & Dừa 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-008', 'Gói tiêu chuẩn', 255000, 56
FROM products p WHERE p.slug = 'sua-tam-tropiclean-khu-mui-hoi-du-du-dua-355ml-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-tropiclean-khu-mui-hoi-du-du-dua-355ml-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698440/mochi_pet/products_v2/sua-tam-08.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-tropiclean-khu-mui-hoi-du-du-dua-355ml-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm TropiClean Tràm Trà Giảm Ngứa Da 355ml', 'sua-tam-tropiclean-tram-tra-giam-ngua-da-355ml-09', 'Sữa Tắm TropiClean Tràm Trà Giảm Ngứa Da 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-009', 'Gói tiêu chuẩn', 265000, 58
FROM products p WHERE p.slug = 'sua-tam-tropiclean-tram-tra-giam-ngua-da-355ml-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-tropiclean-tram-tra-giam-ngua-da-355ml-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723021/mochi_pet/products_v2/sua-tam-09.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-tropiclean-tram-tra-giam-ngua-da-355ml-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dầu Xả TropiClean Tơ Tằm Dưỡng Bóng Mượt Lông 355ml', 'dau-xa-tropiclean-to-tam-duong-bong-muot-long-355ml-10', 'Dầu Xả TropiClean Tơ Tằm Dưỡng Bóng Mượt Lông 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-010', 'Gói tiêu chuẩn', 250000, 60
FROM products p WHERE p.slug = 'dau-xa-tropiclean-to-tam-duong-bong-muot-long-355ml-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'dau-xa-tropiclean-to-tam-duong-bong-muot-long-355ml-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723022/mochi_pet/products_v2/sua-tam-10.jpg', 0
FROM products p WHERE p.slug = 'dau-xa-tropiclean-to-tam-duong-bong-muot-long-355ml-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm Khô TropiClean Bọt Tuyết Không Cần Xả Nước 220ml', 'sua-tam-kho-tropiclean-bot-tuyet-khong-can-xa-nuoc-220ml-11', 'Sữa Tắm Khô TropiClean Bọt Tuyết Không Cần Xả Nước 220ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-011', 'Gói tiêu chuẩn', 220000, 62
FROM products p WHERE p.slug = 'sua-tam-kho-tropiclean-bot-tuyet-khong-can-xa-nuoc-220ml-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-kho-tropiclean-bot-tuyet-khong-can-xa-nuoc-220ml-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723026/mochi_pet/products_v2/sua-tam-11.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-kho-tropiclean-bot-tuyet-khong-can-xa-nuoc-220ml-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Xịt Dưỡng Lông TropiClean Chống Rối Hương Dừa 236ml', 'xit-duong-long-tropiclean-chong-roi-huong-dua-236ml-12', 'Xịt Dưỡng Lông TropiClean Chống Rối Hương Dừa 236ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-012', 'Gói tiêu chuẩn', 215000, 64
FROM products p WHERE p.slug = 'xit-duong-long-tropiclean-chong-roi-huong-dua-236ml-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'xit-duong-long-tropiclean-chong-roi-huong-dua-236ml-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723027/mochi_pet/products_v2/sua-tam-12.jpg', 0
FROM products p WHERE p.slug = 'xit-duong-long-tropiclean-chong-roi-huong-dua-236ml-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm SOS Pet Dành Riêng Cho Mèo Lông Dài 530ml', 'sua-tam-sos-pet-danh-rieng-cho-meo-long-dai-530ml-13', 'Sữa Tắm SOS Pet Dành Riêng Cho Mèo Lông Dài 530ml chính hãng SOS Pet, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'SOS Pet'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-013', 'Gói tiêu chuẩn', 150000, 66
FROM products p WHERE p.slug = 'sua-tam-sos-pet-danh-rieng-cho-meo-long-dai-530ml-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-sos-pet-danh-rieng-cho-meo-long-dai-530ml-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673730/mochi_pet/products_v2/sua-tam-13.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-sos-pet-danh-rieng-cho-meo-long-dai-530ml-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm Khô Mochi Studio Bọt Nano Hoa Cúc 150ml', 'sua-tam-kho-mochi-studio-bot-nano-hoa-cuc-150ml-14', 'Sữa Tắm Khô Mochi Studio Bọt Nano Hoa Cúc 150ml chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-014', 'Gói tiêu chuẩn', 119000, 68
FROM products p WHERE p.slug = 'sua-tam-kho-mochi-studio-bot-nano-hoa-cuc-150ml-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-kho-mochi-studio-bot-nano-hoa-cuc-150ml-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673732/mochi_pet/products_v2/sua-tam-14.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-kho-mochi-studio-bot-nano-hoa-cuc-150ml-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dung Dịch Vệ Sinh Tai TropiClean Chiết Xuất Tự Nhiên 118ml', 'dung-dich-ve-sinh-tai-tropiclean-chiet-xuat-tu-nhien-118ml-15', 'Dung Dịch Vệ Sinh Tai TropiClean Chiết Xuất Tự Nhiên 118ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-015', 'Gói tiêu chuẩn', 185000, 70
FROM products p WHERE p.slug = 'dung-dich-ve-sinh-tai-tropiclean-chiet-xuat-tu-nhien-118ml-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'dung-dich-ve-sinh-tai-tropiclean-chiet-xuat-tu-nhien-118ml-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673733/mochi_pet/products_v2/sua-tam-15.jpg', 0
FROM products p WHERE p.slug = 'dung-dich-ve-sinh-tai-tropiclean-chiet-xuat-tu-nhien-118ml-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nước Hoa Khử Mùi Mochi Studio Hương Phấn Em Bé 100ml', 'nuoc-hoa-khu-mui-mochi-studio-huong-phan-em-be-100ml-16', 'Nước Hoa Khử Mùi Mochi Studio Hương Phấn Em Bé 100ml chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-016', 'Gói tiêu chuẩn', 125000, 72
FROM products p WHERE p.slug = 'nuoc-hoa-khu-mui-mochi-studio-huong-phan-em-be-100ml-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nuoc-hoa-khu-mui-mochi-studio-huong-phan-em-be-100ml-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673735/mochi_pet/products_v2/sua-tam-16.jpg', 0
FROM products p WHERE p.slug = 'nuoc-hoa-khu-mui-mochi-studio-huong-phan-em-be-100ml-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Khăn Ướt Tắm Khô Mochi Studio Lô Hội Gói 80 Tờ', 'khan-uot-tam-kho-mochi-studio-lo-hoi-goi-80-to-17', 'Khăn Ướt Tắm Khô Mochi Studio Lô Hội Gói 80 Tờ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-017', 'Gói tiêu chuẩn', 55000, 74
FROM products p WHERE p.slug = 'khan-uot-tam-kho-mochi-studio-lo-hoi-goi-80-to-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'khan-uot-tam-kho-mochi-studio-lo-hoi-goi-80-to-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673737/mochi_pet/products_v2/sua-tam-17.jpg', 0
FROM products p WHERE p.slug = 'khan-uot-tam-kho-mochi-studio-lo-hoi-goi-80-to-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Kem Dưỡng Đệm Chân Mochi Studio Sáp Ong Tự Nhiên 50g', 'kem-duong-dem-chan-mochi-studio-sap-ong-tu-nhien-50g-18', 'Kem Dưỡng Đệm Chân Mochi Studio Sáp Ong Tự Nhiên 50g chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-018', 'Gói tiêu chuẩn', 95000, 76
FROM products p WHERE p.slug = 'kem-duong-dem-chan-mochi-studio-sap-ong-tu-nhien-50g-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'kem-duong-dem-chan-mochi-studio-sap-ong-tu-nhien-50g-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673739/mochi_pet/products_v2/sua-tam-18.jpg', 0
FROM products p WHERE p.slug = 'kem-duong-dem-chan-mochi-studio-sap-ong-tu-nhien-50g-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bọt Rửa Chân Mochi Studio Đầu Cọ Silicon Tiện Lợi 150ml', 'bot-rua-chan-mochi-studio-dau-co-silicon-tien-loi-150ml-19', 'Bọt Rửa Chân Mochi Studio Đầu Cọ Silicon Tiện Lợi 150ml chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-019', 'Gói tiêu chuẩn', 135000, 78
FROM products p WHERE p.slug = 'bot-rua-chan-mochi-studio-dau-co-silicon-tien-loi-150ml-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'bot-rua-chan-mochi-studio-dau-co-silicon-tien-loi-150ml-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673741/mochi_pet/products_v2/sua-tam-19.jpg', 0
FROM products p WHERE p.slug = 'bot-rua-chan-mochi-studio-dau-co-silicon-tien-loi-150ml-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Sữa Tắm TropiClean 2 Trong 1 Berry & Dừa Tươi Mát 355ml', 'sua-tam-tropiclean-2-trong-1-berry-dua-tuoi-mat-355ml-20', 'Sữa Tắm TropiClean 2 Trong 1 Berry & Dừa Tươi Mát 355ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'sua-tam' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-SUA-020', 'Gói tiêu chuẩn', 249000, 80
FROM products p WHERE p.slug = 'sua-tam-tropiclean-2-trong-1-berry-dua-tuoi-mat-355ml-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sua-tam-tropiclean-2-trong-1-berry-dua-tuoi-mat-355ml-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673743/mochi_pet/products_v2/sua-tam-20.jpg', 0
FROM products p WHERE p.slug = 'sua-tam-tropiclean-2-trong-1-berry-dua-tuoi-mat-355ml-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Classic Cao Su Đỏ Nhồi Thức Ăn Size M', 'do-choi-kong-classic-cao-su-do-nhoi-thuc-an-size-m-01', 'Đồ Chơi KONG Classic Cao Su Đỏ Nhồi Thức Ăn Size M chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--001', 'Tiêu chuẩn', 265000, 42
FROM products p WHERE p.slug = 'do-choi-kong-classic-cao-su-do-nhoi-thuc-an-size-m-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-classic-cao-su-do-nhoi-thuc-an-size-m-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673692/mochi_pet/products_v2/do-choi-01.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-classic-cao-su-do-nhoi-thuc-an-size-m-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Puppy Cao Su Mềm Hồng Cho Cún Con', 'do-choi-kong-puppy-cao-su-mem-hong-cho-cun-con-02', 'Đồ Chơi KONG Puppy Cao Su Mềm Hồng Cho Cún Con chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--002', 'Tiêu chuẩn', 235000, 44
FROM products p WHERE p.slug = 'do-choi-kong-puppy-cao-su-mem-hong-cho-cun-con-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-puppy-cao-su-mem-hong-cho-cun-con-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673694/mochi_pet/products_v2/do-choi-02.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-puppy-cao-su-mem-hong-cho-cun-con-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Extreme Đen Siêu Bền Cho Cún Lớn', 'do-choi-kong-extreme-den-sieu-ben-cho-cun-lon-03', 'Đồ Chơi KONG Extreme Đen Siêu Bền Cho Cún Lớn chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--003', 'Tiêu chuẩn', 310000, 46
FROM products p WHERE p.slug = 'do-choi-kong-extreme-den-sieu-ben-cho-cun-lon-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-extreme-den-sieu-ben-cho-cun-lon-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673696/mochi_pet/products_v2/do-choi-03.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-extreme-den-sieu-ben-cho-cun-lon-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Wubba Xanh Dương Đuôi Vải Phát Tiếng', 'do-choi-kong-wubba-xanh-duong-duoi-vai-phat-tieng-04', 'Đồ Chơi KONG Wubba Xanh Dương Đuôi Vải Phát Tiếng chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--004', 'Tiêu chuẩn', 245000, 48
FROM products p WHERE p.slug = 'do-choi-kong-wubba-xanh-duong-duoi-vai-phat-tieng-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-wubba-xanh-duong-duoi-vai-phat-tieng-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673698/mochi_pet/products_v2/do-choi-04.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-wubba-xanh-duong-duoi-vai-phat-tieng-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Thú Nhồi Bông Vịt Vàng Kêu Chít Chít', 'do-choi-gigwi-thu-nhoi-bong-vit-vang-keu-chit-chit-05', 'Đồ Chơi GiGwi Thú Nhồi Bông Vịt Vàng Kêu Chít Chít chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--005', 'Tiêu chuẩn', 135000, 50
FROM products p WHERE p.slug = 'do-choi-gigwi-thu-nhoi-bong-vit-vang-keu-chit-chit-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-thu-nhoi-bong-vit-vang-keu-chit-chit-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673699/mochi_pet/products_v2/do-choi-05.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-thu-nhoi-bong-vit-vang-keu-chit-chit-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Bóng Gai Cao Su Xanh Phát Sáng', 'do-choi-gigwi-bong-gai-cao-su-xanh-phat-sang-06', 'Đồ Chơi GiGwi Bóng Gai Cao Su Xanh Phát Sáng chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--006', 'Tiêu chuẩn', 115000, 52
FROM products p WHERE p.slug = 'do-choi-gigwi-bong-gai-cao-su-xanh-phat-sang-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-bong-gai-cao-su-xanh-phat-sang-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673701/mochi_pet/products_v2/do-choi-06.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-bong-gai-cao-su-xanh-phat-sang-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Cần Câu Lông Vũ Bảy Màu Cho Mèo', 'do-choi-gigwi-can-cau-long-vu-bay-mau-cho-meo-07', 'Đồ Chơi GiGwi Cần Câu Lông Vũ Bảy Màu Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--007', 'Tiêu chuẩn', 85000, 54
FROM products p WHERE p.slug = 'do-choi-gigwi-can-cau-long-vu-bay-mau-cho-meo-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-can-cau-long-vu-bay-mau-cho-meo-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673704/mochi_pet/products_v2/do-choi-07.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-can-cau-long-vu-bay-mau-cho-meo-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Chuột Nhồi Bạc Hà Mèo Catnip', 'do-choi-gigwi-chuot-nhoi-bac-ha-meo-catnip-08', 'Đồ Chơi GiGwi Chuột Nhồi Bạc Hà Mèo Catnip chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--008', 'Tiêu chuẩn', 69000, 56
FROM products p WHERE p.slug = 'do-choi-gigwi-chuot-nhoi-bac-ha-meo-catnip-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-chuot-nhoi-bac-ha-meo-catnip-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673705/mochi_pet/products_v2/do-choi-08.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-chuot-nhoi-bac-ha-meo-catnip-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Tháp Bóng 3 Tầng Tự Lăn Cho Mèo', 'do-choi-gigwi-thap-bong-3-tang-tu-lan-cho-meo-09', 'Đồ Chơi GiGwi Tháp Bóng 3 Tầng Tự Lăn Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--009', 'Tiêu chuẩn', 149000, 58
FROM products p WHERE p.slug = 'do-choi-gigwi-thap-bong-3-tang-tu-lan-cho-meo-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-thap-bong-3-tang-tu-lan-cho-meo-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673707/mochi_pet/products_v2/do-choi-09.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-thap-bong-3-tang-tu-lan-cho-meo-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Dây Thừng Bện Đôi Kéo Co Cho Cún', 'do-choi-gigwi-day-thung-ben-doi-keo-co-cho-cun-10', 'Đồ Chơi GiGwi Dây Thừng Bện Đôi Kéo Co Cho Cún chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--010', 'Tiêu chuẩn', 95000, 60
FROM products p WHERE p.slug = 'do-choi-gigwi-day-thung-ben-doi-keo-co-cho-cun-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-day-thung-ben-doi-keo-co-cho-cun-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673709/mochi_pet/products_v2/do-choi-10.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-day-thung-ben-doi-keo-co-cho-cun-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Cozie Cừu Bông Trắng Mềm Mại', 'do-choi-kong-cozie-cuu-bong-trang-mem-mai-11', 'Đồ Chơi KONG Cozie Cừu Bông Trắng Mềm Mại chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--011', 'Tiêu chuẩn', 195000, 62
FROM products p WHERE p.slug = 'do-choi-kong-cozie-cuu-bong-trang-mem-mai-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-cozie-cuu-bong-trang-mem-mai-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673711/mochi_pet/products_v2/do-choi-11.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-cozie-cuu-bong-trang-mem-mai-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Xương Cao Su Hương Bạc Hà Sạch Răng', 'do-choi-gigwi-xuong-cao-su-huong-bac-ha-sach-rang-12', 'Đồ Chơi GiGwi Xương Cao Su Hương Bạc Hà Sạch Răng chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--012', 'Tiêu chuẩn', 119000, 64
FROM products p WHERE p.slug = 'do-choi-gigwi-xuong-cao-su-huong-bac-ha-sach-rang-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-xuong-cao-su-huong-bac-ha-sach-rang-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673712/mochi_pet/products_v2/do-choi-12.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-xuong-cao-su-huong-bac-ha-sach-rang-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Đĩa Bay Cao Su Cam Tập Bắt Bóng', 'do-choi-gigwi-dia-bay-cao-su-cam-tap-bat-bong-13', 'Đồ Chơi GiGwi Đĩa Bay Cao Su Cam Tập Bắt Bóng chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--013', 'Tiêu chuẩn', 129000, 66
FROM products p WHERE p.slug = 'do-choi-gigwi-dia-bay-cao-su-cam-tap-bat-bong-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-dia-bay-cao-su-cam-tap-bat-bong-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673714/mochi_pet/products_v2/do-choi-13.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-dia-bay-cao-su-cam-tap-bat-bong-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Bàn Cào Móng Bìa Carton Hình Sofa', 'do-choi-gigwi-ban-cao-mong-bia-carton-hinh-sofa-14', 'Đồ Chơi GiGwi Bàn Cào Móng Bìa Carton Hình Sofa chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--014', 'Tiêu chuẩn', 175000, 68
FROM products p WHERE p.slug = 'do-choi-gigwi-ban-cao-mong-bia-carton-hinh-sofa-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-ban-cao-mong-bia-carton-hinh-sofa-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673716/mochi_pet/products_v2/do-choi-14.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-ban-cao-mong-bia-carton-hinh-sofa-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Đường Hầm Vải Gấp Gọn 3 Ngã Cho Mèo', 'do-choi-gigwi-duong-ham-vai-gap-gon-3-nga-cho-meo-15', 'Đồ Chơi GiGwi Đường Hầm Vải Gấp Gọn 3 Ngã Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--015', 'Tiêu chuẩn', 215000, 70
FROM products p WHERE p.slug = 'do-choi-gigwi-duong-ham-vai-gap-gon-3-nga-cho-meo-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-duong-ham-vai-gap-gon-3-nga-cho-meo-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673718/mochi_pet/products_v2/do-choi-15.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-duong-ham-vai-gap-gon-3-nga-cho-meo-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Bóng Lăn Tự Động Sạc USB Cho Mèo', 'do-choi-gigwi-bong-lan-tu-dong-sac-usb-cho-meo-16', 'Đồ Chơi GiGwi Bóng Lăn Tự Động Sạc USB Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--016', 'Tiêu chuẩn', 245000, 72
FROM products p WHERE p.slug = 'do-choi-gigwi-bong-lan-tu-dong-sac-usb-cho-meo-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-bong-lan-tu-dong-sac-usb-cho-meo-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798673720/mochi_pet/products_v2/do-choi-16.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-bong-lan-tu-dong-sac-usb-cho-meo-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Cá Hồi Nhồi Bông Giật Đuôi Cho Mèo', 'do-choi-gigwi-ca-hoi-nhoi-bong-giat-duoi-cho-meo-17', 'Đồ Chơi GiGwi Cá Hồi Nhồi Bông Giật Đuôi Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--017', 'Tiêu chuẩn', 165000, 74
FROM products p WHERE p.slug = 'do-choi-gigwi-ca-hoi-nhoi-bong-giat-duoi-cho-meo-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-ca-hoi-nhoi-bong-giat-duoi-cho-meo-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722957/mochi_pet/products_v2/do-choi-17.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-ca-hoi-nhoi-bong-giat-duoi-cho-meo-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi KONG Goodie Bone Đỏ Nhồi Bánh Thưởng', 'do-choi-kong-goodie-bone-do-nhoi-banh-thuong-18', 'Đồ Chơi KONG Goodie Bone Đỏ Nhồi Bánh Thưởng chính hãng KONG, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'KONG'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--018', 'Tiêu chuẩn', 255000, 76
FROM products p WHERE p.slug = 'do-choi-kong-goodie-bone-do-nhoi-banh-thuong-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-kong-goodie-bone-do-nhoi-banh-thuong-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722959/mochi_pet/products_v2/do-choi-18.jpg', 0
FROM products p WHERE p.slug = 'do-choi-kong-goodie-bone-do-nhoi-banh-thuong-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Khay Tìm Thức Ăn Tăng IQ Cho Boss', 'do-choi-gigwi-khay-tim-thuc-an-tang-iq-cho-boss-19', 'Đồ Chơi GiGwi Khay Tìm Thức Ăn Tăng IQ Cho Boss chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--019', 'Tiêu chuẩn', 189000, 78
FROM products p WHERE p.slug = 'do-choi-gigwi-khay-tim-thuc-an-tang-iq-cho-boss-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-khay-tim-thuc-an-tang-iq-cho-boss-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722961/mochi_pet/products_v2/do-choi-19.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-khay-tim-thuc-an-tang-iq-cho-boss-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Đồ Chơi GiGwi Trụ Cào Móng Quả Dứa Vàng Cho Mèo', 'do-choi-gigwi-tru-cao-mong-qua-dua-vang-cho-meo-20', 'Đồ Chơi GiGwi Trụ Cào Móng Quả Dứa Vàng Cho Mèo chính hãng GiGwi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'do-choi' AND b.name = 'GiGwi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DO--020', 'Tiêu chuẩn', 285000, 80
FROM products p WHERE p.slug = 'do-choi-gigwi-tru-cao-mong-qua-dua-vang-cho-meo-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'do-choi-gigwi-tru-cao-mong-qua-dua-vang-cho-meo-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722962/mochi_pet/products_v2/do-choi-20.jpg', 0
FROM products p WHERE p.slug = 'do-choi-gigwi-tru-cao-mong-qua-dua-vang-cho-meo-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Nhai NexGard Cho Chó 2-4kg Vị Bò Hầm Hộp 1 Viên', 'vien-nhai-nexgard-cho-cho-2-4kg-vi-bo-ham-hop-1-vien-01', 'Viên Nhai NexGard Cho Chó 2-4kg Vị Bò Hầm Hộp 1 Viên chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--001', 'Gói tiêu chuẩn', 185000, 42
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-2-4kg-vi-bo-ham-hop-1-vien-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-nhai-nexgard-cho-cho-2-4kg-vi-bo-ham-hop-1-vien-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655270/mochi_pet/products_v2/ve-ran-giun-01.jpg', 0
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-2-4kg-vi-bo-ham-hop-1-vien-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Nhai NexGard Cho Chó 4-10kg Diệt Ve Rận Hộp 1 Viên', 'vien-nhai-nexgard-cho-cho-4-10kg-diet-ve-ran-hop-1-vien-02', 'Viên Nhai NexGard Cho Chó 4-10kg Diệt Ve Rận Hộp 1 Viên chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--002', 'Gói tiêu chuẩn', 215000, 44
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-4-10kg-diet-ve-ran-hop-1-vien-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-nhai-nexgard-cho-cho-4-10kg-diet-ve-ran-hop-1-vien-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655271/mochi_pet/products_v2/ve-ran-giun-02.jpg', 0
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-4-10kg-diet-ve-ran-hop-1-vien-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Nhai NexGard Cho Chó 10-25kg Diệt Ve Rận Hộp 1 Viên', 'vien-nhai-nexgard-cho-cho-10-25kg-diet-ve-ran-hop-1-vien-03', 'Viên Nhai NexGard Cho Chó 10-25kg Diệt Ve Rận Hộp 1 Viên chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--003', 'Gói tiêu chuẩn', 245000, 46
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-10-25kg-diet-ve-ran-hop-1-vien-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-nhai-nexgard-cho-cho-10-25kg-diet-ve-ran-hop-1-vien-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655273/mochi_pet/products_v2/ve-ran-giun-03.jpg', 0
FROM products p WHERE p.slug = 'vien-nhai-nexgard-cho-cho-10-25kg-diet-ve-ran-hop-1-vien-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Nhai NexGard Spectra Cho Chó 3.5-7.5kg Tẩy Giun & Ve', 'vien-nhai-nexgard-spectra-cho-cho-3-5-7-5kg-tay-giun-ve-04', 'Viên Nhai NexGard Spectra Cho Chó 3.5-7.5kg Tẩy Giun & Ve chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--004', 'Gói tiêu chuẩn', 275000, 48
FROM products p WHERE p.slug = 'vien-nhai-nexgard-spectra-cho-cho-3-5-7-5kg-tay-giun-ve-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-nhai-nexgard-spectra-cho-cho-3-5-7-5kg-tay-giun-ve-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655275/mochi_pet/products_v2/ve-ran-giun-04.jpg', 0
FROM products p WHERE p.slug = 'vien-nhai-nexgard-spectra-cho-cho-3-5-7-5kg-tay-giun-ve-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Nhai NexGard Spectra Cho Chó 7.5-15kg Tẩy Giun & Ve', 'vien-nhai-nexgard-spectra-cho-cho-7-5-15kg-tay-giun-ve-05', 'Viên Nhai NexGard Spectra Cho Chó 7.5-15kg Tẩy Giun & Ve chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--005', 'Gói tiêu chuẩn', 310000, 50
FROM products p WHERE p.slug = 'vien-nhai-nexgard-spectra-cho-cho-7-5-15kg-tay-giun-ve-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-nhai-nexgard-spectra-cho-cho-7-5-15kg-tay-giun-ve-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723036/mochi_pet/products_v2/ve-ran-giun-05.jpg', 0
FROM products p WHERE p.slug = 'vien-nhai-nexgard-spectra-cho-cho-7-5-15kg-tay-giun-ve-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy Frontline Plus Cho Mèo Diệt Ve Bọ Chét 1 Tuýp', 'nho-gay-frontline-plus-cho-meo-diet-ve-bo-chet-1-tuyp-06', 'Nhỏ Gáy Frontline Plus Cho Mèo Diệt Ve Bọ Chét 1 Tuýp chính hãng Frontline, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Frontline'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--006', 'Gói tiêu chuẩn', 145000, 52
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-meo-diet-ve-bo-chet-1-tuyp-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-frontline-plus-cho-meo-diet-ve-bo-chet-1-tuyp-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723038/mochi_pet/products_v2/ve-ran-giun-06.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-meo-diet-ve-bo-chet-1-tuyp-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy Frontline Plus Cho Chó Dưới 10kg 1 Tuýp', 'nho-gay-frontline-plus-cho-cho-duoi-10kg-1-tuyp-07', 'Nhỏ Gáy Frontline Plus Cho Chó Dưới 10kg 1 Tuýp chính hãng Frontline, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Frontline'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--007', 'Gói tiêu chuẩn', 165000, 54
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-duoi-10kg-1-tuyp-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-frontline-plus-cho-cho-duoi-10kg-1-tuyp-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723039/mochi_pet/products_v2/ve-ran-giun-07.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-duoi-10kg-1-tuyp-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy Frontline Plus Cho Chó 10-20kg 1 Tuýp', 'nho-gay-frontline-plus-cho-cho-10-20kg-1-tuyp-08', 'Nhỏ Gáy Frontline Plus Cho Chó 10-20kg 1 Tuýp chính hãng Frontline, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Frontline'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--008', 'Gói tiêu chuẩn', 195000, 56
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-10-20kg-1-tuyp-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-frontline-plus-cho-cho-10-20kg-1-tuyp-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723041/mochi_pet/products_v2/ve-ran-giun-08.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-10-20kg-1-tuyp-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy Frontline Plus Cho Chó 20-40kg 1 Tuýp', 'nho-gay-frontline-plus-cho-cho-20-40kg-1-tuyp-09', 'Nhỏ Gáy Frontline Plus Cho Chó 20-40kg 1 Tuýp chính hãng Frontline, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Frontline'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--009', 'Gói tiêu chuẩn', 225000, 58
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-20-40kg-1-tuyp-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-frontline-plus-cho-cho-20-40kg-1-tuyp-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698472/mochi_pet/products_v2/ve-ran-giun-09.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-frontline-plus-cho-cho-20-40kg-1-tuyp-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Xịt Ve Rận Frontline Spray Cho Chó Mèo Chai 100ml', 'xit-ve-ran-frontline-spray-cho-cho-meo-chai-100ml-10', 'Xịt Ve Rận Frontline Spray Cho Chó Mèo Chai 100ml chính hãng Frontline, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Frontline'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--010', 'Gói tiêu chuẩn', 285000, 60
FROM products p WHERE p.slug = 'xit-ve-ran-frontline-spray-cho-cho-meo-chai-100ml-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'xit-ve-ran-frontline-spray-cho-cho-meo-chai-100ml-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698474/mochi_pet/products_v2/ve-ran-giun-10.jpg', 0
FROM products p WHERE p.slug = 'xit-ve-ran-frontline-spray-cho-cho-meo-chai-100ml-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Đuổi Ve Rận Thảo Mộc Mochi Studio Cho Cún', 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-cun-11', 'Vòng Cổ Đuổi Ve Rận Thảo Mộc Mochi Studio Cho Cún chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--011', 'Gói tiêu chuẩn', 99000, 62
FROM products p WHERE p.slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-cun-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-cun-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698476/mochi_pet/products_v2/ve-ran-giun-11.jpg', 0
FROM products p WHERE p.slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-cun-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Đuổi Ve Rận Thảo Mộc Mochi Studio Cho Mèo', 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-meo-12', 'Vòng Cổ Đuổi Ve Rận Thảo Mộc Mochi Studio Cho Mèo chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--012', 'Gói tiêu chuẩn', 89000, 64
FROM products p WHERE p.slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-meo-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-meo-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698478/mochi_pet/products_v2/ve-ran-giun-12.jpg', 0
FROM products p WHERE p.slug = 'vong-co-duoi-ve-ran-thao-moc-mochi-studio-cho-meo-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Tẩy Giun Sán Drontal Vị Thịt Cho Chó 1 Viên', 'vien-tay-giun-san-drontal-vi-thit-cho-cho-1-vien-13', 'Viên Tẩy Giun Sán Drontal Vị Thịt Cho Chó 1 Viên chính hãng Drontal, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Drontal'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--013', 'Gói tiêu chuẩn', 65000, 66
FROM products p WHERE p.slug = 'vien-tay-giun-san-drontal-vi-thit-cho-cho-1-vien-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-tay-giun-san-drontal-vi-thit-cho-cho-1-vien-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698480/mochi_pet/products_v2/ve-ran-giun-13.jpg', 0
FROM products p WHERE p.slug = 'vien-tay-giun-san-drontal-vi-thit-cho-cho-1-vien-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Viên Tẩy Giun Sán Drontal Cho Mèo 1 Viên', 'vien-tay-giun-san-drontal-cho-meo-1-vien-14', 'Viên Tẩy Giun Sán Drontal Cho Mèo 1 Viên chính hãng Drontal, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Drontal'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--014', 'Gói tiêu chuẩn', 75000, 68
FROM products p WHERE p.slug = 'vien-tay-giun-san-drontal-cho-meo-1-vien-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vien-tay-giun-san-drontal-cho-meo-1-vien-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698481/mochi_pet/products_v2/ve-ran-giun-14.jpg', 0
FROM products p WHERE p.slug = 'vien-tay-giun-san-drontal-cho-meo-1-vien-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Xịt Diệt Ve Rận & Khử Trùng Chuồng Trại Mochi 250ml', 'xit-diet-ve-ran-khu-trung-chuong-trai-mochi-250ml-15', 'Xịt Diệt Ve Rận & Khử Trùng Chuồng Trại Mochi 250ml chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--015', 'Gói tiêu chuẩn', 129000, 70
FROM products p WHERE p.slug = 'xit-diet-ve-ran-khu-trung-chuong-trai-mochi-250ml-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'xit-diet-ve-ran-khu-trung-chuong-trai-mochi-250ml-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698483/mochi_pet/products_v2/ve-ran-giun-15.jpg', 0
FROM products p WHERE p.slug = 'xit-diet-ve-ran-khu-trung-chuong-trai-mochi-250ml-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Lược Chải Ve Rận Răng Khít Thép Không Gỉ Mochi', 'luoc-chai-ve-ran-rang-khit-thep-khong-gi-mochi-16', 'Lược Chải Ve Rận Răng Khít Thép Không Gỉ Mochi chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--016', 'Gói tiêu chuẩn', 59000, 72
FROM products p WHERE p.slug = 'luoc-chai-ve-ran-rang-khit-thep-khong-gi-mochi-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'luoc-chai-ve-ran-rang-khit-thep-khong-gi-mochi-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698485/mochi_pet/products_v2/ve-ran-giun-16.jpg', 0
FROM products p WHERE p.slug = 'luoc-chai-ve-ran-rang-khit-thep-khong-gi-mochi-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhíp Gắp Ve Rận Chuyên Dụng Mochi Studio Bộ 2 Cây', 'nhip-gap-ve-ran-chuyen-dung-mochi-studio-bo-2-cay-17', 'Nhíp Gắp Ve Rận Chuyên Dụng Mochi Studio Bộ 2 Cây chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--017', 'Gói tiêu chuẩn', 45000, 74
FROM products p WHERE p.slug = 'nhip-gap-ve-ran-chuyen-dung-mochi-studio-bo-2-cay-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nhip-gap-ve-ran-chuyen-dung-mochi-studio-bo-2-cay-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698487/mochi_pet/products_v2/ve-ran-giun-17.jpg', 0
FROM products p WHERE p.slug = 'nhip-gap-ve-ran-chuyen-dung-mochi-studio-bo-2-cay-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy NexGard Combo Toàn Diện Cho Mèo Dưới 2.5kg', 'nho-gay-nexgard-combo-toan-dien-cho-meo-duoi-2-5kg-18', 'Nhỏ Gáy NexGard Combo Toàn Diện Cho Mèo Dưới 2.5kg chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--018', 'Gói tiêu chuẩn', 235000, 76
FROM products p WHERE p.slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-duoi-2-5kg-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-duoi-2-5kg-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698489/mochi_pet/products_v2/ve-ran-giun-18.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-duoi-2-5kg-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhỏ Gáy NexGard Combo Toàn Diện Cho Mèo 2.5-7.5kg', 'nho-gay-nexgard-combo-toan-dien-cho-meo-2-5-7-5kg-19', 'Nhỏ Gáy NexGard Combo Toàn Diện Cho Mèo 2.5-7.5kg chính hãng NexGard, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'NexGard'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--019', 'Gói tiêu chuẩn', 265000, 78
FROM products p WHERE p.slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-2-5-7-5kg-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-2-5-7-5kg-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698490/mochi_pet/products_v2/ve-ran-giun-19.jpg', 0
FROM products p WHERE p.slug = 'nho-gay-nexgard-combo-toan-dien-cho-meo-2-5-7-5kg-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bột Phấn Thảo Dược Ngừa Ve Rận Tắm Khô Mochi 150g', 'bot-phan-thao-duoc-ngua-ve-ran-tam-kho-mochi-150g-20', 'Bột Phấn Thảo Dược Ngừa Ve Rận Tắm Khô Mochi 150g chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 've-ran-giun' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VE--020', 'Gói tiêu chuẩn', 95000, 80
FROM products p WHERE p.slug = 'bot-phan-thao-duoc-ngua-ve-ran-tam-kho-mochi-150g-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'bot-phan-thao-duoc-ngua-ve-ran-tam-kho-mochi-150g-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698492/mochi_pet/products_v2/ve-ran-giun-20.jpg', 0
FROM products p WHERE p.slug = 'bot-phan-thao-duoc-ngua-ve-ran-tam-kho-mochi-150g-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Máy Cho Ăn Tự Động PETKIT Fresh Element Mini Camera', 'may-cho-an-tu-dong-petkit-fresh-element-mini-camera-01', 'Máy Cho Ăn Tự Động PETKIT Fresh Element Mini Camera chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-001', 'Tiêu chuẩn', 1890000, 42
FROM products p WHERE p.slug = 'may-cho-an-tu-dong-petkit-fresh-element-mini-camera-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'may-cho-an-tu-dong-petkit-fresh-element-mini-camera-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698442/mochi_pet/products_v2/vat-dung-01.jpg', 0
FROM products p WHERE p.slug = 'may-cho-an-tu-dong-petkit-fresh-element-mini-camera-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Máy Lọc Nước Tuần Hoàn PETKIT Eversweet 3 Pro Inox', 'may-loc-nuoc-tuan-hoan-petkit-eversweet-3-pro-inox-02', 'Máy Lọc Nước Tuần Hoàn PETKIT Eversweet 3 Pro Inox chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-002', 'Tiêu chuẩn', 950000, 44
FROM products p WHERE p.slug = 'may-loc-nuoc-tuan-hoan-petkit-eversweet-3-pro-inox-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'may-loc-nuoc-tuan-hoan-petkit-eversweet-3-pro-inox-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698444/mochi_pet/products_v2/vat-dung-02.jpg', 0
FROM products p WHERE p.slug = 'may-loc-nuoc-tuan-hoan-petkit-eversweet-3-pro-inox-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhà Vệ Sinh Mèo Tự Động PETKIT Pura X Thông Minh', 'nha-ve-sinh-meo-tu-dong-petkit-pura-x-thong-minh-03', 'Nhà Vệ Sinh Mèo Tự Động PETKIT Pura X Thông Minh chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-003', 'Tiêu chuẩn', 7900000, 46
FROM products p WHERE p.slug = 'nha-ve-sinh-meo-tu-dong-petkit-pura-x-thong-minh-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nha-ve-sinh-meo-tu-dong-petkit-pura-x-thong-minh-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698446/mochi_pet/products_v2/vat-dung-03.jpg', 0
FROM products p WHERE p.slug = 'nha-ve-sinh-meo-tu-dong-petkit-pura-x-thong-minh-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bát Ăn Đôi PETKIT Nghiêng 15 Độ Bảo Vệ Cột Sống Cổ', 'bat-an-doi-petkit-nghieng-15-do-bao-ve-cot-song-co-04', 'Bát Ăn Đôi PETKIT Nghiêng 15 Độ Bảo Vệ Cột Sống Cổ chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-004', 'Tiêu chuẩn', 245000, 48
FROM products p WHERE p.slug = 'bat-an-doi-petkit-nghieng-15-do-bao-ve-cot-song-co-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'bat-an-doi-petkit-nghieng-15-do-bao-ve-cot-song-co-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698448/mochi_pet/products_v2/vat-dung-04.jpg', 0
FROM products p WHERE p.slug = 'bat-an-doi-petkit-nghieng-15-do-bao-ve-cot-song-co-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Balo Phi Hành Gia PETKIT Breezy Có Quạt Gió & Đèn LED', 'balo-phi-hanh-gia-petkit-breezy-co-quat-gio-den-led-05', 'Balo Phi Hành Gia PETKIT Breezy Có Quạt Gió & Đèn LED chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-005', 'Tiêu chuẩn', 1150000, 50
FROM products p WHERE p.slug = 'balo-phi-hanh-gia-petkit-breezy-co-quat-gio-den-led-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'balo-phi-hanh-gia-petkit-breezy-co-quat-gio-den-led-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698450/mochi_pet/products_v2/vat-dung-05.jpg', 0
FROM products p WHERE p.slug = 'balo-phi-hanh-gia-petkit-breezy-co-quat-gio-den-led-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cân Điện Tử Kiêm Bát Ăn PETKIT Cybertail Đo Khẩu Phần', 'can-dien-tu-kiem-bat-an-petkit-cybertail-do-khau-phan-06', 'Cân Điện Tử Kiêm Bát Ăn PETKIT Cybertail Đo Khẩu Phần chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-006', 'Tiêu chuẩn', 390000, 52
FROM products p WHERE p.slug = 'can-dien-tu-kiem-bat-an-petkit-cybertail-do-khau-phan-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'can-dien-tu-kiem-bat-an-petkit-cybertail-do-khau-phan-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698452/mochi_pet/products_v2/vat-dung-06.jpg', 0
FROM products p WHERE p.slug = 'can-dien-tu-kiem-bat-an-petkit-cybertail-do-khau-phan-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Chén Ăn Chống Gù Mochi Studio Gốm Sứ Tai Mèo Hồng', 'chen-an-chong-gu-mochi-studio-gom-su-tai-meo-hong-07', 'Chén Ăn Chống Gù Mochi Studio Gốm Sứ Tai Mèo Hồng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-007', 'Tiêu chuẩn', 149000, 54
FROM products p WHERE p.slug = 'chen-an-chong-gu-mochi-studio-gom-su-tai-meo-hong-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'chen-an-chong-gu-mochi-studio-gom-su-tai-meo-hong-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698454/mochi_pet/products_v2/vat-dung-07.jpg', 0
FROM products p WHERE p.slug = 'chen-an-chong-gu-mochi-studio-gom-su-tai-meo-hong-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nệm Ngủ Mochi Studio Vải Nhung Tròn Êm Ái Size M', 'nem-ngu-mochi-studio-vai-nhung-tron-em-ai-size-m-08', 'Nệm Ngủ Mochi Studio Vải Nhung Tròn Êm Ái Size M chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-008', 'Tiêu chuẩn', 295000, 56
FROM products p WHERE p.slug = 'nem-ngu-mochi-studio-vai-nhung-tron-em-ai-size-m-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nem-ngu-mochi-studio-vai-nhung-tron-em-ai-size-m-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698456/mochi_pet/products_v2/vat-dung-08.jpg', 0
FROM products p WHERE p.slug = 'nem-ngu-mochi-studio-vai-nhung-tron-em-ai-size-m-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Nhà Ngủ Mochi Studio Hình Lều Vải Canvas Cho Boss', 'nha-ngu-mochi-studio-hinh-leu-vai-canvas-cho-boss-09', 'Nhà Ngủ Mochi Studio Hình Lều Vải Canvas Cho Boss chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-009', 'Tiêu chuẩn', 385000, 58
FROM products p WHERE p.slug = 'nha-ngu-mochi-studio-hinh-leu-vai-canvas-cho-boss-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'nha-ngu-mochi-studio-hinh-leu-vai-canvas-cho-boss-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698458/mochi_pet/products_v2/vat-dung-09.jpg', 0
FROM products p WHERE p.slug = 'nha-ngu-mochi-studio-hinh-leu-vai-canvas-cho-boss-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Lồng Vận Chuyển Hàng Không PETKIT Cửa Sắt Chắc Chắn', 'long-van-chuyen-hang-khong-petkit-cua-sat-chac-chan-10', 'Lồng Vận Chuyển Hàng Không PETKIT Cửa Sắt Chắc Chắn chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-010', 'Tiêu chuẩn', 490000, 60
FROM products p WHERE p.slug = 'long-van-chuyen-hang-khong-petkit-cua-sat-chac-chan-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'long-van-chuyen-hang-khong-petkit-cua-sat-chac-chan-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698460/mochi_pet/products_v2/vat-dung-10.jpg', 0
FROM products p WHERE p.slug = 'long-van-chuyen-hang-khong-petkit-cua-sat-chac-chan-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bình Nước Du Lịch PETKIT Eversweet Travel 400ml', 'binh-nuoc-du-lich-petkit-eversweet-travel-400ml-11', 'Bình Nước Du Lịch PETKIT Eversweet Travel 400ml chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-011', 'Tiêu chuẩn', 265000, 62
FROM products p WHERE p.slug = 'binh-nuoc-du-lich-petkit-eversweet-travel-400ml-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'binh-nuoc-du-lich-petkit-eversweet-travel-400ml-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698462/mochi_pet/products_v2/vat-dung-11.jpg', 0
FROM products p WHERE p.slug = 'binh-nuoc-du-lich-petkit-eversweet-travel-400ml-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Lược Chải Lông Tự Đẩy Lông Rụng PETKIT Cao Cấp', 'luoc-chai-long-tu-day-long-rung-petkit-cao-cap-12', 'Lược Chải Lông Tự Đẩy Lông Rụng PETKIT Cao Cấp chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-012', 'Tiêu chuẩn', 195000, 64
FROM products p WHERE p.slug = 'luoc-chai-long-tu-day-long-rung-petkit-cao-cap-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'luoc-chai-long-tu-day-long-rung-petkit-cao-cap-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698463/mochi_pet/products_v2/vat-dung-12.jpg', 0
FROM products p WHERE p.slug = 'luoc-chai-long-tu-day-long-rung-petkit-cao-cap-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Kìm Cắt Móng Mochi Studio Có Đèn LED Soi Mạch Máu', 'kim-cat-mong-mochi-studio-co-den-led-soi-mach-mau-13', 'Kìm Cắt Móng Mochi Studio Có Đèn LED Soi Mạch Máu chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-013', 'Tiêu chuẩn', 135000, 66
FROM products p WHERE p.slug = 'kim-cat-mong-mochi-studio-co-den-led-soi-mach-mau-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'kim-cat-mong-mochi-studio-co-den-led-soi-mach-mau-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698465/mochi_pet/products_v2/vat-dung-13.jpg', 0
FROM products p WHERE p.slug = 'kim-cat-mong-mochi-studio-co-den-led-soi-mach-mau-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Tông Đơ Cạo Lông Mochi Studio Không Dây Êm Ái', 'tong-do-cao-long-mochi-studio-khong-day-em-ai-14', 'Tông Đơ Cạo Lông Mochi Studio Không Dây Êm Ái chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-014', 'Tiêu chuẩn', 345000, 68
FROM products p WHERE p.slug = 'tong-do-cao-long-mochi-studio-khong-day-em-ai-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'tong-do-cao-long-mochi-studio-khong-day-em-ai-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698467/mochi_pet/products_v2/vat-dung-14.jpg', 0
FROM products p WHERE p.slug = 'tong-do-cao-long-mochi-studio-khong-day-em-ai-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thảm Mát Gel Lạnh Mochi Studio Mùa Hè Size L', 'tham-mat-gel-lanh-mochi-studio-mua-he-size-l-15', 'Thảm Mát Gel Lạnh Mochi Studio Mùa Hè Size L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-015', 'Tiêu chuẩn', 185000, 70
FROM products p WHERE p.slug = 'tham-mat-gel-lanh-mochi-studio-mua-he-size-l-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'tham-mat-gel-lanh-mochi-studio-mua-he-size-l-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698469/mochi_pet/products_v2/vat-dung-15.jpg', 0
FROM products p WHERE p.slug = 'tham-mat-gel-lanh-mochi-studio-mua-he-size-l-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Khay Vệ Sinh Cún Có Cọc Tiểu Mochi Studio Xám', 'khay-ve-sinh-cun-co-coc-tieu-mochi-studio-xam-16', 'Khay Vệ Sinh Cún Có Cọc Tiểu Mochi Studio Xám chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-016', 'Tiêu chuẩn', 155000, 72
FROM products p WHERE p.slug = 'khay-ve-sinh-cun-co-coc-tieu-mochi-studio-xam-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'khay-ve-sinh-cun-co-coc-tieu-mochi-studio-xam-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798698471/mochi_pet/products_v2/vat-dung-16.jpg', 0
FROM products p WHERE p.slug = 'khay-ve-sinh-cun-co-coc-tieu-mochi-studio-xam-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cây Lăn Bụi Lông Quần Áo Mochi Studio Tự Làm Sạch', 'cay-lan-bui-long-quan-ao-mochi-studio-tu-lam-sach-17', 'Cây Lăn Bụi Lông Quần Áo Mochi Studio Tự Làm Sạch chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-017', 'Tiêu chuẩn', 89000, 74
FROM products p WHERE p.slug = 'cay-lan-bui-long-quan-ao-mochi-studio-tu-lam-sach-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cay-lan-bui-long-quan-ao-mochi-studio-tu-lam-sach-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723029/mochi_pet/products_v2/vat-dung-17.jpg', 0
FROM products p WHERE p.slug = 'cay-lan-bui-long-quan-ao-mochi-studio-tu-lam-sach-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Túi Đựng Phân Mochi Studio Kèm Hộp Treo Hình Xương', 'tui-dung-phan-mochi-studio-kem-hop-treo-hinh-xuong-18', 'Túi Đựng Phân Mochi Studio Kèm Hộp Treo Hình Xương chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-018', 'Tiêu chuẩn', 45000, 76
FROM products p WHERE p.slug = 'tui-dung-phan-mochi-studio-kem-hop-treo-hinh-xuong-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'tui-dung-phan-mochi-studio-kem-hop-treo-hinh-xuong-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723031/mochi_pet/products_v2/vat-dung-18.jpg', 0
FROM products p WHERE p.slug = 'tui-dung-phan-mochi-studio-kem-hop-treo-hinh-xuong-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Rọ Mõm Silicon Mỏ Vịt Mochi Studio Mềm Mại Cho Cún', 'ro-mom-silicon-mo-vit-mochi-studio-mem-mai-cho-cun-19', 'Rọ Mõm Silicon Mỏ Vịt Mochi Studio Mềm Mại Cho Cún chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-019', 'Tiêu chuẩn', 79000, 78
FROM products p WHERE p.slug = 'ro-mom-silicon-mo-vit-mochi-studio-mem-mai-cho-cun-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'ro-mom-silicon-mo-vit-mochi-studio-mem-mai-cho-cun-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723033/mochi_pet/products_v2/vat-dung-19.jpg', 0
FROM products p WHERE p.slug = 'ro-mom-silicon-mo-vit-mochi-studio-mem-mai-cho-cun-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Máy Sấy Lông Yên Tĩnh Mochi Studio Chống Hoảng Sợ', 'may-say-long-yen-tinh-mochi-studio-chong-hoang-so-20', 'Máy Sấy Lông Yên Tĩnh Mochi Studio Chống Hoảng Sợ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'vat-dung' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-VAT-020', 'Tiêu chuẩn', 690000, 80
FROM products p WHERE p.slug = 'may-say-long-yen-tinh-mochi-studio-chong-hoang-so-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'may-say-long-yen-tinh-mochi-studio-chong-hoang-so-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723035/mochi_pet/products_v2/vat-dung-20.jpg', 0
FROM products p WHERE p.slug = 'may-say-long-yen-tinh-mochi-studio-chong-hoang-so-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Poodle Adult Chăm Sóc Lông Xoăn 1.5kg', 'hat-royal-canin-poodle-adult-cham-soc-long-xoan-1-5kg-01', 'Hạt Royal Canin Poodle Adult Chăm Sóc Lông Xoăn 1.5kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-001', 'Gói tiêu chuẩn', 345000, 42
FROM products p WHERE p.slug = 'hat-royal-canin-poodle-adult-cham-soc-long-xoan-1-5kg-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-poodle-adult-cham-soc-long-xoan-1-5kg-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655215/mochi_pet/products_v2/hat-cho-cho-01.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-poodle-adult-cham-soc-long-xoan-1-5kg-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Mini Puppy Cho Cún Con Giống Nhỏ 2kg', 'hat-royal-canin-mini-puppy-cho-cun-con-giong-nho-2kg-02', 'Hạt Royal Canin Mini Puppy Cho Cún Con Giống Nhỏ 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-002', 'Gói tiêu chuẩn', 385000, 44
FROM products p WHERE p.slug = 'hat-royal-canin-mini-puppy-cho-cun-con-giong-nho-2kg-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-mini-puppy-cho-cun-con-giong-nho-2kg-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655217/mochi_pet/products_v2/hat-cho-cho-02.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-mini-puppy-cho-cun-con-giong-nho-2kg-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Mini Adult Cho Cún Trưởng Thành 2kg', 'hat-royal-canin-mini-adult-cho-cun-truong-thanh-2kg-03', 'Hạt Royal Canin Mini Adult Cho Cún Trưởng Thành 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-003', 'Gói tiêu chuẩn', 365000, 46
FROM products p WHERE p.slug = 'hat-royal-canin-mini-adult-cho-cun-truong-thanh-2kg-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-mini-adult-cho-cun-truong-thanh-2kg-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655219/mochi_pet/products_v2/hat-cho-cho-03.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-mini-adult-cho-cun-truong-thanh-2kg-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Pomeranian Adult Cho Phốc Sóc 1.5kg', 'hat-royal-canin-pomeranian-adult-cho-phoc-soc-1-5kg-04', 'Hạt Royal Canin Pomeranian Adult Cho Phốc Sóc 1.5kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-004', 'Gói tiêu chuẩn', 395000, 48
FROM products p WHERE p.slug = 'hat-royal-canin-pomeranian-adult-cho-phoc-soc-1-5kg-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-pomeranian-adult-cho-phoc-soc-1-5kg-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655221/mochi_pet/products_v2/hat-cho-cho-04.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-pomeranian-adult-cho-phoc-soc-1-5kg-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Chihuahua Adult Cho Cún Siêu Nhỏ 1.5kg', 'hat-royal-canin-chihuahua-adult-cho-cun-sieu-nho-1-5kg-05', 'Hạt Royal Canin Chihuahua Adult Cho Cún Siêu Nhỏ 1.5kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-005', 'Gói tiêu chuẩn', 355000, 50
FROM products p WHERE p.slug = 'hat-royal-canin-chihuahua-adult-cho-cun-sieu-nho-1-5kg-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-chihuahua-adult-cho-cun-sieu-nho-1-5kg-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655222/mochi_pet/products_v2/hat-cho-cho-05.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-chihuahua-adult-cho-cun-sieu-nho-1-5kg-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt SmartHeart Vị Bò Nướng Cho Chó Trưởng Thành 1.5kg', 'hat-smartheart-vi-bo-nuong-cho-cho-truong-thanh-1-5kg-06', 'Hạt SmartHeart Vị Bò Nướng Cho Chó Trưởng Thành 1.5kg chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-006', 'Gói tiêu chuẩn', 125000, 52
FROM products p WHERE p.slug = 'hat-smartheart-vi-bo-nuong-cho-cho-truong-thanh-1-5kg-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-smartheart-vi-bo-nuong-cho-cho-truong-thanh-1-5kg-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655224/mochi_pet/products_v2/hat-cho-cho-06.jpg', 0
FROM products p WHERE p.slug = 'hat-smartheart-vi-bo-nuong-cho-cho-truong-thanh-1-5kg-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt SmartHeart Gold Puppy Vị Gà & Trứng 1kg', 'hat-smartheart-gold-puppy-vi-ga-trung-1kg-07', 'Hạt SmartHeart Gold Puppy Vị Gà & Trứng 1kg chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-007', 'Gói tiêu chuẩn', 149000, 54
FROM products p WHERE p.slug = 'hat-smartheart-gold-puppy-vi-ga-trung-1kg-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-smartheart-gold-puppy-vi-ga-trung-1kg-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655226/mochi_pet/products_v2/hat-cho-cho-07.jpg', 0
FROM products p WHERE p.slug = 'hat-smartheart-gold-puppy-vi-ga-trung-1kg-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt SmartHeart Vị Gà & Gan Cho Cún Con 1.5kg', 'hat-smartheart-vi-ga-gan-cho-cun-con-1-5kg-08', 'Hạt SmartHeart Vị Gà & Gan Cho Cún Con 1.5kg chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-008', 'Gói tiêu chuẩn', 135000, 56
FROM products p WHERE p.slug = 'hat-smartheart-vi-ga-gan-cho-cun-con-1-5kg-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-smartheart-vi-ga-gan-cho-cun-con-1-5kg-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655227/mochi_pet/products_v2/hat-cho-cho-08.jpg', 0
FROM products p WHERE p.slug = 'hat-smartheart-vi-ga-gan-cho-cun-con-1-5kg-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt SmartHeart Gold Holistic Không Ngũ Cốc 1.5kg', 'hat-smartheart-gold-holistic-khong-ngu-coc-1-5kg-09', 'Hạt SmartHeart Gold Holistic Không Ngũ Cốc 1.5kg chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-009', 'Gói tiêu chuẩn', 195000, 58
FROM products p WHERE p.slug = 'hat-smartheart-gold-holistic-khong-ngu-coc-1-5kg-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-smartheart-gold-holistic-khong-ngu-coc-1-5kg-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722964/mochi_pet/products_v2/hat-cho-cho-09.jpg', 0
FROM products p WHERE p.slug = 'hat-smartheart-gold-holistic-khong-ngu-coc-1-5kg-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Mềm Zenith Adult Thịt Cừu & Khoai Tây 1.2kg', 'hat-mem-zenith-adult-thit-cuu-khoai-tay-1-2kg-10', 'Hạt Mềm Zenith Adult Thịt Cừu & Khoai Tây 1.2kg chính hãng Zenith, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Zenith'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-010', 'Gói tiêu chuẩn', 255000, 60
FROM products p WHERE p.slug = 'hat-mem-zenith-adult-thit-cuu-khoai-tay-1-2kg-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-mem-zenith-adult-thit-cuu-khoai-tay-1-2kg-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722967/mochi_pet/products_v2/hat-cho-cho-10.jpg', 0
FROM products p WHERE p.slug = 'hat-mem-zenith-adult-thit-cuu-khoai-tay-1-2kg-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Mềm Zenith Puppy Thịt Gà & Gạo Lứt 1.2kg', 'hat-mem-zenith-puppy-thit-ga-gao-lut-1-2kg-11', 'Hạt Mềm Zenith Puppy Thịt Gà & Gạo Lứt 1.2kg chính hãng Zenith, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Zenith'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-011', 'Gói tiêu chuẩn', 265000, 62
FROM products p WHERE p.slug = 'hat-mem-zenith-puppy-thit-ga-gao-lut-1-2kg-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-mem-zenith-puppy-thit-ga-gao-lut-1-2kg-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722968/mochi_pet/products_v2/hat-cho-cho-11.jpg', 0
FROM products p WHERE p.slug = 'hat-mem-zenith-puppy-thit-ga-gao-lut-1-2kg-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Mềm Zenith Senior Cho Chó Lớn Tuổi Dễ Tiêu 1.2kg', 'hat-mem-zenith-senior-cho-cho-lon-tuoi-de-tieu-1-2kg-12', 'Hạt Mềm Zenith Senior Cho Chó Lớn Tuổi Dễ Tiêu 1.2kg chính hãng Zenith, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Zenith'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-012', 'Gói tiêu chuẩn', 275000, 64
FROM products p WHERE p.slug = 'hat-mem-zenith-senior-cho-cho-lon-tuoi-de-tieu-1-2kg-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-mem-zenith-senior-cho-cho-lon-tuoi-de-tieu-1-2kg-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722970/mochi_pet/products_v2/hat-cho-cho-12.jpg', 0
FROM products p WHERE p.slug = 'hat-mem-zenith-senior-cho-cho-lon-tuoi-de-tieu-1-2kg-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Original Không Ngũ Cốc 85% Thịt Tươi 2kg', 'hat-orijen-original-khong-ngu-coc-85-thit-tuoi-2kg-13', 'Hạt Orijen Original Không Ngũ Cốc 85% Thịt Tươi 2kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-013', 'Gói tiêu chuẩn', 690000, 66
FROM products p WHERE p.slug = 'hat-orijen-original-khong-ngu-coc-85-thit-tuoi-2kg-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-original-khong-ngu-coc-85-thit-tuoi-2kg-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655229/mochi_pet/products_v2/hat-cho-cho-13.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-original-khong-ngu-coc-85-thit-tuoi-2kg-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Six Fish Cá Biển Giàu Omega Cho Chó 2kg', 'hat-orijen-six-fish-ca-bien-giau-omega-cho-cho-2kg-14', 'Hạt Orijen Six Fish Cá Biển Giàu Omega Cho Chó 2kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-014', 'Gói tiêu chuẩn', 720000, 68
FROM products p WHERE p.slug = 'hat-orijen-six-fish-ca-bien-giau-omega-cho-cho-2kg-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-six-fish-ca-bien-giau-omega-cho-cho-2kg-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655231/mochi_pet/products_v2/hat-cho-cho-14.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-six-fish-ca-bien-giau-omega-cho-cho-2kg-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Puppy Cho Cún Con Phát Triển Toàn Diện 2kg', 'hat-orijen-puppy-cho-cun-con-phat-trien-toan-dien-2kg-15', 'Hạt Orijen Puppy Cho Cún Con Phát Triển Toàn Diện 2kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-015', 'Gói tiêu chuẩn', 710000, 70
FROM products p WHERE p.slug = 'hat-orijen-puppy-cho-cun-con-phat-trien-toan-dien-2kg-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-puppy-cho-cun-con-phat-trien-toan-dien-2kg-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655232/mochi_pet/products_v2/hat-cho-cho-15.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-puppy-cho-cun-con-phat-trien-toan-dien-2kg-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Small Breed Hạt Nhỏ Cho Cún Mini 1.8kg', 'hat-orijen-small-breed-hat-nho-cho-cun-mini-1-8kg-16', 'Hạt Orijen Small Breed Hạt Nhỏ Cho Cún Mini 1.8kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-016', 'Gói tiêu chuẩn', 670000, 72
FROM products p WHERE p.slug = 'hat-orijen-small-breed-hat-nho-cho-cun-mini-1-8kg-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-small-breed-hat-nho-cho-cun-mini-1-8kg-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655234/mochi_pet/products_v2/hat-cho-cho-16.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-small-breed-hat-nho-cho-cun-mini-1-8kg-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Pug Adult Bảo Vệ Da Nếp Nhăn 1.5kg', 'hat-royal-canin-pug-adult-bao-ve-da-nep-nhan-1-5kg-17', 'Hạt Royal Canin Pug Adult Bảo Vệ Da Nếp Nhăn 1.5kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-017', 'Gói tiêu chuẩn', 375000, 74
FROM products p WHERE p.slug = 'hat-royal-canin-pug-adult-bao-ve-da-nep-nhan-1-5kg-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-pug-adult-bao-ve-da-nep-nhan-1-5kg-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655236/mochi_pet/products_v2/hat-cho-cho-17.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-pug-adult-bao-ve-da-nep-nhan-1-5kg-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Shih Tzu Adult Giữ Màu Lông Mắt 1.5kg', 'hat-royal-canin-shih-tzu-adult-giu-mau-long-mat-1-5kg-18', 'Hạt Royal Canin Shih Tzu Adult Giữ Màu Lông Mắt 1.5kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-018', 'Gói tiêu chuẩn', 375000, 76
FROM products p WHERE p.slug = 'hat-royal-canin-shih-tzu-adult-giu-mau-long-mat-1-5kg-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-shih-tzu-adult-giu-mau-long-mat-1-5kg-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655237/mochi_pet/products_v2/hat-cho-cho-18.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-shih-tzu-adult-giu-mau-long-mat-1-5kg-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt SmartHeart Power Pack Tăng Cơ Cho Chó Lớn 3kg', 'hat-smartheart-power-pack-tang-co-cho-cho-lon-3kg-19', 'Hạt SmartHeart Power Pack Tăng Cơ Cho Chó Lớn 3kg chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-019', 'Gói tiêu chuẩn', 245000, 78
FROM products p WHERE p.slug = 'hat-smartheart-power-pack-tang-co-cho-cho-lon-3kg-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-smartheart-power-pack-tang-co-cho-cho-lon-3kg-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655239/mochi_pet/products_v2/hat-cho-cho-19.jpg', 0
FROM products p WHERE p.slug = 'hat-smartheart-power-pack-tang-co-cho-cho-lon-3kg-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Mềm Zenith Hair & Skin Cá Hồi Dưỡng Lông 1.2kg', 'hat-mem-zenith-hair-skin-ca-hoi-duong-long-1-2kg-20', 'Hạt Mềm Zenith Hair & Skin Cá Hồi Dưỡng Lông 1.2kg chính hãng Zenith, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'DOG', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-cho' AND b.name = 'Zenith'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-020', 'Gói tiêu chuẩn', 285000, 80
FROM products p WHERE p.slug = 'hat-mem-zenith-hair-skin-ca-hoi-duong-long-1-2kg-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-mem-zenith-hair-skin-ca-hoi-duong-long-1-2kg-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655241/mochi_pet/products_v2/hat-cho-cho-20.jpg', 0
FROM products p WHERE p.slug = 'hat-mem-zenith-hair-skin-ca-hoi-duong-long-1-2kg-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Indoor 27 Cho Mèo Nuôi Trong Nhà 2kg', 'hat-royal-canin-indoor-27-cho-meo-nuoi-trong-nha-2kg-01', 'Hạt Royal Canin Indoor 27 Cho Mèo Nuôi Trong Nhà 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-001', 'Gói tiêu chuẩn', 445000, 42
FROM products p WHERE p.slug = 'hat-royal-canin-indoor-27-cho-meo-nuoi-trong-nha-2kg-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-indoor-27-cho-meo-nuoi-trong-nha-2kg-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722972/mochi_pet/products_v2/hat-cho-meo-01.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-indoor-27-cho-meo-nuoi-trong-nha-2kg-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Kitten 36 Cho Mèo Con Dưới 12 Tháng 2kg', 'hat-royal-canin-kitten-36-cho-meo-con-duoi-12-thang-2kg-02', 'Hạt Royal Canin Kitten 36 Cho Mèo Con Dưới 12 Tháng 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-002', 'Gói tiêu chuẩn', 465000, 44
FROM products p WHERE p.slug = 'hat-royal-canin-kitten-36-cho-meo-con-duoi-12-thang-2kg-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-kitten-36-cho-meo-con-duoi-12-thang-2kg-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722974/mochi_pet/products_v2/hat-cho-meo-02.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-kitten-36-cho-meo-con-duoi-12-thang-2kg-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin British Shorthair Mèo Anh Lông Ngắn 2kg', 'hat-royal-canin-british-shorthair-meo-anh-long-ngan-2kg-03', 'Hạt Royal Canin British Shorthair Mèo Anh Lông Ngắn 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-003', 'Gói tiêu chuẩn', 495000, 46
FROM products p WHERE p.slug = 'hat-royal-canin-british-shorthair-meo-anh-long-ngan-2kg-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-british-shorthair-meo-anh-long-ngan-2kg-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722976/mochi_pet/products_v2/hat-cho-meo-03.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-british-shorthair-meo-anh-long-ngan-2kg-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Hairball Care Tiêu Búi Lông Cho Mèo 2kg', 'hat-royal-canin-hairball-care-tieu-bui-long-cho-meo-2kg-04', 'Hạt Royal Canin Hairball Care Tiêu Búi Lông Cho Mèo 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-004', 'Gói tiêu chuẩn', 475000, 48
FROM products p WHERE p.slug = 'hat-royal-canin-hairball-care-tieu-bui-long-cho-meo-2kg-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-hairball-care-tieu-bui-long-cho-meo-2kg-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722978/mochi_pet/products_v2/hat-cho-meo-04.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-hairball-care-tieu-bui-long-cho-meo-2kg-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Urinary Care Bảo Vệ Tiết Niệu Mèo 2kg', 'hat-royal-canin-urinary-care-bao-ve-tiet-nieu-meo-2kg-05', 'Hạt Royal Canin Urinary Care Bảo Vệ Tiết Niệu Mèo 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-005', 'Gói tiêu chuẩn', 485000, 50
FROM products p WHERE p.slug = 'hat-royal-canin-urinary-care-bao-ve-tiet-nieu-meo-2kg-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-urinary-care-bao-ve-tiet-nieu-meo-2kg-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813045/mochi_pet/products_v2/hat-cho-meo-05.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-urinary-care-bao-ve-tiet-nieu-meo-2kg-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Whiskas Vị Cá Ngừ Cho Mèo Trưởng Thành 1.2kg', 'hat-whiskas-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-06', 'Hạt Whiskas Vị Cá Ngừ Cho Mèo Trưởng Thành 1.2kg chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-006', 'Gói tiêu chuẩn', 139000, 52
FROM products p WHERE p.slug = 'hat-whiskas-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-whiskas-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813047/mochi_pet/products_v2/hat-cho-meo-06.jpg', 0
FROM products p WHERE p.slug = 'hat-whiskas-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Whiskas Vị Cá Biển Cho Mèo Trưởng Thành 1.2kg', 'hat-whiskas-vi-ca-bien-cho-meo-truong-thanh-1-2kg-07', 'Hạt Whiskas Vị Cá Biển Cho Mèo Trưởng Thành 1.2kg chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-007', 'Gói tiêu chuẩn', 139000, 54
FROM products p WHERE p.slug = 'hat-whiskas-vi-ca-bien-cho-meo-truong-thanh-1-2kg-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-whiskas-vi-ca-bien-cho-meo-truong-thanh-1-2kg-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813049/mochi_pet/products_v2/hat-cho-meo-07.jpg', 0
FROM products p WHERE p.slug = 'hat-whiskas-vi-ca-bien-cho-meo-truong-thanh-1-2kg-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Whiskas Junior Cá Biển & Sữa Cho Mèo Con 1.1kg', 'hat-whiskas-junior-ca-bien-sua-cho-meo-con-1-1kg-08', 'Hạt Whiskas Junior Cá Biển & Sữa Cho Mèo Con 1.1kg chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-008', 'Gói tiêu chuẩn', 145000, 56
FROM products p WHERE p.slug = 'hat-whiskas-junior-ca-bien-sua-cho-meo-con-1-1kg-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-whiskas-junior-ca-bien-sua-cho-meo-con-1-1kg-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813051/mochi_pet/products_v2/hat-cho-meo-08.jpg', 0
FROM products p WHERE p.slug = 'hat-whiskas-junior-ca-bien-sua-cho-meo-con-1-1kg-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Whiskas Pocket Nhân Sữa Vị Cá Thu Nướng 1.2kg', 'hat-whiskas-pocket-nhan-sua-vi-ca-thu-nuong-1-2kg-09', 'Hạt Whiskas Pocket Nhân Sữa Vị Cá Thu Nướng 1.2kg chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-009', 'Gói tiêu chuẩn', 149000, 58
FROM products p WHERE p.slug = 'hat-whiskas-pocket-nhan-sua-vi-ca-thu-nuong-1-2kg-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-whiskas-pocket-nhan-sua-vi-ca-thu-nuong-1-2kg-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813053/mochi_pet/products_v2/hat-cho-meo-09.jpg', 0
FROM products p WHERE p.slug = 'hat-whiskas-pocket-nhan-sua-vi-ca-thu-nuong-1-2kg-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Vị Hải Sản Cho Mèo Trưởng Thành 1.2kg', 'hat-me-o-vi-hai-san-cho-meo-truong-thanh-1-2kg-10', 'Hạt Me-O Vị Hải Sản Cho Mèo Trưởng Thành 1.2kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-010', 'Gói tiêu chuẩn', 129000, 60
FROM products p WHERE p.slug = 'hat-me-o-vi-hai-san-cho-meo-truong-thanh-1-2kg-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-vi-hai-san-cho-meo-truong-thanh-1-2kg-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813055/mochi_pet/products_v2/hat-cho-meo-10.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-vi-hai-san-cho-meo-truong-thanh-1-2kg-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Vị Cá Ngừ Cho Mèo Trưởng Thành 1.2kg', 'hat-me-o-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-11', 'Hạt Me-O Vị Cá Ngừ Cho Mèo Trưởng Thành 1.2kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-011', 'Gói tiêu chuẩn', 129000, 62
FROM products p WHERE p.slug = 'hat-me-o-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813057/mochi_pet/products_v2/hat-cho-meo-11.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-vi-ca-ngu-cho-meo-truong-thanh-1-2kg-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Vị Cá Thu Cho Mèo Trưởng Thành 1.2kg', 'hat-me-o-vi-ca-thu-cho-meo-truong-thanh-1-2kg-12', 'Hạt Me-O Vị Cá Thu Cho Mèo Trưởng Thành 1.2kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-012', 'Gói tiêu chuẩn', 129000, 64
FROM products p WHERE p.slug = 'hat-me-o-vi-ca-thu-cho-meo-truong-thanh-1-2kg-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-vi-ca-thu-cho-meo-truong-thanh-1-2kg-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813059/mochi_pet/products_v2/hat-cho-meo-12.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-vi-ca-thu-cho-meo-truong-thanh-1-2kg-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Kitten Cá Biển & Sữa Cho Mèo Con 1.1kg', 'hat-me-o-kitten-ca-bien-sua-cho-meo-con-1-1kg-13', 'Hạt Me-O Kitten Cá Biển & Sữa Cho Mèo Con 1.1kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-013', 'Gói tiêu chuẩn', 135000, 66
FROM products p WHERE p.slug = 'hat-me-o-kitten-ca-bien-sua-cho-meo-con-1-1kg-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-kitten-ca-bien-sua-cho-meo-con-1-1kg-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722979/mochi_pet/products_v2/hat-cho-meo-13.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-kitten-ca-bien-sua-cho-meo-con-1-1kg-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Gold Indoor Giảm Mùi Phân Cho Mèo 1.2kg', 'hat-me-o-gold-indoor-giam-mui-phan-cho-meo-1-2kg-14', 'Hạt Me-O Gold Indoor Giảm Mùi Phân Cho Mèo 1.2kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-014', 'Gói tiêu chuẩn', 189000, 68
FROM products p WHERE p.slug = 'hat-me-o-gold-indoor-giam-mui-phan-cho-meo-1-2kg-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-gold-indoor-giam-mui-phan-cho-meo-1-2kg-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722981/mochi_pet/products_v2/hat-cho-meo-14.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-gold-indoor-giam-mui-phan-cho-meo-1-2kg-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Cat & Kitten 85% Thịt Tươi Cho Mèo 1.8kg', 'hat-orijen-cat-kitten-85-thit-tuoi-cho-meo-1-8kg-15', 'Hạt Orijen Cat & Kitten 85% Thịt Tươi Cho Mèo 1.8kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-015', 'Gói tiêu chuẩn', 680000, 70
FROM products p WHERE p.slug = 'hat-orijen-cat-kitten-85-thit-tuoi-cho-meo-1-8kg-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-cat-kitten-85-thit-tuoi-cho-meo-1-8kg-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722984/mochi_pet/products_v2/hat-cho-meo-15.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-cat-kitten-85-thit-tuoi-cho-meo-1-8kg-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Six Fish Cá Biển Dưỡng Lông Cho Mèo 1.8kg', 'hat-orijen-six-fish-ca-bien-duong-long-cho-meo-1-8kg-16', 'Hạt Orijen Six Fish Cá Biển Dưỡng Lông Cho Mèo 1.8kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-016', 'Gói tiêu chuẩn', 710000, 72
FROM products p WHERE p.slug = 'hat-orijen-six-fish-ca-bien-duong-long-cho-meo-1-8kg-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-six-fish-ca-bien-duong-long-cho-meo-1-8kg-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722986/mochi_pet/products_v2/hat-cho-meo-16.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-six-fish-ca-bien-duong-long-cho-meo-1-8kg-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Orijen Fit & Trim Kiểm Soát Cân Nặng Cho Mèo 1.8kg', 'hat-orijen-fit-trim-kiem-soat-can-nang-cho-meo-1-8kg-17', 'Hạt Orijen Fit & Trim Kiểm Soát Cân Nặng Cho Mèo 1.8kg chính hãng Orijen, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Orijen'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-017', 'Gói tiêu chuẩn', 695000, 74
FROM products p WHERE p.slug = 'hat-orijen-fit-trim-kiem-soat-can-nang-cho-meo-1-8kg-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-orijen-fit-trim-kiem-soat-can-nang-cho-meo-1-8kg-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722988/mochi_pet/products_v2/hat-cho-meo-17.jpg', 0
FROM products p WHERE p.slug = 'hat-orijen-fit-trim-kiem-soat-can-nang-cho-meo-1-8kg-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Mother & Babycat Mèo Mẹ & Bé 2kg', 'hat-royal-canin-mother-babycat-meo-me-be-2kg-18', 'Hạt Royal Canin Mother & Babycat Mèo Mẹ & Bé 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-018', 'Gói tiêu chuẩn', 485000, 76
FROM products p WHERE p.slug = 'hat-royal-canin-mother-babycat-meo-me-be-2kg-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-mother-babycat-meo-me-be-2kg-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722990/mochi_pet/products_v2/hat-cho-meo-18.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-mother-babycat-meo-me-be-2kg-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Royal Canin Persian Adult Mèo Ba Tư Lông Dài 2kg', 'hat-royal-canin-persian-adult-meo-ba-tu-long-dai-2kg-19', 'Hạt Royal Canin Persian Adult Mèo Ba Tư Lông Dài 2kg chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-019', 'Gói tiêu chuẩn', 495000, 78
FROM products p WHERE p.slug = 'hat-royal-canin-persian-adult-meo-ba-tu-long-dai-2kg-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-royal-canin-persian-adult-meo-ba-tu-long-dai-2kg-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722992/mochi_pet/products_v2/hat-cho-meo-19.jpg', 0
FROM products p WHERE p.slug = 'hat-royal-canin-persian-adult-meo-ba-tu-long-dai-2kg-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Me-O Gold Persian Chống Búi Lông Cho Mèo 1.2kg', 'hat-me-o-gold-persian-chong-bui-long-cho-meo-1-2kg-20', 'Hạt Me-O Gold Persian Chống Búi Lông Cho Mèo 1.2kg chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'hat-cho-meo' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-HAT-020', 'Gói tiêu chuẩn', 195000, 80
FROM products p WHERE p.slug = 'hat-me-o-gold-persian-chong-bui-long-cho-meo-1-2kg-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-me-o-gold-persian-chong-bui-long-cho-meo-1-2kg-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722994/mochi_pet/products_v2/hat-cho-meo-20.jpg', 0
FROM products p WHERE p.slug = 'hat-me-o-gold-persian-chong-bui-long-cho-meo-1-2kg-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Whiskas Túi 80g Vị Cá Thu & Cá Ngừ Cho Mèo', 'pate-whiskas-tui-80g-vi-ca-thu-ca-ngu-cho-meo-01', 'Pate Whiskas Túi 80g Vị Cá Thu & Cá Ngừ Cho Mèo chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-001', 'Gói tiêu chuẩn', 16000, 42
FROM products p WHERE p.slug = 'pate-whiskas-tui-80g-vi-ca-thu-ca-ngu-cho-meo-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-whiskas-tui-80g-vi-ca-thu-ca-ngu-cho-meo-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655243/mochi_pet/products_v2/pate-01.jpg', 0
FROM products p WHERE p.slug = 'pate-whiskas-tui-80g-vi-ca-thu-ca-ngu-cho-meo-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Whiskas Túi 80g Vị Cá Biển Cho Mèo Lớn', 'pate-whiskas-tui-80g-vi-ca-bien-cho-meo-lon-02', 'Pate Whiskas Túi 80g Vị Cá Biển Cho Mèo Lớn chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-002', 'Gói tiêu chuẩn', 16000, 44
FROM products p WHERE p.slug = 'pate-whiskas-tui-80g-vi-ca-bien-cho-meo-lon-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-whiskas-tui-80g-vi-ca-bien-cho-meo-lon-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655244/mochi_pet/products_v2/pate-02.jpg', 0
FROM products p WHERE p.slug = 'pate-whiskas-tui-80g-vi-ca-bien-cho-meo-lon-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Whiskas Junior Túi 80g Cá Ngừ Cho Mèo Con', 'pate-whiskas-junior-tui-80g-ca-ngu-cho-meo-con-03', 'Pate Whiskas Junior Túi 80g Cá Ngừ Cho Mèo Con chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-003', 'Gói tiêu chuẩn', 17000, 46
FROM products p WHERE p.slug = 'pate-whiskas-junior-tui-80g-ca-ngu-cho-meo-con-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-whiskas-junior-tui-80g-ca-ngu-cho-meo-con-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655246/mochi_pet/products_v2/pate-03.jpg', 0
FROM products p WHERE p.slug = 'pate-whiskas-junior-tui-80g-ca-ngu-cho-meo-con-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Whiskas Lon 400g Vị Cá Biển Tiết Kiệm Cho Mèo', 'pate-whiskas-lon-400g-vi-ca-bien-tiet-kiem-cho-meo-04', 'Pate Whiskas Lon 400g Vị Cá Biển Tiết Kiệm Cho Mèo chính hãng Whiskas, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Whiskas'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-004', 'Gói tiêu chuẩn', 42000, 48
FROM products p WHERE p.slug = 'pate-whiskas-lon-400g-vi-ca-bien-tiet-kiem-cho-meo-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-whiskas-lon-400g-vi-ca-bien-tiet-kiem-cho-meo-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655248/mochi_pet/products_v2/pate-04.jpg', 0
FROM products p WHERE p.slug = 'pate-whiskas-lon-400g-vi-ca-bien-tiet-kiem-cho-meo-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Ciao Lon 85g Thịt Gà & Cá Ngừ Sốt Thơm Cho Mèo', 'pate-ciao-lon-85g-thit-ga-ca-ngu-sot-thom-cho-meo-05', 'Pate Ciao Lon 85g Thịt Gà & Cá Ngừ Sốt Thơm Cho Mèo chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-005', 'Gói tiêu chuẩn', 28000, 50
FROM products p WHERE p.slug = 'pate-ciao-lon-85g-thit-ga-ca-ngu-sot-thom-cho-meo-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-ciao-lon-85g-thit-ga-ca-ngu-sot-thom-cho-meo-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722997/mochi_pet/products_v2/pate-05.jpg', 0
FROM products p WHERE p.slug = 'pate-ciao-lon-85g-thit-ga-ca-ngu-sot-thom-cho-meo-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Ciao Lon 85g Cá Ngừ & Sò Điệp Thượng Hạng', 'pate-ciao-lon-85g-ca-ngu-so-diep-thuong-hang-06', 'Pate Ciao Lon 85g Cá Ngừ & Sò Điệp Thượng Hạng chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-006', 'Gói tiêu chuẩn', 29000, 52
FROM products p WHERE p.slug = 'pate-ciao-lon-85g-ca-ngu-so-diep-thuong-hang-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-ciao-lon-85g-ca-ngu-so-diep-thuong-hang-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722999/mochi_pet/products_v2/pate-06.jpg', 0
FROM products p WHERE p.slug = 'pate-ciao-lon-85g-ca-ngu-so-diep-thuong-hang-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Ciao Túi 60g Súp Gà Xé Sợi Cho Mèo Kén Ăn', 'pate-ciao-tui-60g-sup-ga-xe-soi-cho-meo-ken-an-07', 'Pate Ciao Túi 60g Súp Gà Xé Sợi Cho Mèo Kén Ăn chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-007', 'Gói tiêu chuẩn', 22000, 54
FROM products p WHERE p.slug = 'pate-ciao-tui-60g-sup-ga-xe-soi-cho-meo-ken-an-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-ciao-tui-60g-sup-ga-xe-soi-cho-meo-ken-an-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723002/mochi_pet/products_v2/pate-07.jpg', 0
FROM products p WHERE p.slug = 'pate-ciao-tui-60g-sup-ga-xe-soi-cho-meo-ken-an-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Me-O Túi 80g Vị Cá Ngừ & Gà Xé Sốt Thạch', 'pate-me-o-tui-80g-vi-ca-ngu-ga-xe-sot-thach-08', 'Pate Me-O Túi 80g Vị Cá Ngừ & Gà Xé Sốt Thạch chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-008', 'Gói tiêu chuẩn', 15000, 56
FROM products p WHERE p.slug = 'pate-me-o-tui-80g-vi-ca-ngu-ga-xe-sot-thach-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-me-o-tui-80g-vi-ca-ngu-ga-xe-sot-thach-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723004/mochi_pet/products_v2/pate-08.jpg', 0
FROM products p WHERE p.slug = 'pate-me-o-tui-80g-vi-ca-ngu-ga-xe-sot-thach-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Me-O Delite Lon 80g Cá Ngừ & Cá Hồi Cho Mèo', 'pate-me-o-delite-lon-80g-ca-ngu-ca-hoi-cho-meo-09', 'Pate Me-O Delite Lon 80g Cá Ngừ & Cá Hồi Cho Mèo chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-009', 'Gói tiêu chuẩn', 24000, 58
FROM products p WHERE p.slug = 'pate-me-o-delite-lon-80g-ca-ngu-ca-hoi-cho-meo-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-me-o-delite-lon-80g-ca-ngu-ca-hoi-cho-meo-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723006/mochi_pet/products_v2/pate-09.jpg', 0
FROM products p WHERE p.slug = 'pate-me-o-delite-lon-80g-ca-ngu-ca-hoi-cho-meo-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Me-O Kitten Túi 80g Vị Cá Ngừ Dễ Tiêu Hóa', 'pate-me-o-kitten-tui-80g-vi-ca-ngu-de-tieu-hoa-10', 'Pate Me-O Kitten Túi 80g Vị Cá Ngừ Dễ Tiêu Hóa chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-010', 'Gói tiêu chuẩn', 16000, 60
FROM products p WHERE p.slug = 'pate-me-o-kitten-tui-80g-vi-ca-ngu-de-tieu-hoa-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-me-o-kitten-tui-80g-vi-ca-ngu-de-tieu-hoa-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723008/mochi_pet/products_v2/pate-10.jpg', 0
FROM products p WHERE p.slug = 'pate-me-o-kitten-tui-80g-vi-ca-ngu-de-tieu-hoa-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate SmartHeart Lon 400g Thịt Bò Hầm Cho Chó', 'pate-smartheart-lon-400g-thit-bo-ham-cho-cho-11', 'Pate SmartHeart Lon 400g Thịt Bò Hầm Cho Chó chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-011', 'Gói tiêu chuẩn', 45000, 62
FROM products p WHERE p.slug = 'pate-smartheart-lon-400g-thit-bo-ham-cho-cho-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-smartheart-lon-400g-thit-bo-ham-cho-cho-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723010/mochi_pet/products_v2/pate-11.jpg', 0
FROM products p WHERE p.slug = 'pate-smartheart-lon-400g-thit-bo-ham-cho-cho-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate SmartHeart Lon 400g Thịt Gà & Gan Cho Cún Con', 'pate-smartheart-lon-400g-thit-ga-gan-cho-cun-con-12', 'Pate SmartHeart Lon 400g Thịt Gà & Gan Cho Cún Con chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-012', 'Gói tiêu chuẩn', 45000, 64
FROM products p WHERE p.slug = 'pate-smartheart-lon-400g-thit-ga-gan-cho-cun-con-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-smartheart-lon-400g-thit-ga-gan-cho-cun-con-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723011/mochi_pet/products_v2/pate-12.jpg', 0
FROM products p WHERE p.slug = 'pate-smartheart-lon-400g-thit-ga-gan-cho-cun-con-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate SmartHeart Túi 130g Thịt Cừu & Gạo Cho Chó', 'pate-smartheart-tui-130g-thit-cuu-gao-cho-cho-13', 'Pate SmartHeart Túi 130g Thịt Cừu & Gạo Cho Chó chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-013', 'Gói tiêu chuẩn', 22000, 66
FROM products p WHERE p.slug = 'pate-smartheart-tui-130g-thit-cuu-gao-cho-cho-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-smartheart-tui-130g-thit-cuu-gao-cho-cho-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723013/mochi_pet/products_v2/pate-13.jpg', 0
FROM products p WHERE p.slug = 'pate-smartheart-tui-130g-thit-cuu-gao-cho-cho-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate SmartHeart Túi 130g Thịt Bò Nướng Sốt Nâu', 'pate-smartheart-tui-130g-thit-bo-nuong-sot-nau-14', 'Pate SmartHeart Túi 130g Thịt Bò Nướng Sốt Nâu chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-014', 'Gói tiêu chuẩn', 22000, 68
FROM products p WHERE p.slug = 'pate-smartheart-tui-130g-thit-bo-nuong-sot-nau-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-smartheart-tui-130g-thit-bo-nuong-sot-nau-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723015/mochi_pet/products_v2/pate-14.jpg', 0
FROM products p WHERE p.slug = 'pate-smartheart-tui-130g-thit-bo-nuong-sot-nau-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Royal Canin Recovery Hồi Phục Sức Khỏe 195g', 'pate-royal-canin-recovery-hoi-phuc-suc-khoe-195g-15', 'Pate Royal Canin Recovery Hồi Phục Sức Khỏe 195g chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-015', 'Gói tiêu chuẩn', 95000, 70
FROM products p WHERE p.slug = 'pate-royal-canin-recovery-hoi-phuc-suc-khoe-195g-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-royal-canin-recovery-hoi-phuc-suc-khoe-195g-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723017/mochi_pet/products_v2/pate-15.jpg', 0
FROM products p WHERE p.slug = 'pate-royal-canin-recovery-hoi-phuc-suc-khoe-195g-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Royal Canin Mother & Babycat Mousse Mịn 195g', 'pate-royal-canin-mother-babycat-mousse-min-195g-16', 'Pate Royal Canin Mother & Babycat Mousse Mịn 195g chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-016', 'Gói tiêu chuẩn', 75000, 72
FROM products p WHERE p.slug = 'pate-royal-canin-mother-babycat-mousse-min-195g-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-royal-canin-mother-babycat-mousse-min-195g-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798723019/mochi_pet/products_v2/pate-16.jpg', 0
FROM products p WHERE p.slug = 'pate-royal-canin-mother-babycat-mousse-min-195g-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Royal Canin Mini Puppy Túi 85g Sốt Thịt Cho Cún', 'pate-royal-canin-mini-puppy-tui-85g-sot-thit-cho-cun-17', 'Pate Royal Canin Mini Puppy Túi 85g Sốt Thịt Cho Cún chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-017', 'Gói tiêu chuẩn', 32000, 74
FROM products p WHERE p.slug = 'pate-royal-canin-mini-puppy-tui-85g-sot-thit-cho-cun-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-royal-canin-mini-puppy-tui-85g-sot-thit-cho-cun-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655249/mochi_pet/products_v2/pate-17.jpg', 0
FROM products p WHERE p.slug = 'pate-royal-canin-mini-puppy-tui-85g-sot-thit-cho-cun-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Royal Canin Hairball Túi 85g Tiêu Búi Lông Mèo', 'pate-royal-canin-hairball-tui-85g-tieu-bui-long-meo-18', 'Pate Royal Canin Hairball Túi 85g Tiêu Búi Lông Mèo chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-018', 'Gói tiêu chuẩn', 34000, 76
FROM products p WHERE p.slug = 'pate-royal-canin-hairball-tui-85g-tieu-bui-long-meo-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-royal-canin-hairball-tui-85g-tieu-bui-long-meo-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655251/mochi_pet/products_v2/pate-18.jpg', 0
FROM products p WHERE p.slug = 'pate-royal-canin-hairball-tui-85g-tieu-bui-long-meo-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Wanpy Lon 95g Cá Ngừ Tươi & Tôm Biển Cho Mèo', 'pate-wanpy-lon-95g-ca-ngu-tuoi-tom-bien-cho-meo-19', 'Pate Wanpy Lon 95g Cá Ngừ Tươi & Tôm Biển Cho Mèo chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-019', 'Gói tiêu chuẩn', 26000, 78
FROM products p WHERE p.slug = 'pate-wanpy-lon-95g-ca-ngu-tuoi-tom-bien-cho-meo-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-wanpy-lon-95g-ca-ngu-tuoi-tom-bien-cho-meo-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655253/mochi_pet/products_v2/pate-19.jpg', 0
FROM products p WHERE p.slug = 'pate-wanpy-lon-95g-ca-ngu-tuoi-tom-bien-cho-meo-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Pate Wanpy Hộp 100g Ức Gà Hầm Bí Đỏ Cho Cún Yêu', 'pate-wanpy-hop-100g-uc-ga-ham-bi-do-cho-cun-yeu-20', 'Pate Wanpy Hộp 100g Ức Gà Hầm Bí Đỏ Cho Cún Yêu chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'pate' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-PAT-020', 'Gói tiêu chuẩn', 29000, 80
FROM products p WHERE p.slug = 'pate-wanpy-hop-100g-uc-ga-ham-bi-do-cho-cun-yeu-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'pate-wanpy-hop-100g-uc-ga-ham-bi-do-cho-cun-yeu-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655255/mochi_pet/products_v2/pate-20.jpg', 0
FROM products p WHERE p.slug = 'pate-wanpy-hop-100g-uc-ga-ham-bi-do-cho-cun-yeu-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Ciao Churu Tuýp Cá Ngừ 4x14g Cho Mèo', 'sup-thuong-ciao-churu-tuyp-ca-ngu-4x14g-cho-meo-01', 'Súp Thưởng Ciao Churu Tuýp Cá Ngừ 4x14g Cho Mèo chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-001', 'Gói tiêu chuẩn', 45000, 42
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ca-ngu-4x14g-cho-meo-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-ciao-churu-tuyp-ca-ngu-4x14g-cho-meo-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655180/mochi_pet/products_v2/banh-thuong-01.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ca-ngu-4x14g-cho-meo-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Ciao Churu Tuýp Gà & Sò Điệp 4x14g', 'sup-thuong-ciao-churu-tuyp-ga-so-diep-4x14g-02', 'Súp Thưởng Ciao Churu Tuýp Gà & Sò Điệp 4x14g chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-002', 'Gói tiêu chuẩn', 45000, 44
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ga-so-diep-4x14g-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-ciao-churu-tuyp-ga-so-diep-4x14g-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655182/mochi_pet/products_v2/banh-thuong-02.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ga-so-diep-4x14g-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Ciao Churu Tuýp Cá Hồi Hỗ Trợ Lông 4x14g', 'sup-thuong-ciao-churu-tuyp-ca-hoi-ho-tro-long-4x14g-03', 'Súp Thưởng Ciao Churu Tuýp Cá Hồi Hỗ Trợ Lông 4x14g chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-003', 'Gói tiêu chuẩn', 48000, 46
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ca-hoi-ho-tro-long-4x14g-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-ciao-churu-tuyp-ca-hoi-ho-tro-long-4x14g-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655184/mochi_pet/products_v2/banh-thuong-03.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-tuyp-ca-hoi-ho-tro-long-4x14g-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Ciao Churu Dành Cho Chó Vị Gà Phô Mai 4x14g', 'sup-thuong-ciao-churu-danh-cho-cho-vi-ga-pho-mai-4x14g-04', 'Súp Thưởng Ciao Churu Dành Cho Chó Vị Gà Phô Mai 4x14g chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-004', 'Gói tiêu chuẩn', 49000, 48
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-danh-cho-cho-vi-ga-pho-mai-4x14g-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-ciao-churu-danh-cho-cho-vi-ga-pho-mai-4x14g-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655186/mochi_pet/products_v2/banh-thuong-04.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-ciao-churu-danh-cho-cho-vi-ga-pho-mai-4x14g-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Ức Gà Sấy Dẻo Tự Nhiên 100g', 'banh-thuong-wanpy-uc-ga-say-deo-tu-nhien-100g-05', 'Bánh Thưởng Wanpy Ức Gà Sấy Dẻo Tự Nhiên 100g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-005', 'Gói tiêu chuẩn', 55000, 50
FROM products p WHERE p.slug = 'banh-thuong-wanpy-uc-ga-say-deo-tu-nhien-100g-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-uc-ga-say-deo-tu-nhien-100g-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722943/mochi_pet/products_v2/banh-thuong-05.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-uc-ga-say-deo-tu-nhien-100g-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Thanh Gà Quấn Canxi Sạch Răng 100g', 'banh-thuong-wanpy-thanh-ga-quan-canxi-sach-rang-100g-06', 'Bánh Thưởng Wanpy Thanh Gà Quấn Canxi Sạch Răng 100g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-006', 'Gói tiêu chuẩn', 58000, 52
FROM products p WHERE p.slug = 'banh-thuong-wanpy-thanh-ga-quan-canxi-sach-rang-100g-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-thanh-ga-quan-canxi-sach-rang-100g-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722945/mochi_pet/products_v2/banh-thuong-06.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-thanh-ga-quan-canxi-sach-rang-100g-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Súp Thưởng Mèo 5 Thanh Mix Vị', 'banh-thuong-wanpy-sup-thuong-meo-5-thanh-mix-vi-07', 'Bánh Thưởng Wanpy Súp Thưởng Mèo 5 Thanh Mix Vị chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-007', 'Gói tiêu chuẩn', 29000, 54
FROM products p WHERE p.slug = 'banh-thuong-wanpy-sup-thuong-meo-5-thanh-mix-vi-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-sup-thuong-meo-5-thanh-mix-vi-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722946/mochi_pet/products_v2/banh-thuong-07.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-sup-thuong-meo-5-thanh-mix-vi-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Viên Thịt Vịt Mềm Huấn Luyện 100g', 'banh-thuong-wanpy-vien-thit-vit-mem-huan-luyen-100g-08', 'Bánh Thưởng Wanpy Viên Thịt Vịt Mềm Huấn Luyện 100g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-008', 'Gói tiêu chuẩn', 55000, 56
FROM products p WHERE p.slug = 'banh-thuong-wanpy-vien-thit-vit-mem-huan-luyen-100g-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-vien-thit-vit-mem-huan-luyen-100g-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722948/mochi_pet/products_v2/banh-thuong-08.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-vien-thit-vit-mem-huan-luyen-100g-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Cá Tuyết Sấy Lạnh Cho Boss 100g', 'banh-thuong-wanpy-ca-tuyet-say-lanh-cho-boss-100g-09', 'Bánh Thưởng Wanpy Cá Tuyết Sấy Lạnh Cho Boss 100g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-009', 'Gói tiêu chuẩn', 62000, 58
FROM products p WHERE p.slug = 'banh-thuong-wanpy-ca-tuyet-say-lanh-cho-boss-100g-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-ca-tuyet-say-lanh-cho-boss-100g-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722950/mochi_pet/products_v2/banh-thuong-09.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-ca-tuyet-say-lanh-cho-boss-100g-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Me-O Creamy Vị Cá Ngừ & Sò Điệp 4x15g', 'sup-thuong-me-o-creamy-vi-ca-ngu-so-diep-4x15g-10', 'Súp Thưởng Me-O Creamy Vị Cá Ngừ & Sò Điệp 4x15g chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-010', 'Gói tiêu chuẩn', 35000, 60
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ca-ngu-so-diep-4x15g-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-me-o-creamy-vi-ca-ngu-so-diep-4x15g-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722952/mochi_pet/products_v2/banh-thuong-10.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ca-ngu-so-diep-4x15g-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Me-O Creamy Vị Gà & Gan Thơm Béo 4x15g', 'sup-thuong-me-o-creamy-vi-ga-gan-thom-beo-4x15g-11', 'Súp Thưởng Me-O Creamy Vị Gà & Gan Thơm Béo 4x15g chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-011', 'Gói tiêu chuẩn', 35000, 62
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ga-gan-thom-beo-4x15g-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-me-o-creamy-vi-ga-gan-thom-beo-4x15g-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722954/mochi_pet/products_v2/banh-thuong-11.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ga-gan-thom-beo-4x15g-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Súp Thưởng Me-O Creamy Vị Cá Hồi Mượt Lông 4x15g', 'sup-thuong-me-o-creamy-vi-ca-hoi-muot-long-4x15g-12', 'Súp Thưởng Me-O Creamy Vị Cá Hồi Mượt Lông 4x15g chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-012', 'Gói tiêu chuẩn', 35000, 64
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ca-hoi-muot-long-4x15g-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'sup-thuong-me-o-creamy-vi-ca-hoi-muot-long-4x15g-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798722956/mochi_pet/products_v2/banh-thuong-12.jpg', 0
FROM products p WHERE p.slug = 'sup-thuong-me-o-creamy-vi-ca-hoi-muot-long-4x15g-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng SmartHeart Xương Gặm Sạch Răng Bạc Hà', 'banh-thuong-smartheart-xuong-gam-sach-rang-bac-ha-13', 'Bánh Thưởng SmartHeart Xương Gặm Sạch Răng Bạc Hà chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-013', 'Gói tiêu chuẩn', 39000, 66
FROM products p WHERE p.slug = 'banh-thuong-smartheart-xuong-gam-sach-rang-bac-ha-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-smartheart-xuong-gam-sach-rang-bac-ha-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-smartheart-xuong-gam-sach-rang-bac-ha-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng SmartHeart Bánh Quy Vị Bò Sữa 100g', 'banh-thuong-smartheart-banh-quy-vi-bo-sua-100g-14', 'Bánh Thưởng SmartHeart Bánh Quy Vị Bò Sữa 100g chính hãng SmartHeart, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'SmartHeart'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-014', 'Gói tiêu chuẩn', 35000, 68
FROM products p WHERE p.slug = 'banh-thuong-smartheart-banh-quy-vi-bo-sua-100g-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-smartheart-banh-quy-vi-bo-sua-100g-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-smartheart-banh-quy-vi-bo-sua-100g-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Que Nhai Thịt Bò Sấy Khô 100g', 'banh-thuong-wanpy-que-nhai-thit-bo-say-kho-100g-15', 'Bánh Thưởng Wanpy Que Nhai Thịt Bò Sấy Khô 100g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-015', 'Gói tiêu chuẩn', 59000, 70
FROM products p WHERE p.slug = 'banh-thuong-wanpy-que-nhai-thit-bo-say-kho-100g-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-que-nhai-thit-bo-say-kho-100g-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-que-nhai-thit-bo-say-kho-100g-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Ciao Thịt Gà Nướng Nguyên Miếng 25g', 'banh-thuong-ciao-thit-ga-nuong-nguyen-mieng-25g-16', 'Bánh Thưởng Ciao Thịt Gà Nướng Nguyên Miếng 25g chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-016', 'Gói tiêu chuẩn', 32000, 72
FROM products p WHERE p.slug = 'banh-thuong-ciao-thit-ga-nuong-nguyen-mieng-25g-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-ciao-thit-ga-nuong-nguyen-mieng-25g-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446300/sup-thuong-mochi-uc-ga-trung-cut.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-ciao-thit-ga-nuong-nguyen-mieng-25g-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Ciao Cá Ngừ Nướng Thơm Lừng 25g', 'banh-thuong-ciao-ca-ngu-nuong-thom-lung-25g-17', 'Bánh Thưởng Ciao Cá Ngừ Nướng Thơm Lừng 25g chính hãng Ciao, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Ciao'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-017', 'Gói tiêu chuẩn', 32000, 74
FROM products p WHERE p.slug = 'banh-thuong-ciao-ca-ngu-nuong-thom-lung-25g-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-ciao-ca-ngu-nuong-thom-lung-25g-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446448/xuong-gam-sach-rang-vi-bac-ha-mochi.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-ciao-ca-ngu-nuong-thom-lung-25g-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Xúc Xích Gà Phô Mai Cho Boss 10 Cây', 'banh-thuong-wanpy-xuc-xich-ga-pho-mai-cho-boss-10-cay-18', 'Bánh Thưởng Wanpy Xúc Xích Gà Phô Mai Cho Boss 10 Cây chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-018', 'Gói tiêu chuẩn', 38000, 76
FROM products p WHERE p.slug = 'banh-thuong-wanpy-xuc-xich-ga-pho-mai-cho-boss-10-cay-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-xuc-xich-ga-pho-mai-cho-boss-10-cay-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-xuc-xich-ga-pho-mai-cho-boss-10-cay-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Royal Canin Educ Ít Calo Huấn Luyện Cún', 'banh-thuong-royal-canin-educ-it-calo-huan-luyen-cun-19', 'Bánh Thưởng Royal Canin Educ Ít Calo Huấn Luyện Cún chính hãng Royal Canin, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Royal Canin'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-019', 'Gói tiêu chuẩn', 65000, 78
FROM products p WHERE p.slug = 'banh-thuong-royal-canin-educ-it-calo-huan-luyen-cun-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-royal-canin-educ-it-calo-huan-luyen-cun-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-royal-canin-educ-it-calo-huan-luyen-cun-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Bánh Thưởng Wanpy Đông Khô Ức Gà Nguyên Chất 50g', 'banh-thuong-wanpy-dong-kho-uc-ga-nguyen-chat-50g-20', 'Bánh Thưởng Wanpy Đông Khô Ức Gà Nguyên Chất 50g chính hãng Wanpy, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'banh-thuong' AND b.name = 'Wanpy'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-BAN-020', 'Gói tiêu chuẩn', 79000, 80
FROM products p WHERE p.slug = 'banh-thuong-wanpy-dong-kho-uc-ga-nguyen-chat-50g-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'banh-thuong-wanpy-dong-kho-uc-ga-nguyen-chat-50g-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg', 0
FROM products p WHERE p.slug = 'banh-thuong-wanpy-dong-kho-uc-ga-nguyen-chat-50g-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Catsan Đất Sét Kháng Khuẩn Bao 5L', 'cat-ve-sinh-catsan-dat-set-khang-khuan-bao-5l-01', 'Cát Vệ Sinh Catsan Đất Sét Kháng Khuẩn Bao 5L chính hãng Catsan, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Catsan'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-001', 'Gói tiêu chuẩn', 145000, 42
FROM products p WHERE p.slug = 'cat-ve-sinh-catsan-dat-set-khang-khuan-bao-5l-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-catsan-dat-set-khang-khuan-bao-5l-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655187/mochi_pet/products_v2/cat-ve-sinh-01.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-catsan-dat-set-khang-khuan-bao-5l-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Catsan Vón Cục Nhanh Ultra Clumping 5L', 'cat-ve-sinh-catsan-von-cuc-nhanh-ultra-clumping-5l-02', 'Cát Vệ Sinh Catsan Vón Cục Nhanh Ultra Clumping 5L chính hãng Catsan, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Catsan'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-002', 'Gói tiêu chuẩn', 175000, 44
FROM products p WHERE p.slug = 'cat-ve-sinh-catsan-von-cuc-nhanh-ultra-clumping-5l-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-catsan-von-cuc-nhanh-ultra-clumping-5l-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655189/mochi_pet/products_v2/cat-ve-sinh-02.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-catsan-von-cuc-nhanh-ultra-clumping-5l-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành PETKIT Everclean Xả Bồn Cầu 6L', 'cat-dau-nanh-petkit-everclean-xa-bon-cau-6l-03', 'Cát Đậu Nành PETKIT Everclean Xả Bồn Cầu 6L chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-003', 'Gói tiêu chuẩn', 155000, 46
FROM products p WHERE p.slug = 'cat-dau-nanh-petkit-everclean-xa-bon-cau-6l-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-petkit-everclean-xa-bon-cau-6l-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655191/mochi_pet/products_v2/cat-ve-sinh-03.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-petkit-everclean-xa-bon-cau-6l-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Hỗn Hợp PETKIT Đậu Nành & Bentonite Than Hoạt Tính', 'cat-hon-hop-petkit-dau-nanh-bentonite-than-hoat-tinh-04', 'Cát Hỗn Hợp PETKIT Đậu Nành & Bentonite Than Hoạt Tính chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-004', 'Gói tiêu chuẩn', 165000, 48
FROM products p WHERE p.slug = 'cat-hon-hop-petkit-dau-nanh-bentonite-than-hoat-tinh-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-hon-hop-petkit-dau-nanh-bentonite-than-hoat-tinh-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655192/mochi_pet/products_v2/cat-ve-sinh-04.jpg', 0
FROM products p WHERE p.slug = 'cat-hon-hop-petkit-dau-nanh-bentonite-than-hoat-tinh-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Me-O Đất Sét Hương Chanh Tươi Mát 5L', 'cat-ve-sinh-me-o-dat-set-huong-chanh-tuoi-mat-5l-05', 'Cát Vệ Sinh Me-O Đất Sét Hương Chanh Tươi Mát 5L chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-005', 'Gói tiêu chuẩn', 89000, 50
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-chanh-tuoi-mat-5l-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-me-o-dat-set-huong-chanh-tuoi-mat-5l-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655194/mochi_pet/products_v2/cat-ve-sinh-05.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-chanh-tuoi-mat-5l-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Me-O Đất Sét Hương Táo Xanh 5L', 'cat-ve-sinh-me-o-dat-set-huong-tao-xanh-5l-06', 'Cát Vệ Sinh Me-O Đất Sét Hương Táo Xanh 5L chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-006', 'Gói tiêu chuẩn', 89000, 52
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-tao-xanh-5l-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-me-o-dat-set-huong-tao-xanh-5l-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655196/mochi_pet/products_v2/cat-ve-sinh-06.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-tao-xanh-5l-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Me-O Đất Sét Hương Cà Phê Khử Mùi 5L', 'cat-ve-sinh-me-o-dat-set-huong-ca-phe-khu-mui-5l-07', 'Cát Vệ Sinh Me-O Đất Sét Hương Cà Phê Khử Mùi 5L chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-007', 'Gói tiêu chuẩn', 89000, 54
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-ca-phe-khu-mui-5l-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-me-o-dat-set-huong-ca-phe-khu-mui-5l-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655198/mochi_pet/products_v2/cat-ve-sinh-07.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-dat-set-huong-ca-phe-khu-mui-5l-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành Mochi Studio Hương Trà Xanh Nhật Bản 6L', 'cat-dau-nanh-mochi-studio-huong-tra-xanh-nhat-ban-6l-08', 'Cát Đậu Nành Mochi Studio Hương Trà Xanh Nhật Bản 6L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-008', 'Gói tiêu chuẩn', 129000, 56
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-tra-xanh-nhat-ban-6l-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-mochi-studio-huong-tra-xanh-nhat-ban-6l-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655199/mochi_pet/products_v2/cat-ve-sinh-08.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-tra-xanh-nhat-ban-6l-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành Mochi Studio Hương Đào Ngọt Ngào 6L', 'cat-dau-nanh-mochi-studio-huong-dao-ngot-ngao-6l-09', 'Cát Đậu Nành Mochi Studio Hương Đào Ngọt Ngào 6L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-009', 'Gói tiêu chuẩn', 129000, 58
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-dao-ngot-ngao-6l-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-mochi-studio-huong-dao-ngot-ngao-6l-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655191/mochi_pet/products_v2/cat-ve-sinh-03.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-dao-ngot-ngao-6l-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành Mochi Studio Hương Sữa Bắp Tự Nhiên 6L', 'cat-dau-nanh-mochi-studio-huong-sua-bap-tu-nhien-6l-10', 'Cát Đậu Nành Mochi Studio Hương Sữa Bắp Tự Nhiên 6L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-010', 'Gói tiêu chuẩn', 129000, 60
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-sua-bap-tu-nhien-6l-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-mochi-studio-huong-sua-bap-tu-nhien-6l-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655192/mochi_pet/products_v2/cat-ve-sinh-04.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-sua-bap-tu-nhien-6l-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành Mochi Studio Hương Oải Hương Thư Giãn 6L', 'cat-dau-nanh-mochi-studio-huong-oai-huong-thu-gian-6l-11', 'Cát Đậu Nành Mochi Studio Hương Oải Hương Thư Giãn 6L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-011', 'Gói tiêu chuẩn', 129000, 62
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-oai-huong-thu-gian-6l-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-mochi-studio-huong-oai-huong-thu-gian-6l-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655199/mochi_pet/products_v2/cat-ve-sinh-08.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-mochi-studio-huong-oai-huong-thu-gian-6l-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Thủy Tinh Silica Mochi Studio Siêu Thấm Hút 3.8L', 'cat-thuy-tinh-silica-mochi-studio-sieu-tham-hut-3-8l-12', 'Cát Thủy Tinh Silica Mochi Studio Siêu Thấm Hút 3.8L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-012', 'Gói tiêu chuẩn', 115000, 64
FROM products p WHERE p.slug = 'cat-thuy-tinh-silica-mochi-studio-sieu-tham-hut-3-8l-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-thuy-tinh-silica-mochi-studio-sieu-tham-hut-3-8l-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655194/mochi_pet/products_v2/cat-ve-sinh-05.jpg', 0
FROM products p WHERE p.slug = 'cat-thuy-tinh-silica-mochi-studio-sieu-tham-hut-3-8l-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hạt Khử Mùi Cát Vệ Sinh Mochi Studio Than Hoạt Tính 450g', 'hat-khu-mui-cat-ve-sinh-mochi-studio-than-hoat-tinh-450g-13', 'Hạt Khử Mùi Cát Vệ Sinh Mochi Studio Than Hoạt Tính 450g chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-013', 'Gói tiêu chuẩn', 59000, 66
FROM products p WHERE p.slug = 'hat-khu-mui-cat-ve-sinh-mochi-studio-than-hoat-tinh-450g-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hat-khu-mui-cat-ve-sinh-mochi-studio-than-hoat-tinh-450g-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813038/mochi_pet/products_v2/cat-ve-sinh-13.jpg', 0
FROM products p WHERE p.slug = 'hat-khu-mui-cat-ve-sinh-mochi-studio-than-hoat-tinh-450g-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Gỗ Thông Tự Nhiên Mochi Studio Không Bụi 5L', 'cat-go-thong-tu-nhien-mochi-studio-khong-bui-5l-14', 'Cát Gỗ Thông Tự Nhiên Mochi Studio Không Bụi 5L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-014', 'Gói tiêu chuẩn', 119000, 68
FROM products p WHERE p.slug = 'cat-go-thong-tu-nhien-mochi-studio-khong-bui-5l-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-go-thong-tu-nhien-mochi-studio-khong-bui-5l-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813040/mochi_pet/products_v2/cat-ve-sinh-14.jpg', 0
FROM products p WHERE p.slug = 'cat-go-thong-tu-nhien-mochi-studio-khong-bui-5l-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Thảm Hứng Cát Mèo Mochi Studio 2 Lớp Tổ Ong Xám', 'tham-hung-cat-meo-mochi-studio-2-lop-to-ong-xam-15', 'Thảm Hứng Cát Mèo Mochi Studio 2 Lớp Tổ Ong Xám chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-015', 'Gói tiêu chuẩn', 95000, 70
FROM products p WHERE p.slug = 'tham-hung-cat-meo-mochi-studio-2-lop-to-ong-xam-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'tham-hung-cat-meo-mochi-studio-2-lop-to-ong-xam-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813042/mochi_pet/products_v2/cat-ve-sinh-15.jpg', 0
FROM products p WHERE p.slug = 'tham-hung-cat-meo-mochi-studio-2-lop-to-ong-xam-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Xẻng Xúc Cát Mèo Mochi Studio Nhôm Đúc Kèm Đế Đứng', 'xeng-xuc-cat-meo-mochi-studio-nhom-duc-kem-de-dung-16', 'Xẻng Xúc Cát Mèo Mochi Studio Nhôm Đúc Kèm Đế Đứng chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-016', 'Gói tiêu chuẩn', 85000, 72
FROM products p WHERE p.slug = 'xeng-xuc-cat-meo-mochi-studio-nhom-duc-kem-de-dung-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'xeng-xuc-cat-meo-mochi-studio-nhom-duc-kem-de-dung-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813043/mochi_pet/products_v2/cat-ve-sinh-16.jpg', 0
FROM products p WHERE p.slug = 'xeng-xuc-cat-meo-mochi-studio-nhom-duc-kem-de-dung-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Vệ Sinh Me-O Hương Hoa Hồng Dịu Nhẹ 10L', 'cat-ve-sinh-me-o-huong-hoa-hong-diu-nhe-10l-17', 'Cát Vệ Sinh Me-O Hương Hoa Hồng Dịu Nhẹ 10L chính hãng Me-O, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Me-O'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-017', 'Gói tiêu chuẩn', 155000, 74
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-huong-hoa-hong-diu-nhe-10l-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-ve-sinh-me-o-huong-hoa-hong-diu-nhe-10l-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655196/mochi_pet/products_v2/cat-ve-sinh-06.jpg', 0
FROM products p WHERE p.slug = 'cat-ve-sinh-me-o-huong-hoa-hong-diu-nhe-10l-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Cát Đậu Nành Hạt Nhuyễn PETKIT Không Bám Chân 6L', 'cat-dau-nanh-hat-nhuyen-petkit-khong-bam-chan-6l-18', 'Cát Đậu Nành Hạt Nhuyễn PETKIT Không Bám Chân 6L chính hãng PETKIT, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'PETKIT'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-018', 'Gói tiêu chuẩn', 169000, 76
FROM products p WHERE p.slug = 'cat-dau-nanh-hat-nhuyen-petkit-khong-bam-chan-6l-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'cat-dau-nanh-hat-nhuyen-petkit-khong-bam-chan-6l-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655198/mochi_pet/products_v2/cat-ve-sinh-07.jpg', 0
FROM products p WHERE p.slug = 'cat-dau-nanh-hat-nhuyen-petkit-khong-bam-chan-6l-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Xịt Khử Mùi Khay Cát Sinh Học TropiClean 236ml', 'xit-khu-mui-khay-cat-sinh-hoc-tropiclean-236ml-19', 'Xịt Khử Mùi Khay Cát Sinh Học TropiClean 236ml chính hãng TropiClean, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'TropiClean'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-019', 'Gói tiêu chuẩn', 179000, 78
FROM products p WHERE p.slug = 'xit-khu-mui-khay-cat-sinh-hoc-tropiclean-236ml-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'xit-khu-mui-khay-cat-sinh-hoc-tropiclean-236ml-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813038/mochi_pet/products_v2/cat-ve-sinh-13.jpg', 0
FROM products p WHERE p.slug = 'xit-khu-mui-khay-cat-sinh-hoc-tropiclean-236ml-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Combo 3 Túi Cát Đậu Nành Mochi Studio Mix 3 Mùi 18L', 'combo-3-tui-cat-dau-nanh-mochi-studio-mix-3-mui-18l-20', 'Combo 3 Túi Cát Đậu Nành Mochi Studio Mix 3 Mùi 18L chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'CAT', 'ALL', true, ARRAY[]::text[], 'Thành phần tự nhiên chọn lọc, an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'cat-ve-sinh' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-CAT-020', 'Gói tiêu chuẩn', 359000, 80
FROM products p WHERE p.slug = 'combo-3-tui-cat-dau-nanh-mochi-studio-mix-3-mui-18l-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'combo-3-tui-cat-dau-nanh-mochi-studio-mix-3-mui-18l-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798813040/mochi_pet/products_v2/cat-ve-sinh-14.jpg', 0
FROM products p WHERE p.slug = 'combo-3-tui-cat-dau-nanh-mochi-studio-mix-3-mui-18l-20';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Tự Thu Flexi New Classic Dây Dù 5m Đỏ', 'day-dat-tu-thu-flexi-new-classic-day-du-5m-do-01', 'Dây Dắt Tự Thu Flexi New Classic Dây Dù 5m Đỏ chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-001', 'Tiêu chuẩn', 345000, 42
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-new-classic-day-du-5m-do-01'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-tu-thu-flexi-new-classic-day-du-5m-do-01');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655201/mochi_pet/products_v2/day-dat-01.jpg', 0
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-new-classic-day-du-5m-do-01';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Tự Thu Flexi New Classic Dây Bản Dẹt 5m Đen', 'day-dat-tu-thu-flexi-new-classic-day-ban-det-5m-den-02', 'Dây Dắt Tự Thu Flexi New Classic Dây Bản Dẹt 5m Đen chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-002', 'Tiêu chuẩn', 395000, 44
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-new-classic-day-ban-det-5m-den-02'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-tu-thu-flexi-new-classic-day-ban-det-5m-den-02');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655203/mochi_pet/products_v2/day-dat-02.jpg', 0
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-new-classic-day-ban-det-5m-den-02';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Tự Thu Flexi Design Xanh Mint 5m Thời Trang', 'day-dat-tu-thu-flexi-design-xanh-mint-5m-thoi-trang-03', 'Dây Dắt Tự Thu Flexi Design Xanh Mint 5m Thời Trang chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-003', 'Tiêu chuẩn', 425000, 46
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-design-xanh-mint-5m-thoi-trang-03'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-tu-thu-flexi-design-xanh-mint-5m-thoi-trang-03');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655205/mochi_pet/products_v2/day-dat-03.jpg', 0
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-design-xanh-mint-5m-thoi-trang-03';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Tự Thu Flexi Neon Phản Quang Vàng 5m', 'day-dat-tu-thu-flexi-neon-phan-quang-vang-5m-04', 'Dây Dắt Tự Thu Flexi Neon Phản Quang Vàng 5m chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-004', 'Tiêu chuẩn', 445000, 48
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-neon-phan-quang-vang-5m-04'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-tu-thu-flexi-neon-phan-quang-vang-5m-04');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655206/mochi_pet/products_v2/day-dat-04.jpg', 0
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-neon-phan-quang-vang-5m-04';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Tự Thu Flexi Giant Cho Chó Lớn Trên 50kg 8m', 'day-dat-tu-thu-flexi-giant-cho-cho-lon-tren-50kg-8m-05', 'Dây Dắt Tự Thu Flexi Giant Cho Chó Lớn Trên 50kg 8m chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-005', 'Tiêu chuẩn', 790000, 50
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-giant-cho-cho-lon-tren-50kg-8m-05'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-tu-thu-flexi-giant-cho-cho-lon-tren-50kg-8m-05');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655208/mochi_pet/products_v2/day-dat-05.jpg', 0
FROM products p WHERE p.slug = 'day-dat-tu-thu-flexi-giant-cho-cho-lon-tren-50kg-8m-05';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Yếm Ngực Mochi Studio Phản Quang Thoáng Khí Xanh Navy', 'yem-nguc-mochi-studio-phan-quang-thoang-khi-xanh-navy-06', 'Yếm Ngực Mochi Studio Phản Quang Thoáng Khí Xanh Navy chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-006', 'Tiêu chuẩn', 145000, 52
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-phan-quang-thoang-khi-xanh-navy-06'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'yem-nguc-mochi-studio-phan-quang-thoang-khi-xanh-navy-06');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655210/mochi_pet/products_v2/day-dat-06.jpg', 0
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-phan-quang-thoang-khi-xanh-navy-06';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Yếm Ngực Mochi Studio Kèm Dây Dắt Hình Cánh Thiên Thần', 'yem-nguc-mochi-studio-kem-day-dat-hinh-canh-thien-than-07', 'Yếm Ngực Mochi Studio Kèm Dây Dắt Hình Cánh Thiên Thần chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-007', 'Tiêu chuẩn', 129000, 54
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-kem-day-dat-hinh-canh-thien-than-07'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'yem-nguc-mochi-studio-kem-day-dat-hinh-canh-thien-than-07');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655212/mochi_pet/products_v2/day-dat-07.jpg', 0
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-kem-day-dat-hinh-canh-thien-than-07';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Dù Tròn Mochi Studio Khóa Móc Leo Núi Siêu Bền', 'day-dat-du-tron-mochi-studio-khoa-moc-leo-nui-sieu-ben-08', 'Dây Dắt Dù Tròn Mochi Studio Khóa Móc Leo Núi Siêu Bền chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-008', 'Tiêu chuẩn', 115000, 56
FROM products p WHERE p.slug = 'day-dat-du-tron-mochi-studio-khoa-moc-leo-nui-sieu-ben-08'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-du-tron-mochi-studio-khoa-moc-leo-nui-sieu-ben-08');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655214/mochi_pet/products_v2/day-dat-08.jpg', 0
FROM products p WHERE p.slug = 'day-dat-du-tron-mochi-studio-khoa-moc-leo-nui-sieu-ben-08';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Yếm Ngực Mochi Studio Chống Giật Có Tay Cầm Cho Cún Lớn', 'yem-nguc-mochi-studio-chong-giat-co-tay-cam-cho-cun-lon-09', 'Yếm Ngực Mochi Studio Chống Giật Có Tay Cầm Cho Cún Lớn chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-009', 'Tiêu chuẩn', 215000, 58
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-chong-giat-co-tay-cam-cho-cun-lon-09'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'yem-nguc-mochi-studio-chong-giat-co-tay-cam-cho-cun-lon-09');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655201/mochi_pet/products_v2/day-dat-01.jpg', 0
FROM products p WHERE p.slug = 'yem-nguc-mochi-studio-chong-giat-co-tay-cam-cho-cun-lon-09';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Da Bò Thật Mochi Studio Khóa Đồng Nâu Cổ Điển', 'vong-co-da-bo-that-mochi-studio-khoa-dong-nau-co-dien-10', 'Vòng Cổ Da Bò Thật Mochi Studio Khóa Đồng Nâu Cổ Điển chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-010', 'Tiêu chuẩn', 135000, 60
FROM products p WHERE p.slug = 'vong-co-da-bo-that-mochi-studio-khoa-dong-nau-co-dien-10'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-da-bo-that-mochi-studio-khoa-dong-nau-co-dien-10');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655203/mochi_pet/products_v2/day-dat-02.jpg', 0
FROM products p WHERE p.slug = 'vong-co-da-bo-that-mochi-studio-khoa-dong-nau-co-dien-10';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Chuông Nhật Bản Mochi Studio Vải Gấm Đỏ Cho Mèo', 'vong-co-chuong-nhat-ban-mochi-studio-vai-gam-do-cho-meo-11', 'Vòng Cổ Chuông Nhật Bản Mochi Studio Vải Gấm Đỏ Cho Mèo chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-011', 'Tiêu chuẩn', 49000, 62
FROM products p WHERE p.slug = 'vong-co-chuong-nhat-ban-mochi-studio-vai-gam-do-cho-meo-11'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-chuong-nhat-ban-mochi-studio-vai-gam-do-cho-meo-11');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655205/mochi_pet/products_v2/day-dat-03.jpg', 0
FROM products p WHERE p.slug = 'vong-co-chuong-nhat-ban-mochi-studio-vai-gam-do-cho-meo-11';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Đèn LED Sạc USB Mochi Studio Phát Sáng Ban Đêm', 'vong-co-den-led-sac-usb-mochi-studio-phat-sang-ban-dem-12', 'Vòng Cổ Đèn LED Sạc USB Mochi Studio Phát Sáng Ban Đêm chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-012', 'Tiêu chuẩn', 99000, 64
FROM products p WHERE p.slug = 'vong-co-den-led-sac-usb-mochi-studio-phat-sang-ban-dem-12'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-den-led-sac-usb-mochi-studio-phat-sang-ban-dem-12');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655206/mochi_pet/products_v2/day-dat-04.jpg', 0
FROM products p WHERE p.slug = 'vong-co-den-led-sac-usb-mochi-studio-phat-sang-ban-dem-12';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Đôi Mochi Studio Dắt 2 Boss Cùng Lúc Không Rối', 'day-dat-doi-mochi-studio-dat-2-boss-cung-luc-khong-roi-13', 'Dây Dắt Đôi Mochi Studio Dắt 2 Boss Cùng Lúc Không Rối chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-013', 'Tiêu chuẩn', 139000, 66
FROM products p WHERE p.slug = 'day-dat-doi-mochi-studio-dat-2-boss-cung-luc-khong-roi-13'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-doi-mochi-studio-dat-2-boss-cung-luc-khong-roi-13');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655208/mochi_pet/products_v2/day-dat-05.jpg', 0
FROM products p WHERE p.slug = 'day-dat-doi-mochi-studio-dat-2-boss-cung-luc-khong-roi-13';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Yếm Ngực Họa Tiết Dâu Tây Mochi Studio Dễ Thương', 'yem-nguc-hoa-tiet-dau-tay-mochi-studio-de-thuong-14', 'Yếm Ngực Họa Tiết Dâu Tây Mochi Studio Dễ Thương chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-014', 'Tiêu chuẩn', 119000, 68
FROM products p WHERE p.slug = 'yem-nguc-hoa-tiet-dau-tay-mochi-studio-de-thuong-14'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'yem-nguc-hoa-tiet-dau-tay-mochi-studio-de-thuong-14');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655210/mochi_pet/products_v2/day-dat-06.jpg', 0
FROM products p WHERE p.slug = 'yem-nguc-hoa-tiet-dau-tay-mochi-studio-de-thuong-14';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây Dắt Rảnh Tay Đeo Hông Mochi Studio Cho Sen Chạy Bộ', 'day-dat-ranh-tay-deo-hong-mochi-studio-cho-sen-chay-bo-15', 'Dây Dắt Rảnh Tay Đeo Hông Mochi Studio Cho Sen Chạy Bộ chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-015', 'Tiêu chuẩn', 185000, 70
FROM products p WHERE p.slug = 'day-dat-ranh-tay-deo-hong-mochi-studio-cho-sen-chay-bo-15'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-dat-ranh-tay-deo-hong-mochi-studio-cho-sen-chay-bo-15');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655212/mochi_pet/products_v2/day-dat-07.jpg', 0
FROM products p WHERE p.slug = 'day-dat-ranh-tay-deo-hong-mochi-studio-cho-sen-chay-bo-15';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Nơ Bướm Mochi Studio Lịch Lãm Cho Boss Dự Tiệc', 'vong-co-no-buom-mochi-studio-lich-lam-cho-boss-du-tiec-16', 'Vòng Cổ Nơ Bướm Mochi Studio Lịch Lãm Cho Boss Dự Tiệc chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-016', 'Tiêu chuẩn', 69000, 72
FROM products p WHERE p.slug = 'vong-co-no-buom-mochi-studio-lich-lam-cho-boss-du-tiec-16'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-no-buom-mochi-studio-lich-lam-cho-boss-du-tiec-16');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655214/mochi_pet/products_v2/day-dat-08.jpg', 0
FROM products p WHERE p.slug = 'vong-co-no-buom-mochi-studio-lich-lam-cho-boss-du-tiec-16';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Dây An Toàn Cài Ghế Ô Tô Mochi Studio Bảo Vệ Boss', 'day-an-toan-cai-ghe-o-to-mochi-studio-bao-ve-boss-17', 'Dây An Toàn Cài Ghế Ô Tô Mochi Studio Bảo Vệ Boss chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-017', 'Tiêu chuẩn', 79000, 74
FROM products p WHERE p.slug = 'day-an-toan-cai-ghe-o-to-mochi-studio-bao-ve-boss-17'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'day-an-toan-cai-ghe-o-to-mochi-studio-bao-ve-boss-17');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655201/mochi_pet/products_v2/day-dat-01.jpg', 0
FROM products p WHERE p.slug = 'day-an-toan-cai-ghe-o-to-mochi-studio-bao-ve-boss-17';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Yếm Lưới Mochi Studio Mát Mẻ Mùa Hè Màu Cam San Hô', 'yem-luoi-mochi-studio-mat-me-mua-he-mau-cam-san-ho-18', 'Yếm Lưới Mochi Studio Mát Mẻ Mùa Hè Màu Cam San Hô chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-018', 'Tiêu chuẩn', 125000, 76
FROM products p WHERE p.slug = 'yem-luoi-mochi-studio-mat-me-mua-he-mau-cam-san-ho-18'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'yem-luoi-mochi-studio-mat-me-mua-he-mau-cam-san-ho-18');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655203/mochi_pet/products_v2/day-dat-02.jpg', 0
FROM products p WHERE p.slug = 'yem-luoi-mochi-studio-mat-me-mua-he-mau-cam-san-ho-18';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Vòng Cổ Vải Denim Mochi Studio Phối Khăn Bandana', 'vong-co-vai-denim-mochi-studio-phoi-khan-bandana-19', 'Vòng Cổ Vải Denim Mochi Studio Phối Khăn Bandana chính hãng Mochi Studio, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Mochi Studio'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-019', 'Tiêu chuẩn', 75000, 78
FROM products p WHERE p.slug = 'vong-co-vai-denim-mochi-studio-phoi-khan-bandana-19'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'vong-co-vai-denim-mochi-studio-phoi-khan-bandana-19');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655205/mochi_pet/products_v2/day-dat-03.jpg', 0
FROM products p WHERE p.slug = 'vong-co-vai-denim-mochi-studio-phoi-khan-bandana-19';
INSERT INTO products (category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at)
SELECT c.id, b.id, 'Hộp Đèn Pin Gắn Dây Dắt Flexi LED Lighting System', 'hop-den-pin-gan-day-dat-flexi-led-lighting-system-20', 'Hộp Đèn Pin Gắn Dây Dắt Flexi LED Lighting System chính hãng Flexi, an toàn và tiện lợi dành riêng cho Boss & Sen tại Mochi Pet.', 'ALL', 'ALL', false, ARRAY[]::text[], 'Chất liệu cao cấp, bền bỉ và an toàn cho Boss', 'ACTIVE', NULL
FROM categories c, brands b
WHERE c.slug = 'day-dat' AND b.name = 'Flexi'
ON CONFLICT (slug) DO UPDATE SET
  category_id = EXCLUDED.category_id,
  brand_id = EXCLUDED.brand_id,
  name = EXCLUDED.name,
  description = EXCLUDED.description,
  status = 'ACTIVE',
  deleted_at = NULL;

INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
SELECT p.id, 'MC-DAY-020', 'Tiêu chuẩn', 320000, 80
FROM products p WHERE p.slug = 'hop-den-pin-gan-day-dat-flexi-led-lighting-system-20'
ON CONFLICT (sku) DO UPDATE SET
  price = EXCLUDED.price,
  stock_qty = EXCLUDED.stock_qty;

DELETE FROM product_images WHERE product_id = (SELECT id FROM products WHERE slug = 'hop-den-pin-gan-day-dat-flexi-led-lighting-system-20');
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798655206/mochi_pet/products_v2/day-dat-04.jpg', 0
FROM products p WHERE p.slug = 'hop-den-pin-gan-day-dat-flexi-led-lighting-system-20';

COMMIT;