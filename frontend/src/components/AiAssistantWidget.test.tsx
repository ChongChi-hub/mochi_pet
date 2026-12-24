import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { aiApi } from '../lib/aiApi'
import { useAuthStore } from '../stores/authStore'
import { AiAssistantWidget } from './AiAssistantWidget'

function renderAiWidget(initialPath = '/') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialPath]}>
        <AiAssistantWidget />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AiAssistantWidget', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
    useAuthStore.getState().clearAuth()
  })

  it('positions AI button at bottom-5 for guests and answers prompts with clickable links', async () => {
    vi.spyOn(aiApi, 'getStatus').mockResolvedValue({
      geminiConfigured: true,
      model: 'gemini-2.5-flash',
    })
    const chatSpy = vi.spyOn(aiApi, 'chat').mockResolvedValueOnce({
      reply: 'Gợi ý hạt cá hồi không chứa gà cho bé.',
      mode: 'GEMINI',
      model: 'gemini-2.5-flash',
      suggestedLinks: [{ label: 'Xem hạt cá hồi', path: '/products/hat-ca-hoi' }],
    })

    renderAiWidget('/')

    const toggleBtn = screen.getByRole('button', { name: 'Trợ lý AI Mochi Pet' })
    expect(toggleBtn.className).toContain('bottom-5')
    fireEvent.click(toggleBtn)

    const input = await screen.findByLabelText('Hỏi Trợ lý AI Mochi Pet')
    fireEvent.change(input, { target: { value: 'Bé dị ứng gà ăn gì?' } })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi câu hỏi tới Trợ lý AI' }))

    await waitFor(() => {
      expect(chatSpy).toHaveBeenCalledWith('Bé dị ứng gà ăn gì?', [])
    })
    expect(await screen.findByText('Gợi ý hạt cá hồi không chứa gà cho bé.')).toBeTruthy()
    expect(screen.getByRole('button', { name: /Xem hạt cá hồi/i })).toBeTruthy()
  })

  it('stacks AI button above CSKH button (bottom-22) for logged-in customers and hides on /admin', () => {
    useAuthStore.setState({
      user: {
        id: 1,
        email: 'cust@petcare.local',
        fullName: 'Khách',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
      accessToken: 'token',
      refreshToken: 'refresh',
    })

    const { unmount } = renderAiWidget('/products')
    const toggleBtn = screen.getByRole('button', { name: 'Trợ lý AI Mochi Pet' })
    expect(toggleBtn.className).toContain('bottom-22')
    unmount()

    renderAiWidget('/admin/dashboard')
    expect(screen.queryByRole('button', { name: 'Trợ lý AI Mochi Pet' })).toBeNull()
  })

  it('hides AI Assistant button on auth routes (/login, /register, /forgot-password)', () => {
    for (const path of ['/login', '/register', '/forgot-password', '/reset-password']) {
      const { unmount } = renderAiWidget(path)
      expect(screen.queryByRole('button', { name: 'Trợ lý AI Mochi Pet' })).toBeNull()
      unmount()
    }
  })
})
