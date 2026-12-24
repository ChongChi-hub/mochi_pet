import type { UserRole } from '../types/auth'

const AUTH_ONLY_PATHS = new Set([
  '/login',
  '/register',
  '/forgot-password',
  '/reset-password',
])

const CUSTOMER_ONLY_PREFIXES = ['/pets', '/cart', '/checkout', '/orders', '/bookings']
const STAFF_CATALOG_PREFIXES = [
  '/admin/pos',
  '/admin/catalog',
  '/admin/inventory',
  '/admin/orders',
  '/admin/bookings',
]
const ADMIN_ONLY_PREFIXES = [
  '/admin/dashboard',
  '/admin/users',
  '/admin/services',
  '/admin/branches',
  '/admin/vouchers',
  '/admin/support',
  '/admin/reviews',
  '/admin/theme',
]

function matchesPrefix(pathname: string, prefix: string): boolean {
  return pathname === prefix || pathname.startsWith(`${prefix}/`)
}

export function getDefaultHomeForRole(role: UserRole): string {
  switch (role) {
    case 'SHIPPER':
      return '/shipper/orders'
    case 'GROOMER':
      return '/staff/bookings'
    case 'SALES':
      return '/admin/pos'
    default:
      return '/'
  }
}

/**
 * Checks whether a user role is authorized for a given frontend pathname,
 * mirroring the route guards in App.tsx.
 */
export function canRoleAccessPath(role: UserRole, pathname: string): boolean {
  const normalized = pathname.replace(/\/+$/, '') || '/'

  if (normalized === '/profile') {
    return true
  }

  if (role === 'SHIPPER') {
    return matchesPrefix(normalized, '/shipper/orders')
  }

  if (role === 'GROOMER') {
    return matchesPrefix(normalized, '/staff/bookings')
  }

  if (CUSTOMER_ONLY_PREFIXES.some((prefix) => matchesPrefix(normalized, prefix))) {
    return role === 'CUSTOMER'
  }

  if (ADMIN_ONLY_PREFIXES.some((prefix) => matchesPrefix(normalized, prefix))) {
    return role === 'ADMIN'
  }

  if (STAFF_CATALOG_PREFIXES.some((prefix) => matchesPrefix(normalized, prefix))) {
    return role === 'ADMIN' || role === 'SALES'
  }

  if (matchesPrefix(normalized, '/staff/bookings')) {
    return role === 'ADMIN'
  }

  if (matchesPrefix(normalized, '/shipper/orders')) {
    return role === 'ADMIN'
  }

  if (
    matchesPrefix(normalized, '/admin') ||
    matchesPrefix(normalized, '/staff') ||
    matchesPrefix(normalized, '/shipper')
  ) {
    return role === 'ADMIN'
  }

  if (role === 'SALES') {
    return false
  }

  return true
}

/**
 * Resolves the post-login destination route: routes staff to their operational workspace,
 * preserving `fromPath` only when it is an allowed route for the logged-in role.
 */
export function resolvePostLoginRoute(role: UserRole, fromPath?: string): string {
  const defaultRoute = getDefaultHomeForRole(role)
  if (!fromPath) {
    return defaultRoute
  }
  const normalized = fromPath.replace(/\/+$/, '') || '/'
  if (AUTH_ONLY_PATHS.has(normalized)) {
    return defaultRoute
  }
  return canRoleAccessPath(role, normalized) ? normalized : defaultRoute
}
