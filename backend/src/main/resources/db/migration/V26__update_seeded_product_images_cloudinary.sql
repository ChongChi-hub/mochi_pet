-- Update all 50 seeded sample products to use matching Cloudinary HTTPS product images.
-- Keeps V6 migration immutable while upgrading seeded catalog media for VPS & production readiness.

WITH product_cloudinary_map (slug, image_url) AS (
    VALUES
    ('hat-royal-canin-poodle-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg'),
    ('hat-royal-canin-mini-puppy', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-mini-puppy.jpg'),
    ('hat-royal-canin-maxi-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446257/hat-royal-canin-maxi-adult.jpg'),
    ('hat-royal-canin-medium-ageing-10', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446260/hat-royal-canin-medium-ageing-10.jpg'),
    ('hat-smartheart-vi-bo-nuong-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg'),
    ('hat-smartheart-gold-puppy-ga-trung', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446263/hat-smartheart-gold-puppy-ga-trung.jpg'),
    ('pate-smartheart-thit-cuu-gao-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/pate-smartheart-thit-cuu-gao-cho-cho.jpg'),
    ('hat-mochi-grain-free-ca-hoi-khoai-lang-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006037/hat-mochi-grain-free-ca-hoi-khoai-lang.jpg'),
    ('pate-mochi-thit-bo-ham-rau-cu-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446269/pate-mochi-thit-bo-ham-rau-cu-cho-cho.jpg'),
    ('xuong-gam-sach-rang-vi-bac-ha-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446448/xuong-gam-sach-rang-vi-bac-ha-mochi.jpg'),
    ('banh-thuong-say-lanh-uc-ga-mochi-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg'),
    ('banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg'),
    ('pate-smartheart-thit-heo-gan-cho-cho-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446286/pate-smartheart-thit-heo-gan-cho-cho-con.jpg'),
    ('sua-bot-dinh-duong-mochi-puppy-milk', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446289/sua-bot-dinh-duong-mochi-puppy-milk.jpg'),
    ('hat-royal-canin-indoor-27-meo-trong-nha', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-royal-canin-indoor-27-cho-meo.jpg'),
    ('hat-royal-canin-kitten-36-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006067/hat-royal-canin-kitten-36-cho-meo-con.jpg'),
    ('hat-royal-canin-british-shorthair-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446451/hat-royal-canin-british-shorthair-adult.jpg'),
    ('hat-royal-canin-ageing-12-meo-cao-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446457/hat-royal-canin-ageing-12-meo-cao-tuoi.jpg'),
    ('hat-whiskas-vi-ca-ngu-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg'),
    ('hat-whiskas-junior-ca-bien-sua-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446461/hat-whiskas-junior-ca-bien-sua-meo-con.png'),
    ('pate-whiskas-tui-80g-ca-thu-ca-ngu', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/pate-whiskas-80g-ca-thu-ca-ngu.jpg'),
    ('hat-me-o-vi-hai-san-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg'),
    ('sup-thuong-me-o-creamy-ca-ngu-so-diep', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg'),
    ('pate-me-o-vi-ga-gan-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446292/pate-me-o-vi-ga-gan-meo-con.jpg'),
    ('hat-mochi-grain-free-thit-vit-ca-tuyet-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446295/hat-mochi-grain-free-thit-vit-ca-tuyet-meo.jpg'),
    ('pate-mochi-ca-hoi-tuoi-bi-do-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446298/pate-mochi-ca-hoi-tuoi-bi-do-meo.jpg'),
    ('sup-thuong-mochi-uc-ga-trung-cut', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446300/sup-thuong-mochi-uc-ga-trung-cut.jpg'),
    ('gel-dinh-duong-tieu-bui-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446463/gel-dinh-duong-tieu-bui-long-mochi.jpg'),
    ('men-vi-sinh-tieu-hoa-mochi-probiotic', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446465/men-vi-sinh-tieu-hoa-mochi-probiotic.jpg'),
    ('dau-ca-hoi-na-uy-ep-lanh-mochi-omega', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446469/dau-ca-hoi-na-uy-ep-lanh-mochi-omega.jpg'),
    ('vien-nhai-bo-sung-canxi-vitamin-d3-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446472/vien-nhai-bo-sung-canxi-vitamin-d3-mochi.jpg'),
    ('bot-thit-bo-say-lanh-rac-com-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446475/bot-thit-bo-say-lanh-rac-com-mochi.jpg'),
    ('sua-tam-sos-do-cho-long-nau-do', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg'),
    ('sua-tam-sos-trang-lam-sang-long', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446514/sua-tam-sos-trang-lam-sang-long.png'),
    ('sua-tam-sos-xanh-duong-mem-muot-long-dai', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-duong-mem-muot-long-dai.jpg'),
    ('sua-tam-sos-xanh-la-ngua-ve-ran', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-la-ngua-ve-ran.jpg'),
    ('sua-tam-sos-hong-tao-phong-poodle', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446531/sua-tam-sos-hong-tao-phong-poodle.png'),
    ('sua-tam-kho-bot-tuyet-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446533/sua-tam-kho-bot-tuyet-mochi.jpg'),
    ('xit-duong-long-chong-roi-mochi-silk-mist', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446535/xit-duong-long-chong-roi-mochi-silk-mist.webp'),
    ('dau-xa-phuc-hoi-long-mochi-botanical', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446537/dau-xa-phuc-hoi-long-mochi-botanical.webp'),
    ('cat-dau-nanh-mochi-tofu-tra-xanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg'),
    ('dung-dich-ve-sinh-tai-mochi-ear-care', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446540/dung-dich-ve-sinh-tai-mochi-ear-care.jpg'),
    ('khan-uot-lau-mat-mui-mochi-100-to', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446542/khan-uot-lau-mat-mui-mochi-100-to.jpg'),
    ('xit-khu-khuan-khu-mui-chuong-trai-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446545/xit-khu-khuan-khu-mui-chuong-trai-mochi.jpg'),
    ('bat-an-doi-inox-chong-truot-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/bat-an-doi-inox-chong-truot-mochi.jpg'),
    ('luoc-chai-long-rung-tu-day-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006072/luoc-chai-long-rung-tu-day-long-mochi.jpg'),
    ('bong-cao-su-nhoi-thuc-an-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446547/bong-cao-su-nhoi-thuc-an-cho-cho.jpg'),
    ('can-cau-meo-gan-long-vu-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/can-cau-meo-gan-long-vu-chuong-mochi.jpg'),
    ('day-dat-yem-thoang-khi-phan-quang-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/day-dat-yem-thoang-khi-phan-quang-mochi.jpg'),
    ('dem-nam-mua-he-vai-lanh-mochi-cushion', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446549/dem-nam-mua-he-vai-lanh-mochi-cushion.jpg')
)
DELETE FROM product_images pi
USING products p, product_cloudinary_map m
WHERE pi.product_id = p.id
  AND p.slug = m.slug
  AND pi.sort_order > 0
  AND pi.url LIKE '/images/%';

WITH product_cloudinary_map (slug, image_url) AS (
    VALUES
    ('hat-royal-canin-poodle-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg'),
    ('hat-royal-canin-mini-puppy', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-mini-puppy.jpg'),
    ('hat-royal-canin-maxi-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446257/hat-royal-canin-maxi-adult.jpg'),
    ('hat-royal-canin-medium-ageing-10', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446260/hat-royal-canin-medium-ageing-10.jpg'),
    ('hat-smartheart-vi-bo-nuong-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg'),
    ('hat-smartheart-gold-puppy-ga-trung', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446263/hat-smartheart-gold-puppy-ga-trung.jpg'),
    ('pate-smartheart-thit-cuu-gao-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/pate-smartheart-thit-cuu-gao-cho-cho.jpg'),
    ('hat-mochi-grain-free-ca-hoi-khoai-lang-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006037/hat-mochi-grain-free-ca-hoi-khoai-lang.jpg'),
    ('pate-mochi-thit-bo-ham-rau-cu-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446269/pate-mochi-thit-bo-ham-rau-cu-cho-cho.jpg'),
    ('xuong-gam-sach-rang-vi-bac-ha-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446448/xuong-gam-sach-rang-vi-bac-ha-mochi.jpg'),
    ('banh-thuong-say-lanh-uc-ga-mochi-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg'),
    ('banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg'),
    ('pate-smartheart-thit-heo-gan-cho-cho-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446286/pate-smartheart-thit-heo-gan-cho-cho-con.jpg'),
    ('sua-bot-dinh-duong-mochi-puppy-milk', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446289/sua-bot-dinh-duong-mochi-puppy-milk.jpg'),
    ('hat-royal-canin-indoor-27-meo-trong-nha', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-royal-canin-indoor-27-cho-meo.jpg'),
    ('hat-royal-canin-kitten-36-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006067/hat-royal-canin-kitten-36-cho-meo-con.jpg'),
    ('hat-royal-canin-british-shorthair-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446451/hat-royal-canin-british-shorthair-adult.jpg'),
    ('hat-royal-canin-ageing-12-meo-cao-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446457/hat-royal-canin-ageing-12-meo-cao-tuoi.jpg'),
    ('hat-whiskas-vi-ca-ngu-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg'),
    ('hat-whiskas-junior-ca-bien-sua-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446461/hat-whiskas-junior-ca-bien-sua-meo-con.png'),
    ('pate-whiskas-tui-80g-ca-thu-ca-ngu', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/pate-whiskas-80g-ca-thu-ca-ngu.jpg'),
    ('hat-me-o-vi-hai-san-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg'),
    ('sup-thuong-me-o-creamy-ca-ngu-so-diep', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg'),
    ('pate-me-o-vi-ga-gan-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446292/pate-me-o-vi-ga-gan-meo-con.jpg'),
    ('hat-mochi-grain-free-thit-vit-ca-tuyet-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446295/hat-mochi-grain-free-thit-vit-ca-tuyet-meo.jpg'),
    ('pate-mochi-ca-hoi-tuoi-bi-do-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446298/pate-mochi-ca-hoi-tuoi-bi-do-meo.jpg'),
    ('sup-thuong-mochi-uc-ga-trung-cut', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446300/sup-thuong-mochi-uc-ga-trung-cut.jpg'),
    ('gel-dinh-duong-tieu-bui-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446463/gel-dinh-duong-tieu-bui-long-mochi.jpg'),
    ('men-vi-sinh-tieu-hoa-mochi-probiotic', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446465/men-vi-sinh-tieu-hoa-mochi-probiotic.jpg'),
    ('dau-ca-hoi-na-uy-ep-lanh-mochi-omega', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446469/dau-ca-hoi-na-uy-ep-lanh-mochi-omega.jpg'),
    ('vien-nhai-bo-sung-canxi-vitamin-d3-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446472/vien-nhai-bo-sung-canxi-vitamin-d3-mochi.jpg'),
    ('bot-thit-bo-say-lanh-rac-com-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446475/bot-thit-bo-say-lanh-rac-com-mochi.jpg'),
    ('sua-tam-sos-do-cho-long-nau-do', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg'),
    ('sua-tam-sos-trang-lam-sang-long', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446514/sua-tam-sos-trang-lam-sang-long.png'),
    ('sua-tam-sos-xanh-duong-mem-muot-long-dai', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-duong-mem-muot-long-dai.jpg'),
    ('sua-tam-sos-xanh-la-ngua-ve-ran', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-la-ngua-ve-ran.jpg'),
    ('sua-tam-sos-hong-tao-phong-poodle', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446531/sua-tam-sos-hong-tao-phong-poodle.png'),
    ('sua-tam-kho-bot-tuyet-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446533/sua-tam-kho-bot-tuyet-mochi.jpg'),
    ('xit-duong-long-chong-roi-mochi-silk-mist', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446535/xit-duong-long-chong-roi-mochi-silk-mist.webp'),
    ('dau-xa-phuc-hoi-long-mochi-botanical', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446537/dau-xa-phuc-hoi-long-mochi-botanical.webp'),
    ('cat-dau-nanh-mochi-tofu-tra-xanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg'),
    ('dung-dich-ve-sinh-tai-mochi-ear-care', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446540/dung-dich-ve-sinh-tai-mochi-ear-care.jpg'),
    ('khan-uot-lau-mat-mui-mochi-100-to', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446542/khan-uot-lau-mat-mui-mochi-100-to.jpg'),
    ('xit-khu-khuan-khu-mui-chuong-trai-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446545/xit-khu-khuan-khu-mui-chuong-trai-mochi.jpg'),
    ('bat-an-doi-inox-chong-truot-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/bat-an-doi-inox-chong-truot-mochi.jpg'),
    ('luoc-chai-long-rung-tu-day-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006072/luoc-chai-long-rung-tu-day-long-mochi.jpg'),
    ('bong-cao-su-nhoi-thuc-an-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446547/bong-cao-su-nhoi-thuc-an-cho-cho.jpg'),
    ('can-cau-meo-gan-long-vu-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/can-cau-meo-gan-long-vu-chuong-mochi.jpg'),
    ('day-dat-yem-thoang-khi-phan-quang-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/day-dat-yem-thoang-khi-phan-quang-mochi.jpg'),
    ('dem-nam-mua-he-vai-lanh-mochi-cushion', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446549/dem-nam-mua-he-vai-lanh-mochi-cushion.jpg')
)
UPDATE product_images pi
SET url = m.image_url
FROM products p
JOIN product_cloudinary_map m ON p.slug = m.slug
WHERE pi.product_id = p.id
  AND pi.sort_order = 0;

WITH product_cloudinary_map (slug, image_url) AS (
    VALUES
    ('hat-royal-canin-poodle-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg'),
    ('hat-royal-canin-mini-puppy', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-mini-puppy.jpg'),
    ('hat-royal-canin-maxi-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446257/hat-royal-canin-maxi-adult.jpg'),
    ('hat-royal-canin-medium-ageing-10', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446260/hat-royal-canin-medium-ageing-10.jpg'),
    ('hat-smartheart-vi-bo-nuong-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg'),
    ('hat-smartheart-gold-puppy-ga-trung', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446263/hat-smartheart-gold-puppy-ga-trung.jpg'),
    ('pate-smartheart-thit-cuu-gao-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/pate-smartheart-thit-cuu-gao-cho-cho.jpg'),
    ('hat-mochi-grain-free-ca-hoi-khoai-lang-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006037/hat-mochi-grain-free-ca-hoi-khoai-lang.jpg'),
    ('pate-mochi-thit-bo-ham-rau-cu-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446269/pate-mochi-thit-bo-ham-rau-cu-cho-cho.jpg'),
    ('xuong-gam-sach-rang-vi-bac-ha-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446448/xuong-gam-sach-rang-vi-bac-ha-mochi.jpg'),
    ('banh-thuong-say-lanh-uc-ga-mochi-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg'),
    ('banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg'),
    ('pate-smartheart-thit-heo-gan-cho-cho-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446286/pate-smartheart-thit-heo-gan-cho-cho-con.jpg'),
    ('sua-bot-dinh-duong-mochi-puppy-milk', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446289/sua-bot-dinh-duong-mochi-puppy-milk.jpg'),
    ('hat-royal-canin-indoor-27-meo-trong-nha', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-royal-canin-indoor-27-cho-meo.jpg'),
    ('hat-royal-canin-kitten-36-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006067/hat-royal-canin-kitten-36-cho-meo-con.jpg'),
    ('hat-royal-canin-british-shorthair-adult', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446451/hat-royal-canin-british-shorthair-adult.jpg'),
    ('hat-royal-canin-ageing-12-meo-cao-tuoi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446457/hat-royal-canin-ageing-12-meo-cao-tuoi.jpg'),
    ('hat-whiskas-vi-ca-ngu-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg'),
    ('hat-whiskas-junior-ca-bien-sua-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446461/hat-whiskas-junior-ca-bien-sua-meo-con.png'),
    ('pate-whiskas-tui-80g-ca-thu-ca-ngu', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/pate-whiskas-80g-ca-thu-ca-ngu.jpg'),
    ('hat-me-o-vi-hai-san-meo-truong-thanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg'),
    ('sup-thuong-me-o-creamy-ca-ngu-so-diep', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg'),
    ('pate-me-o-vi-ga-gan-meo-con', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446292/pate-me-o-vi-ga-gan-meo-con.jpg'),
    ('hat-mochi-grain-free-thit-vit-ca-tuyet-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446295/hat-mochi-grain-free-thit-vit-ca-tuyet-meo.jpg'),
    ('pate-mochi-ca-hoi-tuoi-bi-do-meo', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446298/pate-mochi-ca-hoi-tuoi-bi-do-meo.jpg'),
    ('sup-thuong-mochi-uc-ga-trung-cut', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446300/sup-thuong-mochi-uc-ga-trung-cut.jpg'),
    ('gel-dinh-duong-tieu-bui-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446463/gel-dinh-duong-tieu-bui-long-mochi.jpg'),
    ('men-vi-sinh-tieu-hoa-mochi-probiotic', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446465/men-vi-sinh-tieu-hoa-mochi-probiotic.jpg'),
    ('dau-ca-hoi-na-uy-ep-lanh-mochi-omega', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446469/dau-ca-hoi-na-uy-ep-lanh-mochi-omega.jpg'),
    ('vien-nhai-bo-sung-canxi-vitamin-d3-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446472/vien-nhai-bo-sung-canxi-vitamin-d3-mochi.jpg'),
    ('bot-thit-bo-say-lanh-rac-com-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446475/bot-thit-bo-say-lanh-rac-com-mochi.jpg'),
    ('sua-tam-sos-do-cho-long-nau-do', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg'),
    ('sua-tam-sos-trang-lam-sang-long', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446514/sua-tam-sos-trang-lam-sang-long.png'),
    ('sua-tam-sos-xanh-duong-mem-muot-long-dai', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-duong-mem-muot-long-dai.jpg'),
    ('sua-tam-sos-xanh-la-ngua-ve-ran', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-la-ngua-ve-ran.jpg'),
    ('sua-tam-sos-hong-tao-phong-poodle', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446531/sua-tam-sos-hong-tao-phong-poodle.png'),
    ('sua-tam-kho-bot-tuyet-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446533/sua-tam-kho-bot-tuyet-mochi.jpg'),
    ('xit-duong-long-chong-roi-mochi-silk-mist', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446535/xit-duong-long-chong-roi-mochi-silk-mist.webp'),
    ('dau-xa-phuc-hoi-long-mochi-botanical', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446537/dau-xa-phuc-hoi-long-mochi-botanical.webp'),
    ('cat-dau-nanh-mochi-tofu-tra-xanh', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg'),
    ('dung-dich-ve-sinh-tai-mochi-ear-care', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446540/dung-dich-ve-sinh-tai-mochi-ear-care.jpg'),
    ('khan-uot-lau-mat-mui-mochi-100-to', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446542/khan-uot-lau-mat-mui-mochi-100-to.jpg'),
    ('xit-khu-khuan-khu-mui-chuong-trai-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446545/xit-khu-khuan-khu-mui-chuong-trai-mochi.jpg'),
    ('bat-an-doi-inox-chong-truot-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/bat-an-doi-inox-chong-truot-mochi.jpg'),
    ('luoc-chai-long-rung-tu-day-long-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006072/luoc-chai-long-rung-tu-day-long-mochi.jpg'),
    ('bong-cao-su-nhoi-thuc-an-cho-cho', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446547/bong-cao-su-nhoi-thuc-an-cho-cho.jpg'),
    ('can-cau-meo-gan-long-vu-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/can-cau-meo-gan-long-vu-chuong-mochi.jpg'),
    ('day-dat-yem-thoang-khi-phan-quang-mochi', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/day-dat-yem-thoang-khi-phan-quang-mochi.jpg'),
    ('dem-nam-mua-he-vai-lanh-mochi-cushion', 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446549/dem-nam-mua-he-vai-lanh-mochi-cushion.jpg')
)
INSERT INTO product_images (product_id, url, sort_order)
SELECT p.id, m.image_url, 0
FROM products p
JOIN product_cloudinary_map m ON p.slug = m.slug
WHERE NOT EXISTS (
    SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.sort_order = 0
);

UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg' WHERE name = 'Royal Canin' AND logo_url LIKE '/images/%';
UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg' WHERE name = 'SmartHeart' AND logo_url LIKE '/images/%';
UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg' WHERE name = 'Whiskas' AND logo_url LIKE '/images/%';
UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg' WHERE name = 'Me-O' AND logo_url LIKE '/images/%';
UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg' WHERE name = 'SOS' AND logo_url LIKE '/images/%';
UPDATE brands SET logo_url = 'https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg' WHERE name = 'Mochi Pet Studio' AND logo_url LIKE '/images/%';
