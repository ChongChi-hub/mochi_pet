export type SeasonId =
  | 'default'
  | 'new_year'
  | 'tet_nguyen_dan'
  | 'christmas'
  | 'hung_kings'
  | 'national_day'
  | 'mid_autumn'
  | 'vietnam_culture'

export type SeasonalEffectType =
  | 'none'
  | 'snow'
  | 'petals'
  | 'countdown-fireworks'
  | 'gold-embers'
  | 'confetti-stars'
  | 'lantern-glow'
  | 'lotus-petals'

export type SeasonalDecorationStyle =
  | 'none'
  | 'garland-lights'
  | 'lanterns'
  | 'countdown-bunting'
  | 'hung-kings-flags'
  | 'national-bunting'
  | 'star-lanterns'
  | 'lotus-conical'

export type SeasonalLogoAccessory =
  | 'none'
  | 'santa-hat'
  | 'new-year'
  | 'tet-blossom'
  | 'hung-kings'
  | 'national-day'
  | 'mid-autumn'
  | 'vietnam-culture'

export interface SeasonalTokens {
  primary: string
  primaryHover: string
  accent: string
  accentHover: string
  badge: string
  surface: string
  surfaceAlt: string
  darkSurface: string
  ink: string
  inkMuted: string
  heroBg: string
  headerAccentBorder: string
}

export interface SeasonalThemeConfig {
  id: SeasonId
  label: string
  shortLabel: string
  calendarHint: string
  previewEmoji: string
  description: string
  dateWindow?: { start: string; end: string }
  effect: SeasonalEffectType
  decorationStyle: SeasonalDecorationStyle
  logoAccessory: SeasonalLogoAccessory
  announcement: {
    pill: string
    message: string
    ctaLabel: string
    targetSection: string
    gradient: string
  } | null
  hero: {
    badge: string
    headline: string
    subline: string
    fact: string
    primaryCta: string
    secondaryCta: string
    frameTag: string
    seasonPill?: string
  }
  promoTag: string
  tokens: SeasonalTokens
}
