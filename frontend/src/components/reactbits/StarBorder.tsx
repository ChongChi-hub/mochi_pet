import type { ReactNode } from 'react'

interface StarBorderProps {
  children: ReactNode
  className?: string
}

/**
 * React Bits style StarBorder: soft animated golden border shimmer around featured blocks.
 */
export function StarBorder({ children, className = '' }: StarBorderProps) {
  return (
    <div className={`rb-star-border relative rounded-3xl p-[1.5px] ${className}`}>
      <div className="relative z-10 h-full w-full rounded-[calc(1.5rem-1.5px)]">{children}</div>
    </div>
  )
}
