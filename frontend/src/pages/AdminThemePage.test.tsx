import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { themeApi } from '../lib/themeApi'
import { SeasonalProvider } from '../themes/SeasonalContext'
import { AdminThemePage } from './AdminThemePage'

function renderAdminThemePage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <SeasonalProvider>
        <AdminThemePage />
      </SeasonalProvider>
    </QueryClientProvider>,
  )
}

describe('AdminThemePage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
    document.documentElement.removeAttribute('data-season')
  })

  it('renders all 3 themes and switches active theme via API', async () => {
    Object.defineProperty(window, 'matchMedia', {
      configurable: true,
      writable: true,
      value: vi.fn().mockImplementation(() => ({
        matches: false,
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
      })),
    })

    vi.spyOn(themeApi, 'getActiveTheme').mockResolvedValue({
      activeTheme: 'christmas',
      updatedAt: null,
    })
    const updateSpy = vi.spyOn(themeApi, 'updateActiveTheme').mockResolvedValue({
      activeTheme: 'new_year',
      updatedAt: '2026-12-24T12:00:00Z',
    })

    renderAdminThemePage()

    expect(screen.getByText('Chủ đề & Không khí lễ hội')).toBeTruthy()
    expect(screen.getByTestId('theme-card-default')).toBeTruthy()
    expect(screen.getByTestId('theme-card-christmas')).toBeTruthy()
    expect(screen.getByTestId('theme-card-new_year')).toBeTruthy()

    await waitFor(() => {
      expect(document.documentElement.getAttribute('data-season')).toBe('christmas')
    })

    const newYearCard = screen.getByTestId('theme-card-new_year')
    const applyBtn = newYearCard.querySelector('button')
    expect(applyBtn).toBeTruthy()
    fireEvent.click(applyBtn!)

    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith('new_year')
    })

    await waitFor(() => {
      expect(document.documentElement.getAttribute('data-season')).toBe('new_year')
    })

    expect(
      screen.getByText('Đã chuyển toàn bộ giao diện cửa hàng sang chủ đề "Năm Mới Rộn Ràng".'),
    ).toBeTruthy()
  })
})
