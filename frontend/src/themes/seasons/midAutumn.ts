import type { SeasonalThemeConfig } from '../types'

export const midAutumnTheme: SeasonalThemeConfig = {
  id: 'mid_autumn',
  label: 'Trung Thu & Thiếu Nhi',
  shortLabel: 'Trung Thu · 1/6',
  calendarHint: '01/06 DL & Rằm 15/8 ÂL',
  previewEmoji: '🏮🌕',
  description:
    'Sắc chàm đêm trăng & cam đèn lồng ấm áp dành cho Quốc tế Thiếu nhi 1/6 và Tết Trung Thu với đèn ông sao, đèn cá chép, trăng rằm và hoa đăng.',
  effect: 'lantern-glow',
  decorationStyle: 'star-lanterns',
  logoAccessory: 'mid-autumn',
  announcement: {
    pill: 'Đêm Hội Trăng Rằm & Bé Yêu',
    message:
      'Vui Tết Thiếu Nhi 1/6 & Trung Thu rộn ràng — Tặng quà xinh cho bé cưng và đặt lịch Spa diện bộ cánh đi rước đèn.',
    ctaLabel: 'Săn quà Trăng Rằm',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #1E1B4B 0%, #4338CA 55%, #C2410C 100%)',
  },
  hero: {
    badge: 'Vui Trung Thu & Thiếu Nhi · Mochi Pet',
    headline: 'Lung linh đêm hội trăng rằm cùng bé cưng thật đáng yêu',
    subline:
      'Chọn bánh thưởng an toàn dị ứng, đặt lịch Spa tạo kiểu xinh xắn và nhận quà tặng mùa lễ hội Trung Thu – 1/6.',
    fact: 'Đèn ông sao rực rỡ · Quà tặng đồ chơi cho bé · Giao hàng nhanh theo dõi trên bản đồ',
    primaryCta: 'Khám phá quà lễ hội',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Combo Spa Trăng Rằm đáng yêu',
    seasonPill: 'Trung Thu · 1/6',
  },
  promoTag: 'Quà Trăng Rằm',
  tokens: {
    primary: '#4338CA',
    primaryHover: '#3730A3',
    accent: '#C2410C',
    accentHover: '#9A3412',
    badge: '#FDE047',
    surface: '#E0E7FF',
    surfaceAlt: '#FFF7ED',
    darkSurface: '#1E1B4B',
    ink: '#1E1B4B',
    inkMuted: '#433F6E',
    heroBg: '#F8F7FF',
    headerAccentBorder: 'rgba(67, 56, 202, 0.25)',
  },
}
