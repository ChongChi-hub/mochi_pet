import type { ReactNode } from 'react'

interface GlareHoverProps {
  children: ReactNode
  className?: string
}

/**
 * React Bits style GlareHover: diagonal glossy sheen sweeping across a card on hover.
 */
export function GlareHover({ children, className = '' }: GlareHoverProps) {
  return (
    <div className={`rb-glare-wrap group relative overflow-hidden ${className}`}>
      {children}
      <span
        aria-hidden="true"
        className="rb-glare-sheen pointer-events-none absolute inset-0 z-20"
      />
    </div>
  )
}
