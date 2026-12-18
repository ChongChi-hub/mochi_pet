export type SeasonId = 'christmas'

export type SeasonalEffectType = 'none' | 'snow'

export interface SeasonalTokens {
  primary: string
  primaryHover: string
  accent: string
  accentHover: string
  badge: string
  surface: string
  surfaceAlt: string
  ink: string
  inkMuted: string
  heroBg: string
  headerAccentBorder: string
}

export interface SeasonalThemeConfig {
  id: SeasonId
  label: string
  shortLabel: string
  dateWindow?: { start: string; end: string }
  effect: SeasonalEffectType
  decorationStyle: 'garland-lights'
  logoAccessory: 'santa-hat'
  announcement: {
    pill: string
    message: string
    ctaLabel: string
    targetSection: string
  } | null
  hero: {
    badge: string
    headline: string
    subline: string
    fact: string
    primaryCta: string
    secondaryCta: string
    frameTag: string
  }
  promoTag: string
  tokens: SeasonalTokens
}
