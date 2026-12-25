import { Link } from 'react-router-dom'
import { useSeasonalTheme } from '../themes/SeasonalContext'

export function BrandLogo({ to = '/' }: { to?: string }) {
  const { theme } = useSeasonalTheme()

  return (
    <Link
      to={to}
      className="group relative inline-flex shrink-0 items-center gap-2.5 rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-primary)] focus-visible:ring-offset-2"
    >
      <div className="relative flex h-11 w-11 shrink-0 items-center justify-center">
        <picture className="h-full w-full">
          <source srcSet="/logo-192.webp" type="image/webp" />
          <img
            src="/logo-192.png"
            alt="Logo Mochi Pet"
            width={44}
            height={44}
            decoding="async"
            className="h-full w-full scale-[1.35] object-contain"
          />
        </picture>
        {theme.logoAccessory !== 'none' && (
          <span
            aria-hidden="true"
            title={theme.label}
            className="absolute -top-0.5 -right-0.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-[var(--color-accent)] text-[9px] font-bold text-white shadow-sm ring-2 ring-white"
          >
            {theme.logoAccessory === 'new-year' ? '✿' : '❄'}
          </span>
        )}
      </div>
      <div className="flex flex-col leading-tight whitespace-nowrap">
        <span className="text-base font-bold tracking-tight text-[var(--color-ink)]">
          Mochi Pet
        </span>
        <span className="text-[11px] font-medium text-[var(--color-primary)]">
          {theme.label}
        </span>
      </div>
    </Link>
  )
}
