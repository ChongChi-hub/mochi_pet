import { useEffect, useState } from 'react'

interface BlurTextProps {
  text: string
  className?: string
  delayMs?: number
}

/**
 * React Bits style BlurText: animates words from soft blur into crisp focus.
 * Starts visible enough for fast LCP and respects prefers-reduced-motion.
 */
export function BlurText({ text, className = '', delayMs = 35 }: BlurTextProps) {
  const [mounted, setMounted] = useState(false)

  useEffect(() => {
    const id = window.requestAnimationFrame(() => setMounted(true))
    return () => window.cancelAnimationFrame(id)
  }, [])

  const words = text.split(' ')

  return (
    <span className={className} aria-label={text}>
      {words.map((word, idx) => (
        <span
          key={`${word}-${idx}`}
          aria-hidden="true"
          className="inline-block transition-[filter,transform,opacity] duration-500 ease-out motion-reduce:transition-none"
          style={{
            transitionDelay: `${Math.min(idx * delayMs, 360)}ms`,
            filter: mounted ? 'blur(0px)' : 'blur(4px)',
            opacity: mounted ? 1 : 0.72,
            transform: mounted ? 'translateY(0px)' : 'translateY(6px)',
          }}
        >
          {word}
          {idx < words.length - 1 ? '\u00A0' : ''}
        </span>
      ))}
    </span>
  )
}
