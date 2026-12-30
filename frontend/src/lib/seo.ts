import { useEffect } from 'react'
import type { BranchResponse } from '../types/branch'
import type { ServiceSummary } from '../types/booking'
import type { ProductDetailResponse } from '../types/catalog'

export interface DocumentMetaOptions {
  title: string
  description: string
  robots?: string
  canonicalPath?: string
  jsonLd?: Record<string, unknown> | Array<Record<string, unknown>> | null
}

function upsertMetaTag(attrName: 'name' | 'property', attrValue: string, content: string) {
  let el = document.head.querySelector<HTMLMetaElement>(`meta[${attrName}="${attrValue}"]`)
  if (!el) {
    el = document.createElement('meta')
    el.setAttribute(attrName, attrValue)
    document.head.appendChild(el)
  }
  el.setAttribute('content', content)
}

function upsertCanonical(href: string) {
  let link = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]')
  if (!link) {
    link = document.createElement('link')
    link.setAttribute('rel', 'canonical')
    document.head.appendChild(link)
  }
  link.setAttribute('href', href)
}

/**
 * Synchronizes document title, SEO meta tags, canonical link, and Schema.org JSON-LD per route.
 */
export function useDocumentMeta({
  title,
  description,
  robots = 'index, follow',
  canonicalPath,
  jsonLd,
}: DocumentMetaOptions) {
  const serializedJsonLd = jsonLd ? JSON.stringify(jsonLd) : ''

  useEffect(() => {
    document.title = title
    upsertMetaTag('name', 'description', description)
    upsertMetaTag('name', 'robots', robots)
    upsertMetaTag('property', 'og:title', title)
    upsertMetaTag('property', 'og:description', description)

    if (canonicalPath && typeof window !== 'undefined' && window.location?.origin) {
      upsertCanonical(`${window.location.origin}${canonicalPath}`)
    }

    const scriptId = 'mochi-route-jsonld'
    const existingScript = document.getElementById(scriptId)
    if (serializedJsonLd) {
      const scriptEl =
        existingScript instanceof HTMLScriptElement
          ? existingScript
          : document.createElement('script')
      scriptEl.id = scriptId
      scriptEl.type = 'application/ld+json'
      scriptEl.textContent = serializedJsonLd
      if (!existingScript) {
        document.head.appendChild(scriptEl)
      }
    } else if (existingScript) {
      existingScript.remove()
    }

    return () => {
      const stale = document.getElementById(scriptId)
      if (stale) {
        stale.remove()
      }
    }
  }, [title, description, robots, canonicalPath, serializedJsonLd])
}

const PRIVATE_ROUTE_META: Array<{
  match: (pathname: string) => boolean
  title: string
  description: string
}> = [
  { match: (p) => p === '/profile', title: 'Hồ sơ cá nhân — Mochi Pet', description: 'Quản lý thông tin tài khoản, hạng thành viên và sổ địa chỉ.' },
  { match: (p) => p === '/pets', title: 'Thú cưng của tôi — Mochi Pet', description: 'Quản lý hồ sơ thú cưng, cân nặng và thành phần dị ứng.' },
  { match: (p) => p.startsWith('/pets/'), title: 'Chi tiết thú cưng — Mochi Pet', description: 'Lịch sử tiêm phòng, tẩy giun và nhắc lịch tự động.' },
  { match: (p) => p === '/cart', title: 'Giỏ hàng — Mochi Pet', description: 'Xem lại sản phẩm trong giỏ hàng và ước tính phí giao hàng.' },
  { match: (p) => p === '/checkout', title: 'Thanh toán đơn hàng — Mochi Pet', description: 'Xác nhận địa chỉ giao hàng trên bản đồ, áp dụng mã giảm giá và thanh toán.' },
  { match: (p) => p === '/orders', title: 'Đơn hàng của tôi — Mochi Pet', description: 'Theo dõi trạng thái đơn hàng và hoàn tiền tại Mochi Pet.' },
  { match: (p) => p.startsWith('/orders/'), title: 'Chi tiết đơn hàng — Mochi Pet', description: 'Xem lộ trình giao hàng Shipper trực tiếp và thông tin hoàn tiền.' },
  { match: (p) => p === '/bookings/new', title: 'Đặt lịch Spa & Chăm sóc — Mochi Pet', description: 'Chọn dịch vụ Spa, thú cưng, chuyên viên Groomer và thanh toán cọc 30%.' },
  { match: (p) => p === '/bookings', title: 'Lịch đặt Spa — Mochi Pet', description: 'Danh sách lịch hẹn Spa, Grooming và Hotel của thú cưng.' },
  { match: (p) => p.startsWith('/bookings/'), title: 'Chi tiết lịch Spa — Mochi Pet', description: 'Theo dõi tiến trình Spa 5 bước trực tiếp và đổi/hủy lịch.' },
  { match: (p) => p === '/admin/dashboard', title: 'Dashboard Quản trị — Mochi Pet', description: 'Thống kê doanh thu, hiệu suất Groomer và cảnh báo tồn kho.' },
  { match: (p) => p === '/admin/users', title: 'Quản trị người dùng — Mochi Pet', description: 'Quản lý tài khoản khách hàng và nhân sự Mochi Pet.' },
  { match: (p) => p === '/admin/services', title: 'Dịch vụ & Ca Groomer — Mochi Pet', description: 'Cấu hình gói Spa, bảng giá theo cân nặng và ca làm việc Groomer.' },
  { match: (p) => p === '/admin/branches', title: 'Chi nhánh & Cơ sở — Mochi Pet', description: 'Quản lý cơ sở chính, chi nhánh và tọa độ bản đồ.' },
  { match: (p) => p === '/admin/vouchers', title: 'Phiếu giảm giá — Mochi Pet', description: 'Tạo và quản lý mã giảm giá đơn hàng và phí vận chuyển.' },
  { match: (p) => p === '/admin/support', title: 'CSKH & Phản ánh — Mochi Pet', description: 'Tiếp nhận và phản hồi yêu cầu hỗ trợ từ khách hàng.' },
  { match: (p) => p === '/admin/reviews', title: 'Đánh giá sản phẩm — Mochi Pet', description: 'Theo dõi và phản hồi đánh giá sao của khách hàng.' },
  { match: (p) => p === '/admin/theme', title: 'Giao diện & Chủ đề — Mochi Pet', description: 'Chuyển đổi chủ đề theo mùa cho toàn bộ cửa hàng.' },
  { match: (p) => p === '/admin/pos', title: 'Bán hàng tại quầy (POS) — Mochi Pet', description: 'Tạo đơn bán tại quầy, tích điểm thành viên và thu tiền.' },
  { match: (p) => p === '/admin/catalog', title: 'Quản lý sản phẩm — Mochi Pet', description: 'Quản lý danh mục, thương hiệu, biến thể SKU và hình ảnh.' },
  { match: (p) => p === '/admin/inventory', title: 'Quản lý tồn kho — Mochi Pet', description: 'Nhập kho, điều chỉnh tồn kho và xem nhật ký xuất nhập.' },
  { match: (p) => p === '/admin/orders', title: 'Quản lý đơn hàng — Mochi Pet', description: 'Xử lý đơn hàng, chuẩn bị hàng và xác nhận hoàn tiền VietQR.' },
  { match: (p) => p === '/admin/bookings', title: 'Quản lý lịch đặt Spa — Mochi Pet', description: 'Theo dõi lịch Spa, thu tiền 70% tại quầy và hoàn cọc.' },
  { match: (p) => p === '/staff/bookings', title: 'Lịch Groomer — Mochi Pet', description: 'Quản lý ca chăm sóc và cập nhật tiến trình Spa 5 bước.' },
  { match: (p) => p === '/shipper/orders', title: 'Đơn giao hàng (Shipper) — Mochi Pet', description: 'Nhận đơn giao hàng, dẫn đường bản đồ và chia sẻ GPS trực tiếp.' },
]

/**
 * Applies noindex meta tags and descriptive titles for authenticated routes.
 */
export function applyPrivateRouteMeta(pathname: string) {
  const matched = PRIVATE_ROUTE_META.find((entry) => entry.match(pathname))
  if (!matched) {
    return
  }
  document.title = matched.title
  upsertMetaTag('name', 'description', matched.description)
  upsertMetaTag('name', 'robots', 'index, follow')
  upsertMetaTag('property', 'og:title', matched.title)
  upsertMetaTag('property', 'og:description', matched.description)
  if (typeof window !== 'undefined' && window.location?.origin) {
    upsertCanonical(`${window.location.origin}${pathname}`)
  }
}

export function buildHomeJsonLd(branches: BranchResponse[]) {
  const hq = branches.find((b) => b.isHeadquarters) ?? branches[0]
  return [
    {
      '@context': 'https://schema.org',
      '@type': 'PetStore',
      name: 'Mochi Pet',
      description:
        'Cửa hàng dinh dưỡng thú cưng chọn lọc theo thành phần dị ứng, dịch vụ Spa – Grooming theo dõi 5 bước và giao hàng trực tiếp theo bản đồ.',
      openingHours: 'Mo-Su 09:00-20:00',
      email: 'mochipet.support@gmail.com',
      ...(hq
        ? {
            telephone: hq.phone,
            address: {
              '@type': 'PostalAddress',
              streetAddress: hq.address,
              addressCountry: 'VN',
            },
          }
        : {}),
      ...(branches.length > 1
        ? {
            department: branches.map((b) => ({
              '@type': 'PetStore',
              name: b.name,
              telephone: b.phone,
              address: {
                '@type': 'PostalAddress',
                streetAddress: b.address,
                addressCountry: 'VN',
              },
            })),
          }
        : {}),
    },
    {
      '@context': 'https://schema.org',
      '@type': 'FAQPage',
      mainEntity: [
        {
          '@type': 'Question',
          name: 'Mochi Pet có hỗ trợ lọc sản phẩm theo dị ứng thú cưng không?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'Có. Mỗi sản phẩm công khai rõ thẻ dị ứng (thịt gà, thịt bò, cá, hải sản, sữa, ngũ cốc, đậu nành, trứng) và tự động loại trừ theo hồ sơ thú cưng của bạn.',
          },
        },
        {
          '@type': 'Question',
          name: 'Đặt lịch Spa tại Mochi Pet cần đặt cọc bao nhiêu?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'Khách hàng đặt cọc trước 30% qua PayOS (VietQR) để giữ khung giờ với Groomer và thanh toán 70% còn lại tại quầy sau khi hoàn tất dịch vụ.',
          },
        },
        {
          '@type': 'Question',
          name: 'Hạng thành viên Mochi Pet được tính ưu đãi như thế nào?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'Tích luỹ chi tiêu trọn đời không tụt hạng qua 5 bậc: Đồng (0%), Bạc (2%), Vàng (4%), Bạch Kim (6%) và Kim Cương (10%), cộng dồn cùng mã giảm giá.',
          },
        },
      ],
    },
  ]
}

export function buildProductJsonLd(
  product: ProductDetailResponse,
  averageRating: number,
  reviewCount: number,
) {
  const prices = product.variants.map((v) => v.price).filter((p) => Number.isFinite(p))
  const lowPrice = prices.length > 0 ? Math.min(...prices) : 0
  const highPrice = prices.length > 0 ? Math.max(...prices) : lowPrice
  const inStock = product.variants.some((v) => v.stockQty > 0)

  return {
    '@context': 'https://schema.org',
    '@type': 'Product',
    name: product.name,
    description: product.description ?? `${product.name} chính hãng tại Mochi Pet`,
    ...(product.brandName ? { brand: { '@type': 'Brand', name: product.brandName } } : {}),
    ...(product.images.length > 0 ? { image: product.images.map((img) => img.url) } : {}),
    category: product.categoryName,
    offers: {
      '@type': 'AggregateOffer',
      priceCurrency: 'VND',
      lowPrice,
      highPrice,
      offerCount: product.variants.length,
      availability: inStock
        ? 'https://schema.org/InStock'
        : 'https://schema.org/OutOfStock',
    },
    ...(reviewCount > 0
      ? {
          aggregateRating: {
            '@type': 'AggregateRating',
            ratingValue: Number(averageRating.toFixed(1)),
            reviewCount,
            bestRating: 5,
            worstRating: 1,
          },
        }
      : {}),
  }
}

export function buildServicesJsonLd(services: ServiceSummary[]) {
  return {
    '@context': 'https://schema.org',
    '@type': 'Service',
    serviceType: 'Dịch vụ Spa, Grooming và Lưu trú thú cưng',
    provider: {
      '@type': 'PetStore',
      name: 'Mochi Pet',
    },
    hasOfferCatalog: {
      '@type': 'OfferCatalog',
      name: 'Bảng giá dịch vụ Spa & Chăm sóc Mochi Pet',
      itemListElement: services.map((svc) => ({
        '@type': 'Offer',
        itemOffered: {
          '@type': 'Service',
          name: svc.name,
          description: svc.description ?? undefined,
        },
        ...(svc.minPrice != null
          ? {
              priceSpecification: {
                '@type': 'PriceSpecification',
                priceCurrency: 'VND',
                minPrice: svc.minPrice,
                maxPrice: svc.maxPrice ?? svc.minPrice,
              },
            }
          : {}),
      })),
    },
  }
}
