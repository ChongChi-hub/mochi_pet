import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { themeApi } from '../../lib/themeApi'
import { SEASON_LIST } from '../../themes/registry'
import { SeasonalProvider } from '../../themes/SeasonalContext'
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

  it('renders all 8 holiday/default themes and switches active theme via API', async () => {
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
      activeTheme: 'hung_kings',
      updatedAt: '2026-12-26T12:00:00Z',
    })

    renderAdminThemePage()

    expect(screen.getByText('Chủ đề & Không khí lễ hội')).toBeTruthy()
    for (const season of SEASON_LIST) {
      expect(screen.getByTestId(`theme-card-${season.id}`)).toBeTruthy()
    }

    await waitFor(() => {
      expect(document.documentElement.getAttribute('data-season')).toBe('christmas')
    })

    const hungKingsCard = screen.getByTestId('theme-card-hung_kings')
    const applyBtn = hungKingsCard.querySelector('button')
    expect(applyBtn).toBeTruthy()
    fireEvent.click(applyBtn!)

    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith('hung_kings')
    })

    await waitFor(() => {
      expect(document.documentElement.getAttribute('data-season')).toBe('hung_kings')
    })

    expect(
      screen.getByText(
        'Đã chuyển toàn bộ giao diện cửa hàng sang chủ đề "Giỗ Tổ Hùng Vương (10/3 ÂL)".',
      ),
    ).toBeTruthy()
  })
})
