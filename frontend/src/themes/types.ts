export type SeasonId = 'default' | 'christmas' | 'new_year'

export type SeasonalEffectType = 'none' | 'snow' | 'petals'

export type SeasonalDecorationStyle = 'none' | 'garland-lights' | 'lanterns'

export type SeasonalLogoAccessory = 'none' | 'santa-hat' | 'new-year'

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
