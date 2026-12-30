import { useRef, useState, type MouseEvent, type ReactNode } from 'react'

interface TiltedCardProps {
  children: ReactNode
  className?: string
  maxTiltDeg?: number
  scaleOnHover?: number
}

/**
 * React Bits style TiltedCard: smooth 3D perspective tilt with subtle sheen on hover.
 */
export function TiltedCard({
  children,
  className = '',
  maxTiltDeg = 6,
  scaleOnHover = 1.015,
}: TiltedCardProps) {
  const cardRef = useRef<HTMLDivElement | null>(null)
  const [transform, setTransform] = useState('perspective(900px) rotateX(0deg) rotateY(0deg) scale3d(1,1,1)')

  const handleMouseMove = (e: MouseEvent<HTMLDivElement>) => {
    const el = cardRef.current
    if (!el) return
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
    const rect = el.getBoundingClientRect()
    const px = (e.clientX - rect.left) / rect.width - 0.5
    const py = (e.clientY - rect.top) / rect.height - 0.5
    const rotateY = px * maxTiltDeg * 2
    const rotateX = -py * maxTiltDeg * 2
    setTransform(
      `perspective(900px) rotateX(${rotateX.toFixed(2)}deg) rotateY(${rotateY.toFixed(2)}deg) scale3d(${scaleOnHover},${scaleOnHover},1)`,
    )
  }

  const handleMouseLeave = () => {
    setTransform('perspective(900px) rotateX(0deg) rotateY(0deg) scale3d(1,1,1)')
  }

  return (
    <div
      ref={cardRef}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className={`transition-transform duration-200 ease-out will-change-transform motion-reduce:transform-none ${className}`}
      style={{ transform }}
    >
      {children}
    </div>
  )
}
