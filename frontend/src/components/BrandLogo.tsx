import { Link } from 'react-router-dom'
import { useSeasonalTheme } from '../themes/SeasonalContext'

export function BrandLogo() {
  const { theme } = useSeasonalTheme()

  return (
    <Link
      to="/"
      className="group relative inline-flex shrink-0 items-center gap-2.5 rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-primary)] focus-visible:ring-offset-2"
    >
      <div className="relative h-10 w-10 shrink-0 rounded-xl bg-[var(--color-surface)] p-1 ring-1 ring-[var(--color-ink)]/10">
        <img
          src="/logo.png"
          alt="Logo Mochi Pet"
          className="h-full w-full object-contain"
        />
        <span
          aria-hidden="true"
          title="Phiên bản Giáng Sinh"
          className="absolute -top-1.5 -right-1.5 inline-flex h-4 w-4 items-center justify-center rounded-full bg-[var(--color-accent)] text-[9px] font-bold text-white shadow-sm ring-2 ring-white"
        >
          ❄
        </span>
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
