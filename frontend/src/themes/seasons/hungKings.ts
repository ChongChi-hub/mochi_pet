import type { SeasonalThemeConfig } from '../types'

export const hungKingsTheme: SeasonalThemeConfig = {
  id: 'hung_kings',
  label: 'Giỗ Tổ Hùng Vương (10/3 ÂL)',
  shortLabel: 'Giỗ Tổ 10/3',
  calendarHint: 'Mùng 10 tháng 3 Âm lịch',
  previewEmoji: '🥁⛰️',
  description:
    'Hào khí Lạc Việt với sắc đỏ đồng – nâu đất ấm, họa tiết Trống Đồng Đông Sơn, mái đình Nghĩa Lĩnh, dây cờ hội ngũ sắc và đốm sáng vàng đồng.',
  effect: 'gold-embers',
  decorationStyle: 'hung-kings-flags',
  logoAccessory: 'hung-kings',
  announcement: {
    pill: 'Giỗ Tổ Hùng Vương 10/3',
    message:
      'Hướng về nguồn cội — Ưu đãi kỳ nghỉ lễ Giỗ Tổ Hùng Vương, đặt lịch Spa chăm bé trước chuyến du lịch gia đình.',
    ctaLabel: 'Xem ưu đãi 10/3',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #3F160E 0%, #991B1B 50%, #92400E 100%)',
  },
  hero: {
    badge: 'Hướng Về Nguồn Cội 10/3 ÂL · Mochi Pet',
    headline: 'Nghỉ lễ Giỗ Tổ Hùng Vương trọn vẹn, chăm bé yêu chu toàn',
    subline:
      'Đặt lịch Spa chăm sóc lông da cho bé trước kỳ nghỉ 10/3 Âm lịch và sắm sẵn dinh dưỡng chính hãng giao nhanh tận cửa.',
    fact: 'Họa tiết Trống Đồng Đông Sơn · Lịch Spa dịp lễ 10/3 · Giao hàng tận nhà toàn khu vực',
    primaryCta: 'Đặt lịch Spa dịp lễ',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Chăm sóc bé yêu dịp Giỗ Tổ',
    seasonPill: 'Giỗ Tổ 10/3 ÂL',
  },
  promoTag: 'Ưu đãi Giỗ Tổ 10/3',
  tokens: {
    primary: '#991B1B',
    primaryHover: '#7F1D1D',
    accent: '#92400E',
    accentHover: '#78350F',
    badge: '#FCD34D',
    surface: '#FDE8D7',
    surfaceAlt: '#FEF7EC',
    darkSurface: '#3F160E',
    ink: '#2B1810',
    inkMuted: '#5C4438',
    heroBg: '#FDF9F3',
    headerAccentBorder: 'rgba(153, 27, 27, 0.26)',
  },
}
