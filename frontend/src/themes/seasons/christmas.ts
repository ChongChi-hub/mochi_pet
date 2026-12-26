import type { SeasonalThemeConfig } from '../types'

export const christmasTheme: SeasonalThemeConfig = {
  id: 'christmas',
  label: 'Giáng Sinh An Lành',
  shortLabel: 'Giáng Sinh',
  calendarHint: '24/12 – 25/12 Dương lịch',
  previewEmoji: '❄️🎁',
  description:
    'Sắc xanh thông Noel & đỏ Giáng Sinh đặc trưng cùng bông tuyết pha lê rơi, dây trái châu & sao vàng, cây thông & hộp quà trên trang chủ.',
  dateWindow: { start: '12-10', end: '12-27' },
  effect: 'snow',
  decorationStyle: 'garland-lights',
  logoAccessory: 'santa-hat',
  announcement: {
    pill: 'Giáng Sinh 2026',
    message:
      'Đón Noel ấm áp cùng bé yêu — Săn mã quà tặng Giáng Sinh, đặt lịch Spa giữ chỗ và giao nhanh tận nhà.',
    ctaLabel: 'Nhận quà Noel',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #14532D 0%, #991B1B 50%, #14532D 100%)',
  },
  hero: {
    badge: 'Mùa Giáng Sinh An Lành · Mochi Pet',
    headline: 'Chăm sóc trọn vẹn và làm đẹp cho bé yêu mùa Giáng Sinh',
    subline:
      'Mua sắm dinh dưỡng chọn lọc an toàn dị ứng, đặt lịch Spa mùa lễ hội theo dõi từng bước và giao hàng tận cửa từ chi nhánh gần bạn.',
    fact: 'Quà tặng Noel · Đặt lịch Spa chọn chuyên viên · Theo dõi Shipper trực tiếp trên bản đồ',
    primaryCta: 'Đăng ký nhận quà Noel',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Gói Spa Giáng Sinh ấm áp',
    seasonPill: 'Giáng Sinh 2026',
  },
  promoTag: 'Quà Giáng Sinh',
  tokens: {
    primary: '#166534',
    primaryHover: '#14532D',
    accent: '#B91C1C',
    accentHover: '#991B1B',
    badge: '#FDE047',
    surface: '#DCFCE7',
    surfaceAlt: '#FEF2F2',
    darkSurface: '#0E3B26',
    ink: '#0F291E',
    inkMuted: '#3F574A',
    heroBg: '#F2FBF5',
    headerAccentBorder: 'rgba(22, 101, 52, 0.28)',
  },
}
