import { describe, expect, it } from 'vitest'
import { canRoleAccessPath, resolvePostLoginRoute } from './routeAccess'

describe('routeAccess', () => {
  it('enforces role boundaries matching App.tsx routes', () => {
    expect(canRoleAccessPath('CUSTOMER', '/pets')).toBe(true)
    expect(canRoleAccessPath('CUSTOMER', '/bookings/new')).toBe(true)
    expect(canRoleAccessPath('CUSTOMER', '/admin/dashboard')).toBe(false)
    expect(canRoleAccessPath('CUSTOMER', '/admin/catalog')).toBe(false)
    expect(canRoleAccessPath('CUSTOMER', '/staff/bookings')).toBe(false)

    expect(canRoleAccessPath('SALES', '/admin/catalog')).toBe(true)
    expect(canRoleAccessPath('SALES', '/admin/inventory')).toBe(true)
    expect(canRoleAccessPath('SALES', '/admin/orders')).toBe(true)
    expect(canRoleAccessPath('SALES', '/admin/bookings')).toBe(true)
    expect(canRoleAccessPath('SALES', '/admin/dashboard')).toBe(false)
    expect(canRoleAccessPath('SALES', '/admin/users')).toBe(false)
    expect(canRoleAccessPath('SALES', '/admin/branches')).toBe(false)
    expect(canRoleAccessPath('SALES', '/admin/vouchers')).toBe(false)
    expect(canRoleAccessPath('SALES', '/admin/support')).toBe(false)
    expect(canRoleAccessPath('SALES', '/orders')).toBe(false)

    expect(canRoleAccessPath('GROOMER', '/staff/bookings')).toBe(true)
    expect(canRoleAccessPath('GROOMER', '/admin/bookings')).toBe(false)
    expect(canRoleAccessPath('GROOMER', '/shipper/orders')).toBe(false)

    expect(canRoleAccessPath('SHIPPER', '/shipper/orders')).toBe(true)
    expect(canRoleAccessPath('SHIPPER', '/profile')).toBe(true)
    expect(canRoleAccessPath('SHIPPER', '/admin/orders')).toBe(false)
    expect(canRoleAccessPath('SHIPPER', '/admin/dashboard')).toBe(false)
    expect(canRoleAccessPath('SHIPPER', '/staff/bookings')).toBe(false)
    expect(canRoleAccessPath('SHIPPER', '/orders')).toBe(false)

    expect(canRoleAccessPath('ADMIN', '/admin/dashboard')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/admin/users')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/admin/branches')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/admin/vouchers')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/admin/support')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/staff/bookings')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/shipper/orders')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/profile')).toBe(true)
    expect(canRoleAccessPath('ADMIN', '/orders')).toBe(false)

    expect(canRoleAccessPath('SALES', '/shipper/orders')).toBe(false)
    expect(canRoleAccessPath('CUSTOMER', '/shipper/orders')).toBe(false)
  })

  it('defaults post-login route to / and strips unauthorized from paths', () => {
    expect(resolvePostLoginRoute('CUSTOMER')).toBe('/')
    expect(resolvePostLoginRoute('ADMIN')).toBe('/')
    expect(resolvePostLoginRoute('SALES')).toBe('/')
    expect(resolvePostLoginRoute('GROOMER')).toBe('/')
    expect(resolvePostLoginRoute('SHIPPER')).toBe('/')

    expect(resolvePostLoginRoute('CUSTOMER', '/admin/dashboard')).toBe('/')
    expect(resolvePostLoginRoute('ADMIN', '/checkout')).toBe('/')
    expect(resolvePostLoginRoute('SHIPPER', '/admin/orders')).toBe('/')
    expect(resolvePostLoginRoute('CUSTOMER', '/login')).toBe('/')

    expect(resolvePostLoginRoute('CUSTOMER', '/checkout')).toBe('/checkout')
    expect(resolvePostLoginRoute('ADMIN', '/admin/orders')).toBe('/admin/orders')
    expect(resolvePostLoginRoute('SHIPPER', '/shipper/orders')).toBe('/shipper/orders')
  })
})
