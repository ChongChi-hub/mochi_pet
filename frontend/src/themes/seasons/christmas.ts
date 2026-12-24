import type { SeasonalThemeConfig } from '../types'

export const christmasTheme: SeasonalThemeConfig = {
  id: 'christmas',
  label: 'Giáng Sinh An Lành',
  shortLabel: 'Giáng Sinh',
  description:
    'Không khí Giáng Sinh ấm áp với hiệu ứng tuyết rơi nhẹ, dải đèn trang trí đầu trang và thông điệp ưu đãi mùa lễ hội.',
  dateWindow: { start: '12-10', end: '12-27' },
  effect: 'snow',
  decorationStyle: 'garland-lights',
  logoAccessory: 'santa-hat',
  announcement: {
    pill: 'Giáng Sinh 2026',
    message:
      'Ưu đãi mùa Giáng Sinh tại Mochi Pet — Săn coupon giảm giá, đặt lịch Spa giữ chỗ và theo dõi giao hàng tận nơi.',
    ctaLabel: 'Khám phá ngay',
    targetSection: '#experience',
  },
  hero: {
    badge: 'Mùa Giáng Sinh · Mochi Pet',
    headline: 'Chăm sóc trọn vẹn và làm đẹp cho bé yêu mùa Giáng Sinh',
    subline:
      'Mua sắm dinh dưỡng chọn lọc an toàn dị ứng, đặt lịch Spa theo dõi từng bước và giao hàng tận cửa từ chi nhánh gần bạn.',
    fact: 'Sản phẩm chính hãng · Đặt lịch Spa chọn chuyên viên · Theo dõi Shipper trực tiếp trên bản đồ',
    primaryCta: 'Đăng ký nhận ưu đãi',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Gói Spa Giáng Sinh ấm áp',
    seasonPill: 'Mùa Giáng Sinh 2026',
  },
  promoTag: 'Quà Giáng Sinh',
  tokens: {
    primary: '#0E7C7B',
    primaryHover: '#0A5E5D',
    accent: '#FF7A59',
    accentHover: '#E55B39',
    badge: '#FFC857',
    surface: '#DDF1EE',
    surfaceAlt: '#EEF8F6',
    ink: '#12303A',
    inkMuted: '#46616A',
    heroBg: '#F4FAF9',
    headerAccentBorder: 'rgba(14, 124, 123, 0.25)',
  },
}
