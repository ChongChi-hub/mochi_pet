export type MochiMascotPose =
  | 'bone'
  | 'sleep'
  | 'heart'
  | 'eat'
  | 'ball'
  | 'bath'
  | 'peek'
  | 'standing'

interface MochiMascotProps {
  variant?: MochiMascotPose
  className?: string
  alt?: string
}

const MASCOT_IMAGE_MAP: Record<MochiMascotPose, string> = {
  bone: '/images/mascot/mascot-bone.webp',
  sleep: '/images/mascot/mascot-sleep.webp',
  heart: '/images/mascot/mascot-heart.webp',
  eat: '/images/mascot/mascot-eat.webp',
  ball: '/images/mascot/mascot-ball.webp',
  bath: '/images/mascot/mascot-bath.webp',
  standing: '/images/mascot/mascot-bone.webp',
  peek: '/images/mascot/mascot-sleep.webp',
}

/**
 * Custom Bull Terrier mascot for Mochi Pet Shop with 6 illustrated poses.
 */
export function MochiMascot({
  variant = 'bone',
  className = '',
  alt = '',
}: MochiMascotProps) {
  const src = MASCOT_IMAGE_MAP[variant] ?? MASCOT_IMAGE_MAP.bone
  return (
    <img
      src={src}
      alt={alt}
      aria-hidden={alt === '' ? true : undefined}
      loading="lazy"
      decoding="async"
      className={`object-contain select-none ${className}`}
    />
  )
}
