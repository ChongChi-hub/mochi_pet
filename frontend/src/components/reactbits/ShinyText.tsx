import type { ReactNode } from 'react'

interface ShinyTextProps {
  children: ReactNode
  className?: string
}

/**
 * React Bits style ShinyText: diagonal light sheen across badges & highlights.
 */
export function ShinyText({ children, className = '' }: ShinyTextProps) {
  return (
    <span className={`rb-shiny-text inline-flex items-center gap-1.5 ${className}`}>
      {children}
    </span>
  )
}
