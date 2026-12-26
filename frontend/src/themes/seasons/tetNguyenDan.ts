import type { SeasonalThemeConfig } from '../types'

export const tetNguyenDanTheme: SeasonalThemeConfig = {
  id: 'tet_nguyen_dan',
  label: 'Tết Nguyên Đán Cổ Truyền',
  shortLabel: 'Tết Nguyên Đán',
  calendarHint: '23/12 – 15/01 Âm lịch',
  previewEmoji: '🧧🏮',
  description:
    'Sắc đỏ son & vàng mai Tết cổ truyền Việt Nam với hoa mai – hoa đào 5 cánh rơi, dây đèn lồng lụa đỏ khánh Phúc và bao lì xì may mắn.',
  effect: 'petals',
  decorationStyle: 'lanterns',
  logoAccessory: 'tet-blossom',
  announcement: {
    pill: 'Tết Nguyên Đán Sum Vầy',
    message:
      'Du xuân cùng bé yêu — Săn bao lì xì giảm giá đầu xuân, đặt lịch Spa tân trang đón Tết và giao hỏa tốc tận cửa.',
    ctaLabel: 'Mở lì xì ngay',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #7F1D1D 0%, #B91C1C 50%, #B45309 100%)',
  },
  hero: {
    badge: 'Đón Tết Nguyên Đán · Mochi Pet',
    headline: 'Tân trang diện mạo rạng rỡ cho bé yêu đón Tết Nguyên Đán',
    subline:
      'Chuẩn bị dinh dưỡng cao cấp, đặt lịch Spa làm đẹp đón xuân và theo dõi Shipper giao hàng hỏa tốc ngay trên bản đồ.',
    fact: 'Lì xì đầu xuân · Lịch Spa đón Tết · Giao hàng hỏa tốc từ chi nhánh gần nhất',
    primaryCta: 'Săn lì xì Tết',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Combo Spa du xuân rạng rỡ',
    seasonPill: 'Tết Nguyên Đán',
  },
  promoTag: 'Lì xì Tết Cổ Truyền',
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
    inkMuted: '#5C3438',
    heroBg: '#FFF8F0',
    headerAccentBorder: 'rgba(185, 28, 28, 0.28)',
  },
}
