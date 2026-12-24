import type { SeasonalThemeConfig } from '../types'

export const newYearTheme: SeasonalThemeConfig = {
  id: 'new_year',
  label: 'Năm Mới Rộn Ràng',
  shortLabel: 'Năm Mới',
  description:
    'Sắc đỏ - vàng kim rực rỡ đón Tết & Năm Mới cùng hiệu ứng hoa mai hoa đào rơi và đèn lồng lễ hội trên thanh điều hướng.',
  dateWindow: { start: '12-28', end: '02-15' },
  effect: 'petals',
  decorationStyle: 'lanterns',
  logoAccessory: 'new-year',
  announcement: {
    pill: 'Chào Xuân 2027',
    message:
      'Du xuân cùng bé yêu — Nhận mã lì xì giảm giá đơn hàng, đặt lịch Spa tân trang đón Tết và giao nhanh từ chi nhánh gần bạn.',
    ctaLabel: 'Nhận ưu đãi Tết',
    targetSection: '#experience',
  },
  hero: {
    badge: 'Đón Năm Mới · Mochi Pet',
    headline: 'Tân trang diện mạo rạng rỡ cho bé yêu đón Năm Mới',
    subline:
      'Chuẩn bị dinh dưỡng cao cấp, đặt lịch Spa làm đẹp kịp Tết và theo dõi Shipper giao hàng hỏa tốc ngay trên bản đồ.',
    fact: 'Lì xì đầu năm · Lịch Spa xuyên Tết · Giao hàng hỏa tốc từ chi nhánh gần nhất',
    primaryCta: 'Săn ưu đãi đầu năm',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Combo Spa du xuân rạng rỡ',
    seasonPill: 'Năm Mới 2027',
  },
  promoTag: 'Lì xì Năm Mới',
  tokens: {
    primary: '#B91C1C',
    primaryHover: '#991B1B',
    accent: '#D97706',
    accentHover: '#B45309',
    badge: '#FCD34D',
    surface: '#FEE2E2',
    surfaceAlt: '#FFF7ED',
    ink: '#291518',
    inkMuted: '#6B4248',
    heroBg: '#FFF8F1',
    headerAccentBorder: 'rgba(185, 28, 28, 0.25)',
  },
}
