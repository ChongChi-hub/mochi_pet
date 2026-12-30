import type { SeasonalThemeConfig } from '../types'

export const defaultTheme: SeasonalThemeConfig = {
  id: 'default',
  label: 'Mặc Định Quanh Năm',
  shortLabel: 'Mặc định',
  calendarHint: 'Quanh năm',
  previewEmoji: '☀️🐾',
  description:
    'Giao diện sáng ấm chuẩn Mochi Pet với tông kem sữa – nâu cacao nhẹ nhàng, thân thiện và không hiệu ứng rơi.',
  effect: 'none',
  decorationStyle: 'none',
  logoAccessory: 'none',
  announcement: null,
  hero: {
    badge: 'Chăm sóc thú cưng chuẩn mực · Mochi Pet',
    headline: 'Chăm sóc toàn diện và làm đẹp cho bé yêu mỗi ngày',
    subline:
      'Mua sắm dinh dưỡng chọn lọc an toàn dị ứng, đặt lịch Spa theo dõi từng bước và giao hàng tận cửa từ chi nhánh gần bạn.',
    fact: 'Sản phẩm chính hãng · Đặt lịch Spa chọn chuyên viên · Theo dõi Shipper trực tiếp trên bản đồ',
    primaryCta: 'Đăng ký nhận ưu đãi',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Gói Spa chăm sóc toàn diện',
    seasonPill: 'Mochi Pet Care',
  },
  promoTag: 'Ưu đãi mỗi ngày',
  tokens: {
    primary: '#7C3A1D',
    primaryHover: '#5D2912',
    accent: '#B45309',
    accentHover: '#92400E',
    badge: '#FDE68A',
    surface: '#F8EDE3',
    surfaceAlt: '#FDF8F3',
    darkSurface: '#5D2912',
    ink: '#3D1E10',
    inkMuted: '#6B4E3D',
    heroBg: '#FFFBF6',
    headerAccentBorder: 'rgba(124, 58, 29, 0.14)',
  },
}
