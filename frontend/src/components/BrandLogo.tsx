import { Link } from 'react-router-dom'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import type { SeasonalLogoAccessory } from '../themes/types'

const ACCESSORY_SYMBOLS: Record<Exclude<SeasonalLogoAccessory, 'none'>, string> = {
  'santa-hat': '❄',
  'new-year': '✨',
  'tet-blossom': '✿',
  'hung-kings': '✦',
  'national-day': '★',
  'mid-autumn': '☾',
  'vietnam-culture': '✿',
}

export function BrandLogo({ to = '/' }: { to?: string }) {
  const { theme } = useSeasonalTheme()
  const accessory =
    theme.logoAccessory !== 'none' ? ACCESSORY_SYMBOLS[theme.logoAccessory] : null

  return (
    <Link
      to={to}
      aria-label="Mochi Pet"
      className="group relative inline-flex shrink-0 items-center rounded-lg py-0.5 focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-primary)] focus-visible:ring-offset-2"
    >
      <div className="relative flex h-9 items-center sm:h-10">
        <picture className="h-full">
          <source srcSet="/logo-wordmark.webp" type="image/webp" />
          <img
            src="/logo-wordmark.png"
            alt="Mochi Pet"
            width={140}
            height={44}
            decoding="async"
            className="h-full w-auto object-contain transition-transform duration-200 group-hover:scale-[1.03]"
          />
        </picture>
        {accessory && (
          <span
            aria-hidden="true"
            title={theme.label}
            className="absolute -top-1 -right-2 inline-flex h-4 w-4 items-center justify-center rounded-full bg-[var(--color-accent)] text-[9px] font-bold text-white shadow-sm ring-2 ring-white"
          >
            {accessory}
          </span>
        )}
      </div>
    </Link>
  )
}
