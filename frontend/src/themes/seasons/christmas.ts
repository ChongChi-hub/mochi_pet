import type { SeasonalThemeConfig } from '../types'

export const christmasTheme: SeasonalThemeConfig = {
  id: 'christmas',
  label: 'Giáng Sinh An Lành',
  shortLabel: 'Giáng Sinh',
  dateWindow: { start: '12-10', end: '12-27' },
  effect: 'snow',
  decorationStyle: 'garland-lights',
  logoAccessory: 'santa-hat',
  announcement: {
    pill: 'Giáng Sinh 2026',
    message: 'Chào mừng mùa Giáng Sinh cùng PetCare Hub — Đăng ký tài khoản để sẵn sàng đặt lịch Spa & quản lý thú cưng.',
    ctaLabel: 'Khám phá lộ trình',
    targetSection: '#modules',
  },
  hero: {
    badge: 'Mùa Giáng Sinh · PetCare Hub',
    headline: 'Chăm sóc và làm đẹp cho bé đón mùa Giáng Sinh',
    subline:
      'Nền tảng tích hợp mua sắm dinh dưỡng an toàn dị ứng, đặt lịch Spa chống trùng ca và hồ sơ sức khỏe thú cưng.',
    fact: 'Đã kết nối hệ thống tài khoản, bảo mật JWT & phân quyền trực tiếp với PostgreSQL',
    primaryCta: 'Bắt đầu ngay',
    secondaryCta: 'Xem lộ trình tính năng',
    frameTag: 'Gói Spa Giáng Sinh ấm áp',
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
