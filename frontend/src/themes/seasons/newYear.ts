import type { SeasonalThemeConfig } from '../types'

export const newYearTheme: SeasonalThemeConfig = {
  id: 'new_year',
  label: 'Năm Mới Rộn Ràng',
  shortLabel: 'Năm Mới',
  description:
    'Sắc đỏ son & vàng kim Tết cổ truyền cùng hoa mai, hoa đào 5 cánh rơi, dây đèn lồng lụa đỏ và cành mai đào – pháo hoa rực rỡ.',
  dateWindow: { start: '12-28', end: '02-15' },
  effect: 'petals',
  decorationStyle: 'lanterns',
  logoAccessory: 'new-year',
  announcement: {
    pill: 'Tết Sum Vầy 2027',
    message:
      'Du xuân cùng bé yêu — Săn bao lì xì giảm giá đầu năm, đặt lịch Spa tân trang đón Tết và giao hỏa tốc tận nơi.',
    ctaLabel: 'Mở lì xì ngay',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #7F1D1D 0%, #B91C1C 45%, #B45309 100%)',
  },
  hero: {
    badge: 'Đón Xuân & Năm Mới · Mochi Pet',
    headline: 'Tân trang diện mạo rạng rỡ cho bé yêu đón Năm Mới',
    subline:
      'Chuẩn bị dinh dưỡng cao cấp, đặt lịch Spa làm đẹp kịp Tết và theo dõi Shipper giao hàng hỏa tốc ngay trên bản đồ.',
    fact: 'Lì xì đầu năm · Lịch Spa xuyên Tết · Giao hàng hỏa tốc từ chi nhánh gần nhất',
    primaryCta: 'Săn lì xì đầu năm',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Combo Spa du xuân rạng rỡ',
    seasonPill: 'Chào Xuân 2027',
  },
  promoTag: 'Lì xì Năm Mới',
  tokens: {
    primary: '#B91C1C',
    primaryHover: '#991B1B',
    accent: '#B45309',
    accentHover: '#92400E',
    badge: '#FDE047',
    surface: '#FEE2E2',
    surfaceAlt: '#FFFBEB',
    darkSurface: '#6B0F1A',
    ink: '#2E1114',
    inkMuted: '#6B3F44',
    heroBg: '#FFF8F0',
    headerAccentBorder: 'rgba(185, 28, 28, 0.28)',
  },
}
