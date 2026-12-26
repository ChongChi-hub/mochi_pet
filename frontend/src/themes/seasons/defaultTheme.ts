import type { SeasonalThemeConfig } from '../types'

export const defaultTheme: SeasonalThemeConfig = {
  id: 'default',
  label: 'Mặc Định Quanh Năm',
  shortLabel: 'Mặc định',
  calendarHint: 'Quanh năm',
  previewEmoji: '☀️🐾',
  description:
    'Giao diện tiêu chuẩn thanh lịch của Mochi Pet với tông xanh ngọc – san hô dịu mắt, không hiệu ứng rơi và thanh điều hướng gọn nhẹ.',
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
    primary: '#0B6B6A',
    primaryHover: '#084F4E',
    accent: '#C2410C',
    accentHover: '#9A3412',
    badge: '#FFC857',
    surface: '#DDF1EE',
    surfaceAlt: '#EEF8F6',
    darkSurface: '#12303A',
    ink: '#12303A',
    inkMuted: '#46616A',
    heroBg: '#F4FAF9',
    headerAccentBorder: 'rgba(14, 124, 123, 0.22)',
  },
}
