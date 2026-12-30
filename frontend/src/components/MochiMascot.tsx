interface MochiMascotProps {
  variant?: 'peek' | 'standing'
  className?: string
}

/**
 * Custom Bull Terrier mascot for Mochi Pet Shop.
 * Designed as crisp inline SVG so it stays razor-sharp at any DPI with zero network overhead.
 */
export function MochiMascot({ variant = 'standing', className = '' }: MochiMascotProps) {
  if (variant === 'peek') {
    return (
      <svg
        viewBox="0 0 120 74"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className={className}
      >
        {/* Upright triangular Bull Terrier ears */}
        <path
          d="M34 32 30 9l15 14"
          fill="#FFFDF9"
          stroke="#4A2511"
          strokeWidth="3.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M35 26 33 14l9 9"
          fill="#F9D5C5"
        />
        <path
          d="M84 32 88 9 73 23"
          fill="#FFFDF9"
          stroke="#4A2511"
          strokeWidth="3.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M83 26 85 14l-9 9"
          fill="#F9D5C5"
        />

        {/* Signature egg-shaped Bull Terrier head */}
        <path
          d="M28 45c0-17 14-27 32-27s32 10 32 27c0 12-10 21-32 21S28 57 28 45Z"
          fill="#FFFDF9"
          stroke="#4A2511"
          strokeWidth="3.2"
        />

        {/* Signature warm cocoa eye patch */}
        <ellipse
          cx="45"
          cy="41"
          rx="11"
          ry="12.5"
          transform="rotate(-10 45 41)"
          fill="#7C3A1D"
          opacity="0.92"
        />

        {/* Expressive eyes */}
        <circle cx="45.5" cy="41.5" r="3.4" fill="#FFFDF9" />
        <circle cx="46.5" cy="41.5" r="1.8" fill="#12303A" />
        <circle cx="74" cy="41.5" r="3.6" fill="#12303A" />
        <circle cx="75.2" cy="40.2" r="1.2" fill="#FFFFFF" />

        {/* Cute Bull Terrier nose & smile */}
        <ellipse cx="61" cy="51.5" rx="6.5" ry="4.5" fill="#4A2511" />
        <ellipse cx="59.5" cy="50" rx="2" ry="1.1" fill="#FFFFFF" opacity="0.45" />
        <path
          d="M55 58c2.2 2.4 9.8 2.4 12 0"
          stroke="#4A2511"
          strokeWidth="2.6"
          strokeLinecap="round"
        />

        {/* Cute peeking front paws */}
        <ellipse cx="36" cy="66" rx="9" ry="6" fill="#FFFDF9" stroke="#4A2511" strokeWidth="3" />
        <ellipse cx="84" cy="66" rx="9" ry="6" fill="#FFFDF9" stroke="#4A2511" strokeWidth="3" />
        <path d="M33 65v3M39 65v3M81 65v3M87 65v3" stroke="#4A2511" strokeWidth="2" strokeLinecap="round" />
      </svg>
    )
  }

  return (
    <svg
      viewBox="0 0 140 160"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
      className={className}
    >
      {/* Wagging tail */}
      <path
        d="M96 122c14-2 22-11 24-21"
        stroke="#4A2511"
        strokeWidth="6"
        strokeLinecap="round"
      />
      <path
        d="M96 122c14-2 22-11 24-21"
        stroke="#FFFDF9"
        strokeWidth="2.5"
        strokeLinecap="round"
      />

      {/* Body & warm cocoa-honey Mochi Pet outfit */}
      <path
        d="M40 88c0-10 13-16 30-16s30 6 30 16l5 36c0 8-12 13-35 13s-35-5-35-13l5-36Z"
        fill="#7C3A1D"
        stroke="#4A2511"
        strokeWidth="3.2"
        strokeLinejoin="round"
      />
      {/* Cute honey-amber collar trim */}
      <path
        d="M44 82c8 7 44 7 52 0"
        stroke="#F59E0B"
        strokeWidth="5"
        strokeLinecap="round"
      />
      {/* Golden bone tag */}
      <path
        d="M62 92a3.2 3.2 0 0 1 4.4.8h6.8a3.2 3.2 0 1 1 4.4 4.5 3.2 3.2 0 1 1-4.4 4.4h-6.8a3.2 3.2 0 1 1-4.4-4.4 3.2 3.2 0 0 1 0-5.3Z"
        fill="#FFC857"
        stroke="#4A2511"
        strokeWidth="2.4"
      />

      {/* Feet */}
      <ellipse cx="52" cy="142" rx="11" ry="6.5" fill="#FFFDF9" stroke="#4A2511" strokeWidth="3" />
      <ellipse cx="88" cy="142" rx="11" ry="6.5" fill="#FFFDF9" stroke="#4A2511" strokeWidth="3" />

      {/* Ears */}
      <path
        d="M42 36 37 11l17 15"
        fill="#FFFDF9"
        stroke="#4A2511"
        strokeWidth="3.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M43 30 40 16l10 9" fill="#F9D5C5" />
      <path
        d="M98 36 103 11 86 26"
        fill="#FFFDF9"
        stroke="#4A2511"
        strokeWidth="3.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M97 30 100 16l-10 9" fill="#F9D5C5" />

      {/* Egg-shaped Bull Terrier Head */}
      <path
        d="M34 52c0-20 15-31 36-31s36 11 36 31c0 17-13 28-36 28S34 69 34 52Z"
        fill="#FFFDF9"
        stroke="#4A2511"
        strokeWidth="3.2"
      />

      {/* Signature eye patch */}
      <ellipse
        cx="53"
        cy="47"
        rx="12"
        ry="14"
        transform="rotate(-10 53 47)"
        fill="#7C3A1D"
        opacity="0.92"
      />

      {/* Eyes */}
      <circle cx="53.5" cy="47.5" r="3.6" fill="#FFFDF9" />
      <circle cx="54.5" cy="47.5" r="1.9" fill="#12303A" />
      <circle cx="85" cy="47.5" r="3.8" fill="#12303A" />
      <circle cx="86.2" cy="46.2" r="1.3" fill="#FFFFFF" />

      {/* Nose & friendly smile */}
      <ellipse cx="70" cy="60" rx="7" ry="4.8" fill="#4A2511" />
      <ellipse cx="68.5" cy="58.5" rx="2.2" ry="1.2" fill="#FFFFFF" opacity="0.45" />
      <path
        d="M63 67.5c2.6 2.8 11.4 2.8 14 0"
        stroke="#4A2511"
        strokeWidth="2.8"
        strokeLinecap="round"
      />

      {/* Paws folded happily */}
      <ellipse cx="56" cy="112" rx="9" ry="6.5" fill="#FFFDF9" stroke="#4A2511" strokeWidth="2.8" />
      <ellipse cx="84" cy="112" rx="9" ry="6.5" fill="#FFFDF9" stroke="#4A2511" strokeWidth="2.8" />
    </svg>
  )
}
