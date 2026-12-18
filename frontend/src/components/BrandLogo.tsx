import { Link } from 'react-router-dom'
import { useSeasonalTheme } from '../themes/SeasonalContext'

export function BrandLogo() {
  const { theme } = useSeasonalTheme()

  return (
    <Link
      to="/"
      className="group relative inline-flex items-center gap-3 rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-primary)] focus-visible:ring-offset-2"
    >
      <div className="relative h-11 w-11 shrink-0 rounded-xl bg-[var(--color-surface)] p-1 ring-1 ring-[var(--color-ink)]/10">
        <img
          src="/logo.png"
          alt="Logo PetCare Hub"
          className="h-full w-full object-contain"
        />
        <span
          aria-hidden="true"
          title="Phiên bản Giáng Sinh"
          className="absolute -top-2 -right-2 inline-flex h-5 w-5 items-center justify-center rounded-full bg-[var(--color-accent)] text-[10px] font-bold text-white shadow-sm ring-2 ring-white"
        >
          ❄
        </span>
      </div>
      <div className="flex flex-col leading-tight">
        <span className="text-base font-bold tracking-tight text-[var(--color-ink)]">
          PetCare Hub
        </span>
        <span className="text-xs font-medium text-[var(--color-primary)]">
          {theme.label}
        </span>
      </div>
    </Link>
  )
}
