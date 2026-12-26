import type { SeasonalThemeConfig } from '../types'

export const newYearTheme: SeasonalThemeConfig = {
  id: 'new_year',
  label: 'Tết Dương Lịch Rực Rỡ',
  shortLabel: 'Tết Dương Lịch',
  calendarHint: '31/12 – 02/01 Dương lịch',
  previewEmoji: '🎆🥂',
  description:
    'Sắc xanh đêm giao thừa & vàng champagne rực rỡ cùng dây cờ sao chúc mừng năm mới, pháo hoa đếm ngược và kim tuyến lấp lánh.',
  dateWindow: { start: '12-28', end: '01-05' },
  effect: 'countdown-fireworks',
  decorationStyle: 'countdown-bunting',
  logoAccessory: 'new-year',
  announcement: {
    pill: 'Chào Năm Mới 1/1',
    message:
      'Đếm ngược chào năm mới dương lịch cùng bé yêu — Săn voucher khai năm và đặt lịch Spa đầu năm thật chỉn chu.',
    ctaLabel: 'Săn ưu đãi 1/1',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #0F172A 0%, #1D4ED8 55%, #B45309 100%)',
  },
  hero: {
    badge: 'Chào Năm Mới Dương Lịch · Mochi Pet',
    headline: 'Khởi đầu năm mới rạng rỡ và tràn đầy năng lượng cùng bé yêu',
    subline:
      'Chọn dinh dưỡng chuẩn khoa học, đặt lịch Spa thư giãn dịp nghỉ lễ 1/1 và theo dõi Shipper giao hàng trực tiếp trên bản đồ.',
    fact: 'Voucher đầu năm · Đặt lịch Spa không chờ đợi · Giao nhanh xuyên kỳ nghỉ 1/1',
    primaryCta: 'Nhận ưu đãi Năm Mới',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Gói Spa khởi đầu năm mới',
    seasonPill: 'Happy New Year',
  },
  promoTag: 'Quà Tết Dương 1/1',
  tokens: {
    primary: '#1D4ED8',
    primaryHover: '#1E40AF',
    accent: '#B45309',
    accentHover: '#92400E',
    badge: '#FDE047',
    surface: '#DBEAFE',
    surfaceAlt: '#FEFCE8',
    darkSurface: '#0F172A',
    ink: '#0F172A',
    inkMuted: '#334155',
    heroBg: '#F5F8FF',
    headerAccentBorder: 'rgba(29, 78, 216, 0.25)',
  },
}
