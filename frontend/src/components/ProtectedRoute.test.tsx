import { afterEach, describe, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { useAuthStore } from '../stores/authStore'
import { ProtectedRoute } from './ProtectedRoute'

describe('ProtectedRoute & authStore RBAC guards', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
  })

  it('redirects unauthenticated users to /login', () => {
    render(
      <MemoryRouter initialEntries={['/profile']}>
        <Routes>
          <Route path="/login" element={<div>Login Screen</div>} />
          <Route
            path="/profile"
            element={
              <ProtectedRoute>
                <div>Secret Profile</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>,
    )

    expect(screen.getByText('Login Screen')).toBeTruthy()
    expect(screen.queryByText('Secret Profile')).toBeNull()
  })

  it('blocks non-ADMIN users from /admin/users with 403 message', () => {
    useAuthStore.getState().setAuth({
      accessToken: 'token-123',
      refreshToken: 'refresh-123',
      expiresInSeconds: 900,
      user: {
        id: 2,
        email: 'customer@petcare.local',
        fullName: 'Khách Hàng',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    render(
      <MemoryRouter initialEntries={['/admin/users']}>
        <Routes>
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <div>Admin Users Portal</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>,
    )

    expect(screen.getByText('Không có quyền truy cập')).toBeTruthy()
    expect(screen.queryByText('Admin Users Portal')).toBeNull()
  })

  it('allows ADMIN users into /admin/users', () => {
    useAuthStore.getState().setAuth({
      accessToken: 'token-admin',
      refreshToken: 'refresh-admin',
      expiresInSeconds: 900,
      user: {
        id: 1,
        email: 'admin@petcare.local',
        fullName: 'System Admin',
        phone: null,
        avatarUrl: null,
        role: 'ADMIN',
        status: 'ACTIVE',
      },
    })

    render(
      <MemoryRouter initialEntries={['/admin/users']}>
        <Routes>
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <div>Admin Users Portal</div>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>,
    )

    expect(screen.getByText('Admin Users Portal')).toBeTruthy()
  })
})
