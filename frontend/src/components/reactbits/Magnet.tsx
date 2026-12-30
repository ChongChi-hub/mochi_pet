import { useRef, useState, type MouseEvent, type ReactNode } from 'react'

interface MagnetProps {
  children: ReactNode
  strength?: number
  className?: string
}

/**
 * React Bits style Magnet: gently pulls interactive elements toward the pointer.
 */
export function Magnet({ children, strength = 0.25, className = '' }: MagnetProps) {
  const ref = useRef<HTMLDivElement | null>(null)
  const [offset, setOffset] = useState({ x: 0, y: 0 })

  const handleMouseMove = (e: MouseEvent<HTMLDivElement>) => {
    const el = ref.current
    if (!el) return
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
    const rect = el.getBoundingClientRect()
    const dx = (e.clientX - (rect.left + rect.width / 2)) * strength
    const dy = (e.clientY - (rect.top + rect.height / 2)) * strength
    setOffset({ x: dx, y: dy })
  }

  const handleMouseLeave = () => setOffset({ x: 0, y: 0 })

  return (
    <div
      ref={ref}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className={`inline-block transition-transform duration-200 ease-out motion-reduce:transform-none ${className}`}
      style={{ transform: `translate3d(${offset.x.toFixed(1)}px, ${offset.y.toFixed(1)}px, 0)` }}
    >
      {children}
    </div>
  )
}
