import { useEffect, useRef, useState } from 'react'

interface CountUpProps {
  to: number
  from?: number
  durationMs?: number
  suffix?: string
  className?: string
}

/**
 * React Bits style CountUp: smoothly animates numeric stats when scrolled into view.
 */
export function CountUp({
  to,
  from = 0,
  durationMs = 900,
  suffix = '',
  className = '',
}: CountUpProps) {
  const ref = useRef<HTMLSpanElement | null>(null)
  const [value, setValue] = useState(to)
  const hasAnimated = useRef(false)

  useEffect(() => {
    const el = ref.current
    if (!el || hasAnimated.current) return
    if (
      typeof window === 'undefined' ||
      typeof IntersectionObserver === 'undefined' ||
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    ) {
      setValue(to)
      hasAnimated.current = true
      return
    }

    const runCount = () => {
      if (hasAnimated.current) return
      hasAnimated.current = true
      const start = performance.now()
      const step = (now: number) => {
        const progress = Math.min(1, (now - start) / durationMs)
        const eased = 1 - Math.pow(1 - progress, 3)
        setValue(Math.round(from + (to - from) * eased))
        if (progress < 1) {
          window.requestAnimationFrame(step)
        }
      }
      setValue(from)
      window.requestAnimationFrame(step)
    }

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((e) => e.isIntersecting)) {
          runCount()
          observer.disconnect()
        }
      },
      { threshold: 0.2 },
    )
    observer.observe(el)
    return () => observer.disconnect()
  }, [from, to, durationMs])

  return (
    <span ref={ref} className={className}>
      {value}
      {suffix}
    </span>
  )
}
