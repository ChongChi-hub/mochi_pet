import { useCallback, useRef, useState, type MouseEvent, type ReactNode } from 'react'

interface SparkBurst {
  id: number
  x: number
  y: number
}

interface ClickSparkProps {
  children: ReactNode
  sparkColor?: string
  className?: string
}

const SPARK_ANGLES = [0, 45, 90, 135, 180, 225, 270, 315]

/**
 * React Bits style ClickSpark: emits celebratory radial sparks at the click position.
 */
export function ClickSpark({
  children,
  sparkColor = '#B45309',
  className = '',
}: ClickSparkProps) {
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [bursts, setBursts] = useState<SparkBurst[]>([])
  const nextId = useRef(1)

  const handleClick = useCallback((e: MouseEvent<HTMLDivElement>) => {
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
    const rect = containerRef.current?.getBoundingClientRect()
    if (!rect) return
    const id = nextId.current++
    const x = e.clientX - rect.left
    const y = e.clientY - rect.top
    setBursts((prev) => [...prev.slice(-4), { id, x, y }])
    window.setTimeout(() => {
      setBursts((prev) => prev.filter((b) => b.id !== id))
    }, 520)
  }, [])

  return (
    <div ref={containerRef} onClick={handleClick} className={`relative ${className}`}>
      {children}
      {bursts.map((burst) => (
        <span
          key={burst.id}
          aria-hidden="true"
          className="pointer-events-none absolute z-40"
          style={{ left: burst.x, top: burst.y }}
        >
          {SPARK_ANGLES.map((deg) => (
            <span
              key={deg}
              className="rb-spark-ray absolute top-0 left-0 block h-2.5 w-0.5 rounded-full"
              style={{
                backgroundColor: sparkColor,
                transform: `rotate(${deg}deg)`,
              }}
            />
          ))}
        </span>
      ))}
    </div>
  )
}
