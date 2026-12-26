import type { SeasonalThemeConfig } from '../types'

export const nationalDayTheme: SeasonalThemeConfig = {
  id: 'national_day',
  label: 'Quốc Khánh 2/9 Tự Hào',
  shortLabel: 'Quốc Khánh 2/9',
  calendarHint: '02/09 Dương lịch',
  previewEmoji: '🇻🇳⭐',
  description:
    'Sắc đỏ cờ – vàng sao rạng rỡ với dây cờ đỏ sao vàng dưới thanh điều hướng, ngôi sao 5 cánh & pháo hoa đại lễ cùng ngôi sao vàng bay nhẹ.',
  dateWindow: { start: '08-25', end: '09-05' },
  effect: 'confetti-stars',
  decorationStyle: 'national-bunting',
  logoAccessory: 'national-day',
  announcement: {
    pill: 'Quốc Khánh 2/9',
    message:
      'Mừng Quốc Khánh nước Cộng hòa XHCN Việt Nam — Săn mã giảm giá Đại Lễ 2/9 và đặt lịch Spa cho bé yêu vui kỳ nghỉ.',
    ctaLabel: 'Nhận ưu đãi 2/9',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #7F1D1D 0%, #B91C1C 55%, #A16207 100%)',
  },
  hero: {
    badge: 'Mừng Quốc Khánh 2/9 · Mochi Pet',
    headline: 'Tưng bừng mừng Quốc Khánh 2/9 cùng bé cưng khỏe đẹp',
    subline:
      'Chuẩn bị thực phẩm dinh dưỡng chọn lọc, giữ chỗ Spa nhanh chóng và theo dõi giao hàng tận nơi suốt kỳ nghỉ lễ 2/9.',
    fact: 'Ưu đãi Đại lễ 2/9 · Đội ngũ Groomer phục vụ xuyên lễ · Giao nhanh theo chi nhánh gần nhất',
    primaryCta: 'Nhận ưu đãi 2/9',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Combo chăm sóc Đại lễ 2/9',
    seasonPill: 'Quốc Khánh 2/9',
  },
  promoTag: 'Mừng Đại Lễ 2/9',
  tokens: {
    primary: '#B91C1C',
    primaryHover: '#991B1B',
    accent: '#A16207',
    accentHover: '#854D0E',
    badge: '#FACC15',
    surface: '#FEE2E2',
    surfaceAlt: '#FEFCE8',
    darkSurface: '#5C0F14',
    ink: '#261214',
    inkMuted: '#5B4245',
    heroBg: '#FFF9F7',
    headerAccentBorder: 'rgba(185, 28, 28, 0.28)',
  },
}
