import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useMutation, useQuery } from '@tanstack/react-query'
import {
  ArrowUpRight,
  Bot,
  Headset,
  RotateCcw,
  Send,
  Sparkles,
  X,
} from 'lucide-react'
import {
  aiApi,
  type AssistantActionLink,
  type AssistantTurnPayload,
} from '../lib/aiApi'
import { getApiErrorMessage } from '../lib/api'
import { useAuthStore } from '../stores/authStore'

interface ChatMessageItem {
  id: string
  role: 'user' | 'assistant'
  content: string
  mode?: 'GEMINI' | 'FALLBACK'
  links?: AssistantActionLink[]
}

const QUICK_PROMPTS_GUEST = [
  'Gợi ý thức ăn cho bé không dị ứng thịt gà',
  'Bảng giá dịch vụ Spa hôm nay?',
  'Mã giảm giá & chi nhánh đang mở?',
]

const QUICK_PROMPTS_CUSTOMER = [
  'Gợi ý đồ ăn phù hợp cho thú cưng của tôi',
  'Kiểm tra đơn hàng & lịch Spa gần đây',
  'Mã giảm giá đang dùng được?',
]

/**
 * Dedicated floating AI Assistant widget positioned independently from the CSKH Support button.
 */
export function AiAssistantWidget() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const user = useAuthStore((state) => state.user)
  const isCustomer = user?.role === 'CUSTOMER'
  const isStaffRoute =
    pathname.startsWith('/admin') ||
    pathname.startsWith('/staff') ||
    pathname.startsWith('/shipper')

  const [open, setOpen] = useState(false)
  const [input, setInput] = useState('')
  const [messages, setMessages] = useState<ChatMessageItem[]>([])
  const [errorMsg, setErrorMsg] = useState<string | null>(null)
  const messagesEndRef = useRef<HTMLDivElement | null>(null)

  const statusQuery = useQuery({
    queryKey: ['ai', 'status'],
    queryFn: aiApi.getStatus,
    enabled: open && !isStaffRoute,
    retry: false,
    staleTime: 60_000,
  })

  useEffect(() => {
    const onSupportOpen = () => setOpen(false)
    const onAiOpen = () => setOpen(true)
    window.addEventListener('mochi:open-support', onSupportOpen)
    window.addEventListener('mochi:open-assistant', onAiOpen)
    return () => {
      window.removeEventListener('mochi:open-support', onSupportOpen)
      window.removeEventListener('mochi:open-assistant', onAiOpen)
    }
  }, [])

  useEffect(() => {
    setMessages([])
    setErrorMsg(null)
    setOpen(false)
  }, [user?.id])

  useEffect(() => {
    if (open) {
      messagesEndRef.current?.scrollIntoView?.({ behavior: 'smooth' })
    }
  }, [messages, open])

  const chatMutation = useMutation({
    mutationFn: ({
      prompt,
      history,
    }: {
      prompt: string
      history: AssistantTurnPayload[]
    }) => aiApi.chat(prompt, history),
    onSuccess: (res) => {
      setErrorMsg(null)
      setMessages((prev) => [
        ...prev,
        {
          id: `ai-${Date.now()}`,
          role: 'assistant',
          content: res.reply,
          mode: res.mode,
          links: res.suggestedLinks,
        },
      ])
    },
    onError: (err) => {
      setErrorMsg(
        getApiErrorMessage(err, 'Trợ lý AI đang bận, bạn vui lòng thử lại sau nhé.'),
      )
    },
  })

  if (isStaffRoute) {
    return null
  }

  function toggleWidget() {
    setOpen((prev) => {
      const next = !prev
      if (next) {
        window.dispatchEvent(new CustomEvent('mochi:open-assistant'))
      }
      return next
    })
  }

  function submitPrompt(rawPrompt: string) {
    const trimmed = rawPrompt.trim()
    if (!trimmed || chatMutation.isPending) {
      return
    }
    setErrorMsg(null)
    const history: AssistantTurnPayload[] = messages.slice(-8).map((m) => ({
      role: m.role,
      content: m.content,
    }))
    setMessages((prev) => [
      ...prev,
      {
        id: `user-${Date.now()}`,
        role: 'user',
        content: trimmed,
      },
    ])
    setInput('')
    chatMutation.mutate({ prompt: trimmed, history })
  }

  function handleFormSubmit(e: FormEvent) {
    e.preventDefault()
    if (!input.trim()) {
      setErrorMsg('Vui lòng nhập câu hỏi cần tư vấn.')
      return
    }
    submitPrompt(input)
  }

  function handleOpenSupport() {
    setOpen(false)
    window.dispatchEvent(new CustomEvent('mochi:open-support'))
  }

  const quickPrompts = isCustomer ? QUICK_PROMPTS_CUSTOMER : QUICK_PROMPTS_GUEST
  const buttonBottomClass = isCustomer ? 'bottom-22' : 'bottom-5'
  const dialogBottomClass = isCustomer ? 'bottom-39' : 'bottom-22'

  return (
    <>
      <button
        type="button"
        aria-label="Trợ lý AI Mochi Pet"
        title="Trợ lý AI Mochi Pet"
        onClick={toggleWidget}
        className={`btn-press fixed right-5 ${buttonBottomClass} z-40 flex h-14 w-14 items-center justify-center rounded-full bg-[var(--color-accent)] text-white shadow-lg ring-4 ring-white hover:bg-[var(--color-accent-hover)]`}
      >
        <Bot className="h-6 w-6" />
        <span
          aria-hidden="true"
          className="absolute -top-1 -right-1 inline-flex h-5 items-center justify-center rounded-full bg-[var(--color-badge)] px-1.5 text-[10px] font-extrabold text-[#12303A] shadow-xs ring-2 ring-white"
        >
          AI
        </span>
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Cửa sổ Trợ lý AI Mochi Pet"
          className={`fixed right-5 ${dialogBottomClass} z-50 flex h-[min(470px,calc(100vh-11rem))] w-[min(390px,calc(100vw-2.5rem))] flex-col overflow-hidden rounded-3xl border border-[#12303A]/15 bg-white shadow-2xl`}
        >
          <header
            className="flex items-center justify-between px-4 py-3 text-white"
            style={{ backgroundColor: 'var(--color-dark-surface)' }}
          >
            <div className="flex items-center gap-2.5">
              <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[var(--color-accent)] text-white">
                <Sparkles className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-sm font-bold">Trợ lý AI Mochi Pet</h2>
                <p className="text-[11px] text-white/75">
                  {statusQuery.data?.geminiConfigured
                    ? 'Gemini AI · Dữ liệu cửa hàng trực tiếp'
                    : 'Tư vấn tự động theo dữ liệu Mochi Pet'}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-1">
              {messages.length > 0 && (
                <button
                  type="button"
                  aria-label="Làm mới cuộc trò chuyện AI"
                  title="Cuộc trò chuyện mới"
                  onClick={() => {
                    setMessages([])
                    setErrorMsg(null)
                  }}
                  className="rounded-lg p-1.5 text-white/80 hover:bg-white/10 hover:text-white"
                >
                  <RotateCcw className="h-4 w-4" />
                </button>
              )}
              <button
                type="button"
                aria-label="Đóng Trợ lý AI"
                onClick={() => setOpen(false)}
                className="rounded-lg p-1.5 text-white/80 hover:bg-white/10 hover:text-white"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </header>

          {errorMsg && (
            <div
              role="alert"
              className="border-b border-[#9A3412]/15 bg-[#FFF0EB] px-4 py-2 text-xs font-medium text-[#9A3412]"
            >
              {errorMsg}
            </div>
          )}

          <div className="flex-1 space-y-3 overflow-y-auto bg-[#F8FBFA] p-4">
            {messages.length === 0 ? (
              <div className="space-y-3">
                <div className="rounded-2xl border border-[#12303A]/10 bg-white p-3.5 text-xs leading-relaxed text-[#12303A] shadow-2xs">
                  <p className="font-bold text-[var(--color-primary)]">
                    Xin chào! Mình là Trợ lý AI của Mochi Pet 🐾
                  </p>
                  <p className="mt-1 text-[#4A636C]">
                    Mình có thể gợi ý thức ăn an toàn dị ứng, báo giá dịch vụ Spa, kiểm tra mã giảm giá, chi nhánh và thông tin bé cưng của bạn.
                  </p>
                </div>

                <div className="space-y-1.5">
                  <p className="text-[11px] font-bold uppercase tracking-wide text-[#4A636C]">
                    Gợi ý câu hỏi nhanh
                  </p>
                  {quickPrompts.map((prompt) => (
                    <button
                      key={prompt}
                      type="button"
                      disabled={chatMutation.isPending}
                      onClick={() => submitPrompt(prompt)}
                      className="block w-full rounded-xl border border-[#12303A]/12 bg-white px-3 py-2 text-left text-xs font-medium text-[#12303A] transition-colors hover:border-[var(--color-primary)] hover:bg-[var(--color-surface-alt)]"
                    >
                      {prompt}
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`flex flex-col ${
                    msg.role === 'user' ? 'items-end' : 'items-start'
                  }`}
                >
                  <div
                    className={`max-w-[86%] whitespace-pre-line rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed shadow-2xs ${
                      msg.role === 'user'
                        ? 'bg-[var(--color-primary)] text-white'
                        : 'border border-[#12303A]/10 bg-white text-[#12303A]'
                    }`}
                  >
                    {msg.content}
                  </div>

                  {msg.role === 'assistant' && msg.links && msg.links.length > 0 && (
                    <div className="mt-1.5 flex max-w-[90%] flex-wrap gap-1.5">
                      {msg.links.map((link) => (
                        <button
                          key={link.path + link.label}
                          type="button"
                          onClick={() => {
                            setOpen(false)
                            navigate(link.path)
                          }}
                          className="inline-flex items-center gap-1 rounded-full border border-[var(--color-primary)]/30 bg-white px-2.5 py-1 text-[11px] font-semibold text-[var(--color-primary)] transition-colors hover:bg-[var(--color-surface)]"
                        >
                          <span>{link.label}</span>
                          <ArrowUpRight className="h-3 w-3" />
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              ))
            )}

            {chatMutation.isPending && (
              <div className="flex justify-start">
                <div className="rounded-2xl border border-[#12303A]/10 bg-white px-3.5 py-2 text-xs font-medium text-[#4A636C] shadow-2xs">
                  Trợ lý AI đang tra cứu dữ liệu Mochi Pet...
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          <div className="border-t border-[#12303A]/10 bg-white p-3">
            <form onSubmit={handleFormSubmit} className="flex items-center gap-2">
              <input
                type="text"
                aria-label="Hỏi Trợ lý AI Mochi Pet"
                placeholder="Nhập câu hỏi cho Trợ lý AI..."
                value={input}
                maxLength={1000}
                onChange={(e) => setInput(e.target.value)}
                className="h-9 flex-1 rounded-xl border border-[#12303A]/15 px-3 text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)]"
              />
              <button
                type="submit"
                aria-label="Gửi câu hỏi tới Trợ lý AI"
                disabled={chatMutation.isPending}
                className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[var(--color-accent)] text-white hover:bg-[var(--color-accent-hover)] disabled:opacity-60"
              >
                <Send className="h-4 w-4" />
              </button>
            </form>

            {isCustomer && (
              <div className="mt-2 flex items-center justify-between text-[11px] text-[#4A636C]">
                <span>Cần hỗ trợ hoàn tiền hoặc khiếu nại trực tiếp?</span>
                <button
                  type="button"
                  onClick={handleOpenSupport}
                  className="inline-flex items-center gap-1 font-semibold text-[var(--color-primary)] hover:underline"
                >
                  <Headset className="h-3 w-3" />
                  <span>Mở CSKH Admin</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </>
  )
}
