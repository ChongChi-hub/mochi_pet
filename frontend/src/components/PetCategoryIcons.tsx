import type { ComponentType } from 'react'

interface IconProps {
  className?: string
}

const DEFAULT_ICON_CLASS = 'h-12 w-12 text-[#6B2D16]'

/** Bone-shaped pet ID tag with keyring and paw emblem. */
export function PetTagIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <circle cx="32" cy="12" r="4.5" />
      <path d="M32 16.5V23" />
      <path d="M18.5 24.5a5.5 5.5 0 0 1 7.6 1.5h11.8a5.5 5.5 0 1 1 7.6 7.8 5.5 5.5 0 1 1-7.6 7.7H26.1a5.5 5.5 0 1 1-7.6-7.7 5.5 5.5 0 0 1 0-9.3Z" />
      <circle cx="24" cy="31" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="21" cy="33.5" r="1.2" fill="currentColor" stroke="none" />
      <circle cx="27" cy="33.5" r="1.2" fill="currentColor" stroke="none" />
      <path d="M22.2 36.2c0-1.2 3.6-1.2 3.6 0 0 .9-.8 1.5-1.8 1.5s-1.8-.6-1.8-1.5Z" fill="currentColor" stroke="none" />
      <path d="M32.5 32.5h8.5" />
      <path d="M32.5 36.5h6" />
    </svg>
  )
}

/** Pet t-shirt with paw print emblem. */
export function PetClothesIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M23 15c2.2 3.2 4.8 4.6 9 4.6s6.8-1.4 9-4.6l11 7-4.8 8.2-5.2-2.6V49H22V27.6l-5.2 2.6L12 22l11-7Z" />
      <path d="M22 43h20" />
      <circle cx="28.5" cy="30.5" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="32" cy="29" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="35.5" cy="30.5" r="1.4" fill="currentColor" stroke="none" />
      <path d="M29.2 35c0-1.7 5.6-1.7 5.6 0 0 1.4-1.3 2.2-2.8 2.2s-2.8-.8-2.8-2.2Z" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Pump shampoo bottle with paw print and soap bubbles. */
export function PetShampooIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M23 14h11" />
      <path d="M27.5 14v5" />
      <rect x="23" y="19" width="9" height="5" rx="1.5" />
      <rect x="17" y="24" width="21" height="26" rx="5" />
      <circle cx="24" cy="34.5" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="27.5" cy="33" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="31" cy="34.5" r="1.4" fill="currentColor" stroke="none" />
      <path d="M24.6 39c0-1.8 5.8-1.8 5.8 0 0 1.4-1.3 2.3-2.9 2.3s-2.9-.9-2.9-2.3Z" fill="currentColor" stroke="none" />
      <circle cx="46" cy="24" r="3.2" />
      <circle cx="49.5" cy="34" r="2.2" />
      <circle cx="44.5" cy="42" r="3.6" />
    </svg>
  )
}

/** Pet ball and cat scratching post with hanging toy. */
export function PetToysIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <circle cx="20" cy="40" r="8.5" />
      <path d="M14.2 34c2.8 2.8 2.8 9.2 0 12" />
      <path d="M25.8 34c-2.8 2.8-2.8 9.2 0 12" />
      <path d="M31 48.5h20" />
      <path d="M42 22v26.5" />
      <path d="M33 16.5h15a2.5 2.5 0 0 1 0 5H33a2.5 2.5 0 0 1 0-5Z" />
      <path d="M35.5 21.5v7" />
      <circle cx="35.5" cy="30.5" r="2.2" />
    </svg>
  )
}

/** Protection shield with flea/tick symbol. */
export function PetFleaTickIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M32 12 49 19v13c0 10.8-7.4 17.5-17 21-9.6-3.5-17-10.2-17-21V19l17-7Z" />
      <ellipse cx="32" cy="33" rx="6" ry="8" />
      <path d="M28.5 26.5 26 23" />
      <path d="M35.5 26.5 38 23" />
      <path d="M26 30h-4.5" />
      <path d="M38 30h4.5" />
      <path d="M26 34.5h-5" />
      <path d="M38 34.5h5" />
      <path d="M27 38.5l-4 3" />
      <path d="M37 38.5l4 3" />
      <path d="M32 25v16" />
    </svg>
  )
}

/** Cozy pet house with bone emblem above doorway. */
export function PetSuppliesIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M11 30 32 13l21 17" />
      <path d="M17 26v24h30V26" />
      <path d="M26 50V39a6 6 0 0 1 12 0v11" />
      <path d="M27.5 25a2 2 0 0 1 2.7.5h3.6a2 2 0 1 1 2.7 2.8 2 2 0 1 1-2.7 2.7h-3.6a2 2 0 1 1-2.7-2.7 2 2 0 0 1 0-3.3Z" />
    </svg>
  )
}

/** Dry kibble bag with cute dog face badge. */
export function DogKibbleIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <rect x="18" y="13" width="28" height="38" rx="4" />
      <path d="M18 19h28" />
      <circle cx="32" cy="35" r="9.5" />
      <path d="M22.5 32c-2.5 0-3.5 3.2-2 5.2" />
      <path d="M41.5 32c2.5 0 3.5 3.2 2 5.2" />
      <circle cx="28.8" cy="33.5" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="35.2" cy="33.5" r="1.1" fill="currentColor" stroke="none" />
      <path d="M30.5 37.5h3l-1.5 1.8-1.5-1.8Z" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Dry kibble bag with cute cat face badge. */
export function CatKibbleIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <rect x="18" y="13" width="28" height="38" rx="4" />
      <path d="M18 19h28" />
      <path d="M23.5 31 25 25l4.2 3.2a10 10 0 0 1 5.6 0L39 25l1.5 6a9.5 9.5 0 0 1-17 0Z" />
      <circle cx="29" cy="34" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="35" cy="34" r="1.1" fill="currentColor" stroke="none" />
      <path d="M30.8 37.2h2.4l-1.2 1.4-1.2-1.4Z" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Canned pate tin with fish emblem and pull-ring lid. */
export function PetPateIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <ellipse cx="32" cy="18" rx="16" ry="5" />
      <path d="M16 18v26c0 2.8 7.2 5 16 5s16-2.2 16-5V18" />
      <path d="M29 18h7" />
      <path d="M24 34c3.5-4 10-4 13.5 0 2-1.8 3.5-2.6 4.5-2.8v5.6c-1-.2-2.5-1-4.5-2.8-3.5 4-10 4-13.5 0Z" />
      <circle cx="28" cy="33.5" r="1" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Bone biscuit and paw treat coin. */
export function PetTreatsIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M17.5 34.5a4.5 4.5 0 0 1 6.2-1.4l9.5-9.5a4.5 4.5 0 1 1 6.2 6.2 4.5 4.5 0 1 1-6.2 6.2l-9.5 9.5a4.5 4.5 0 1 1-6.2-6.2 4.5 4.5 0 0 1 0-4.8Z" />
      <circle cx="43" cy="43" r="8.5" />
      <circle cx="40.2" cy="41.5" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="43" cy="40" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="45.8" cy="41.5" r="1.1" fill="currentColor" stroke="none" />
      <path d="M40.6 45.2c0-1.3 4.8-1.3 4.8 0 0 1.1-1.1 1.8-2.4 1.8s-2.4-.7-2.4-1.8Z" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Cat litter box with sand mound and scoop. */
export function PetLitterIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d="M13 33h38l-4 16H17l-4-16Z" />
      <path d="M11 33h42" />
      <path d="M18 33c2.5-4.5 7-6 11-5 3.5-3.5 9.5-3.5 13 1" />
      <path d="M39 29l4-8h7l-4 8" />
      <path d="M46.5 21l3-6" />
      <circle cx="25" cy="40" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="32" cy="42.5" r="1.1" fill="currentColor" stroke="none" />
      <circle cx="38" cy="39.5" r="1.1" fill="currentColor" stroke="none" />
    </svg>
  )
}

/** Pet collar with bell and leash loop. */
export function PetLeashIcon({ className = DEFAULT_ICON_CLASS }: IconProps) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.4"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <ellipse cx="27" cy="34" rx="13" ry="8.5" />
      <ellipse cx="27" cy="33" rx="7" ry="4" />
      <circle cx="27" cy="46.5" r="4" />
      <path d="M40 34c7 0 11-4 11-9.5S46.5 16 42.5 18c-3.2 1.6-2 6 1.5 7.5" />
    </svg>
  )
}

export interface PopularPetCategoryItem {
  slug: string
  label: string
  icon: ComponentType<IconProps>
}

export const POPULAR_PET_CATEGORIES: ReadonlyArray<PopularPetCategoryItem> = [
  { slug: 'the-ten', label: 'Thẻ Tên', icon: PetTagIcon },
  { slug: 'quan-ao', label: 'Quần Áo', icon: PetClothesIcon },
  { slug: 'sua-tam', label: 'Sữa Tắm', icon: PetShampooIcon },
  { slug: 'do-choi', label: 'Đồ Chơi', icon: PetToysIcon },
  { slug: 've-ran-giun', label: 'Ve rận & Giun', icon: PetFleaTickIcon },
  { slug: 'vat-dung', label: 'Vật Dụng', icon: PetSuppliesIcon },
  { slug: 'hat-cho-cho', label: 'Hạt cho Chó', icon: DogKibbleIcon },
  { slug: 'hat-cho-meo', label: 'Hạt cho Mèo', icon: CatKibbleIcon },
  { slug: 'pate', label: 'Pate', icon: PetPateIcon },
  { slug: 'banh-thuong', label: 'Bánh Thưởng', icon: PetTreatsIcon },
  { slug: 'cat-ve-sinh', label: 'Cát Vệ Sinh', icon: PetLitterIcon },
  { slug: 'day-dat', label: 'Dây Dắt', icon: PetLeashIcon },
]
