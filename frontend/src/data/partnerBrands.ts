export type BrandCategoryGroup = 'ALL' | 'FOOD' | 'CARE' | 'TOYS' | 'ACCESSORIES'

export interface PartnerBrand {
  slug: string
  name: string
  categoryGroup: Exclude<BrandCategoryGroup, 'ALL'>
  categoryLabel: string
  targetCategorySlug: string
  logoUrl: string
  query: string
}

export const BRAND_CATEGORY_TABS: ReadonlyArray<{
  key: BrandCategoryGroup
  label: string
}> = [
  { key: 'ALL', label: 'Tất cả (18)' },
  { key: 'FOOD', label: 'Hạt, Pate & Bánh thưởng' },
  { key: 'CARE', label: 'Sữa tắm, Ve rận & Cát' },
  { key: 'TOYS', label: 'Đồ chơi' },
  { key: 'ACCESSORIES', label: 'Vật dụng, Dây dắt & Thời trang' },
]

export const PARTNER_BRANDS: ReadonlyArray<PartnerBrand> = [
  {
    slug: 'royal-canin',
    name: 'Royal Canin',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt cho Chó & Mèo',
    targetCategorySlug: 'hat-cho-cho',
    logoUrl: '/images/brands/royal-canin.svg',
    query: 'Royal Canin',
  },
  {
    slug: 'smartheart',
    name: 'SmartHeart',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt & Pate cho Chó',
    targetCategorySlug: 'hat-cho-cho',
    logoUrl: '/images/brands/smartheart.svg',
    query: 'SmartHeart',
  },
  {
    slug: 'whiskas',
    name: 'Whiskas',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt & Pate cho Mèo',
    targetCategorySlug: 'hat-cho-meo',
    logoUrl: '/images/brands/whiskas.svg',
    query: 'Whiskas',
  },
  {
    slug: 'me-o',
    name: 'Me-O',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt & Súp cho Mèo',
    targetCategorySlug: 'hat-cho-meo',
    logoUrl: '/images/brands/me-o.svg',
    query: 'Me-O',
  },
  {
    slug: 'zenith',
    name: 'Zenith',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt mềm cho Chó',
    targetCategorySlug: 'hat-cho-cho',
    logoUrl: '/images/brands/zenith.svg',
    query: 'Zenith',
  },
  {
    slug: 'orijen',
    name: 'Orijen',
    categoryGroup: 'FOOD',
    categoryLabel: 'Hạt cao cấp',
    targetCategorySlug: 'hat-cho-meo',
    logoUrl: '/images/brands/orijen.svg',
    query: 'Orijen',
  },
  {
    slug: 'ciao',
    name: 'Ciao',
    categoryGroup: 'FOOD',
    categoryLabel: 'Pate & Súp thưởng',
    targetCategorySlug: 'pate',
    logoUrl: '/images/brands/ciao.svg',
    query: 'Ciao',
  },
  {
    slug: 'wanpy',
    name: 'Wanpy',
    categoryGroup: 'FOOD',
    categoryLabel: 'Bánh thưởng',
    targetCategorySlug: 'banh-thuong',
    logoUrl: '/images/brands/wanpy.svg',
    query: 'Wanpy',
  },
  {
    slug: 'sos-pet',
    name: 'SOS Pet',
    categoryGroup: 'CARE',
    categoryLabel: 'Sữa Tắm',
    targetCategorySlug: 'sua-tam',
    logoUrl: '/images/brands/sos-pet.svg',
    query: 'SOS',
  },
  {
    slug: 'tropiclean',
    name: 'TropiClean',
    categoryGroup: 'CARE',
    categoryLabel: 'Sữa Tắm thảo mộc',
    targetCategorySlug: 'sua-tam',
    logoUrl: '/images/brands/tropiclean.svg',
    query: 'TropiClean',
  },
  {
    slug: 'frontline',
    name: 'Frontline',
    categoryGroup: 'CARE',
    categoryLabel: 'Ve rận & Giun',
    targetCategorySlug: 've-ran-giun',
    logoUrl: '/images/brands/frontline.svg',
    query: 'Frontline',
  },
  {
    slug: 'nexgard',
    name: 'NexGard',
    categoryGroup: 'CARE',
    categoryLabel: 'Ve rận & Giun',
    targetCategorySlug: 've-ran-giun',
    logoUrl: '/images/brands/nexgard.svg',
    query: 'NexGard',
  },
  {
    slug: 'catsan',
    name: 'Catsan',
    categoryGroup: 'CARE',
    categoryLabel: 'Cát Vệ Sinh',
    targetCategorySlug: 'cat-ve-sinh',
    logoUrl: '/images/brands/catsan.svg',
    query: 'Catsan',
  },
  {
    slug: 'kong',
    name: 'KONG',
    categoryGroup: 'TOYS',
    categoryLabel: 'Đồ Chơi siêu bền',
    targetCategorySlug: 'do-choi',
    logoUrl: '/images/brands/kong.svg',
    query: 'KONG',
  },
  {
    slug: 'gigwi',
    name: 'GiGwi',
    categoryGroup: 'TOYS',
    categoryLabel: 'Đồ Chơi tương tác',
    targetCategorySlug: 'do-choi',
    logoUrl: '/images/brands/gigwi.svg',
    query: 'GiGwi',
  },
  {
    slug: 'petkit',
    name: 'PETKIT',
    categoryGroup: 'ACCESSORIES',
    categoryLabel: 'Vật Dụng thông minh',
    targetCategorySlug: 'vat-dung',
    logoUrl: '/images/brands/petkit.svg',
    query: 'PETKIT',
  },
  {
    slug: 'flexi',
    name: 'Flexi',
    categoryGroup: 'ACCESSORIES',
    categoryLabel: 'Dây Dắt tự thu',
    targetCategorySlug: 'day-dat',
    logoUrl: '/images/brands/flexi.svg',
    query: 'Flexi',
  },
  {
    slug: 'mochi-studio',
    name: 'Mochi Studio',
    categoryGroup: 'ACCESSORIES',
    categoryLabel: 'Thẻ Tên & Quần Áo',
    targetCategorySlug: 'the-ten',
    logoUrl: '/images/brands/mochi-studio.svg',
    query: 'Mochi',
  },
]
