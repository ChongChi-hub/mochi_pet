import type { SeasonalThemeConfig } from '../types'

export const vietnamCultureTheme: SeasonalThemeConfig = {
  id: 'vietnam_culture',
  label: 'Ngày Văn Hóa Việt Nam',
  shortLabel: 'Văn Hóa Việt',
  calendarHint: '24/11 · Tuần lễ Văn hóa Việt',
  previewEmoji: '🪷🎋',
  description:
    'Sắc ngọc bích gốm Chu Đậu & hồng sen lụa thanh tao với dây hoa sen – nón lá mini, cành tre trúc, sóng thủy ba và cánh hoa sen bay nhẹ.',
  dateWindow: { start: '11-20', end: '11-27' },
  effect: 'lotus-petals',
  decorationStyle: 'lotus-conical',
  logoAccessory: 'vietnam-culture',
  announcement: {
    pill: 'Tôn Vinh Văn Hóa Việt',
    message:
      'Ngày Văn Hóa Việt Nam 24/11 — Trải nghiệm giao diện di sản Sen – Nón lá và nhận ưu đãi chăm sóc thú cưng tinh tế.',
    ctaLabel: 'Nhận ưu đãi di sản',
    targetSection: '#experience',
    gradient: 'linear-gradient(90deg, #134E4A 0%, #0E635D 55%, #BE185D 100%)',
  },
  hero: {
    badge: 'Ngày Văn Hóa Việt Nam · Mochi Pet',
    headline: 'Nét đẹp văn hóa Việt hòa quyện cùng sự chăm sóc tinh tế cho bé yêu',
    subline:
      'Lựa chọn dinh dưỡng lành tính, đặt lịch Spa thư giãn nhẹ nhàng và trải nghiệm dịch vụ giao hàng tận tâm trên bản đồ.',
    fact: 'Cảm hứng Sen & Nón lá · Mỹ phẩm tắm dịu nhẹ thiên nhiên · Giao tận cửa từ chi nhánh gần bạn',
    primaryCta: 'Khám phá ưu đãi',
    secondaryCta: 'Khám phá toàn bộ tiện ích',
    frameTag: 'Trải nghiệm Spa hương sen dịu nhẹ',
    seasonPill: 'Văn Hóa Việt 24/11',
  },
  promoTag: 'Ưu đãi Văn Hóa Việt',
  tokens: {
    primary: '#0E635D',
    primaryHover: '#0A4945',
    accent: '#BE185D',
    accentHover: '#9D174D',
    badge: '#FCD34D',
    surface: '#CCFBF1',
    surfaceAlt: '#FDF2F8',
    darkSurface: '#134E4A',
    ink: '#132A27',
    inkMuted: '#3B544F',
    heroBg: '#F6FBF9',
    headerAccentBorder: 'rgba(14, 99, 93, 0.25)',
  },
}
