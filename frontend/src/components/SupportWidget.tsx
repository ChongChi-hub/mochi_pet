import { useEffect, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ArrowLeft,
  Headset,
  MessageCirclePlus,
  Send,
  X,
} from 'lucide-react'
import { useWebSocketSubscription } from '../contexts/WebSocketContext'
import { getApiErrorMessage } from '../lib/api'
import { navigationApi } from '../lib/navigationApi'
import { supportApi } from '../lib/supportApi'
import { useAuthStore } from '../stores/authStore'
import { formatDateTimeVi } from '../types/commerce'
import {
  SUPPORT_STATUS_BADGE_CLASSES,
  SUPPORT_STATUS_LABELS,
  type CreateSupportTicketRequest,
  type SupportMessageResponse,
} from '../types/support'

type WidgetView = 'LIST' | 'CREATE' | 'THREAD'

/**
 * Floating CSKH support widget shown only to authenticated CUSTOMER accounts.
 */
export function SupportWidget() {
  const user = useAuthStore((state) => state.user)
  const isCustomer = user?.role === 'CUSTOMER'
  const queryClient = useQueryClient()

  const [open, setOpen] = useState(false)
  const [view, setView] = useState<WidgetView>('LIST')
  const [activeTicketId, setActiveTicketId] = useState<number | null>(null)

  const [subject, setSubject] = useState('')
  const [initialMessage, setInitialMessage] = useState('')
  const [replyContent, setReplyContent] = useState('')
  const [errorMsg, setErrorMsg] = useState<string | null>(null)

  useEffect(() => {
    const onSupportOpen = () => setOpen(true)
    const onAiOpen = () => setOpen(false)
    window.addEventListener('mochi:open-support', onSupportOpen)
    window.addEventListener('mochi:open-assistant', onAiOpen)
    return () => {
      window.removeEventListener('mochi:open-support', onSupportOpen)
      window.removeEventListener('mochi:open-assistant', onAiOpen)
    }
  }, [])

  useEffect(() => {
    setOpen(false)
    setView('LIST')
    setActiveTicketId(null)
    setSubject('')
    setInitialMessage('')
    setReplyContent('')
    setErrorMsg(null)
  }, [user?.id, isCustomer])

  const badgesQuery = useQuery({
    queryKey: ['navigation', 'badges'],
    queryFn: navigationApi.getBadges,
    enabled: isCustomer,
  })

  const ticketsQuery = useQuery({
    queryKey: ['customer', 'support', 'tickets'],
    queryFn: () => supportApi.listCustomerTickets(0, 20),
    enabled: isCustomer && open,
  })

  const detailQuery = useQuery({
    queryKey: ['customer', 'support', 'ticket', activeTicketId],
    queryFn: () => supportApi.getCustomerTicket(activeTicketId as number),
    enabled: isCustomer && open && view === 'THREAD' && activeTicketId !== null,
  })

  useEffect(() => {
    if (detailQuery.data) {
      void queryClient.invalidateQueries({ queryKey: ['customer', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
    }
  }, [detailQuery.data, queryClient])

  useWebSocketSubscription<SupportMessageResponse>(
    '/user/queue/support',
    (incoming) => {
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      void queryClient.invalidateQueries({ queryKey: ['customer', 'support', 'tickets'] })
      if (activeTicketId !== null && incoming.ticketId === activeTicketId) {
        void queryClient.invalidateQueries({
          queryKey: ['customer', 'support', 'ticket', activeTicketId],
        })
      }
    },
    isCustomer,
  )

  useWebSocketSubscription<SupportMessageResponse>(
    activeTicketId !== null ? `/user/queue/support/${activeTicketId}` : null,
    () => {
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      void queryClient.invalidateQueries({ queryKey: ['customer', 'support', 'tickets'] })
      if (activeTicketId !== null) {
        void queryClient.invalidateQueries({
          queryKey: ['customer', 'support', 'ticket', activeTicketId],
        })
      }
    },
    isCustomer && activeTicketId !== null,
  )

  const createMutation = useMutation({
    mutationFn: (payload: CreateSupportTicketRequest) =>
      supportApi.createCustomerTicket(payload),
    onSuccess: (createdDetail) => {
      queryClient.setQueryData(
        ['customer', 'support', 'ticket', createdDetail.ticket.id],
        createdDetail,
      )
      void queryClient.invalidateQueries({ queryKey: ['customer', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setSubject('')
      setInitialMessage('')
      setErrorMsg(null)
      setActiveTicketId(createdDetail.ticket.id)
      setView('THREAD')
    },
    onError: (err) => {
      setErrorMsg(getApiErrorMessage(err, 'Không thể gửi yêu cầu hỗ trợ.'))
    },
  })

  const sendMessageMutation = useMutation({
    mutationFn: ({ id, content }: { id: number; content: string }) =>
      supportApi.sendCustomerMessage(id, content),
    onSuccess: (updatedDetail) => {
      queryClient.setQueryData(
        ['customer', 'support', 'ticket', updatedDetail.ticket.id],
        updatedDetail,
      )
      void queryClient.invalidateQueries({ queryKey: ['customer', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setReplyContent('')
      setErrorMsg(null)
    },
    onError: (err) => {
      setErrorMsg(getApiErrorMessage(err, 'Không thể gửi tin nhắn.'))
    },
  })

  if (!isCustomer) {
    return null
  }

  const unreadCount = badgesQuery.data?.customerSupport ?? 0
  const tickets = ticketsQuery.data?.items ?? []
  const activeTicket = detailQuery.data?.ticket ?? null
  const activeMessages = detailQuery.data?.messages ?? []

  function handleCreateSubmit(e: FormEvent) {
    e.preventDefault()
    setErrorMsg(null)
    const trimmedSubject = subject.trim()
    const trimmedMessage = initialMessage.trim()
    if (!trimmedSubject || !trimmedMessage) {
      setErrorMsg('Vui lòng nhập đầy đủ tiêu đề và nội dung phản ánh.')
      return
    }
    createMutation.mutate({ subject: trimmedSubject, message: trimmedMessage })
  }

  function handleReplySubmit(e: FormEvent) {
    e.preventDefault()
    setErrorMsg(null)
    if (activeTicketId === null) {
      return
    }
    const trimmed = replyContent.trim()
    if (!trimmed) {
      setErrorMsg('Vui lòng nhập nội dung tin nhắn.')
      return
    }
    sendMessageMutation.mutate({ id: activeTicketId, content: trimmed })
  }

  function openTicket(id: number) {
    setErrorMsg(null)
    setActiveTicketId(id)
    setView('THREAD')
  }

  return (
    <>
      <button
        type="button"
        aria-label="Hỗ trợ khách hàng CSKH"
        onClick={() =>
          setOpen((prev) => {
            const next = !prev
            if (next) {
              window.dispatchEvent(new CustomEvent('mochi:open-support'))
            }
            return next
          })
        }
        className="btn-press fixed right-5 bottom-5 z-40 inline-flex h-12 items-center gap-2 rounded-full bg-[var(--color-primary)] px-4 text-xs font-bold text-white shadow-lg ring-4 ring-white hover:bg-[var(--color-primary-hover)]"
      >
        <Headset className="h-4.5 w-4.5 shrink-0" />
        <span>CSKH</span>
        {unreadCount > 0 && (
          <span
            data-testid="support-unread-badge"
            className="flex h-5 min-w-5 items-center justify-center rounded-full bg-[#E11D48] px-1.5 text-[11px] font-bold text-white"
          >
            {unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Hộp thoại hỗ trợ khách hàng CSKH"
          className="fixed right-5 bottom-22 z-40 flex h-[500px] w-[min(390px,calc(100vw-2.5rem))] flex-col overflow-hidden rounded-3xl border border-[#12303A]/15 bg-white shadow-2xl"
        >
          <header className="flex items-center justify-between bg-[#12303A] px-4 py-3 text-white">
            <div className="flex items-center gap-2">
              {view !== 'LIST' && (
                <button
                  type="button"
                  aria-label="Quay lại danh sách yêu cầu"
                  onClick={() => {
                    setErrorMsg(null)
                    setView('LIST')
                  }}
                  className="rounded-lg p-1 text-white/80 hover:bg-white/10 hover:text-white"
                >
                  <ArrowLeft className="h-4 w-4" />
                </button>
              )}
              <div>
                <h2 className="text-sm font-bold">Hỗ trợ khách hàng (CSKH)</h2>
                <p className="text-[11px] text-white/75">
                  {view === 'CREATE'
                    ? 'Tạo yêu cầu mới'
                    : view === 'THREAD' && activeTicket
                      ? activeTicket.code
                      : 'Phản hồi nhanh từ Mochi Pet'}
                </p>
              </div>
            </div>

            <button
              type="button"
              aria-label="Đóng cửa sổ hỗ trợ"
              onClick={() => setOpen(false)}
              className="rounded-lg p-1 text-white/80 hover:bg-white/10 hover:text-white"
            >
              <X className="h-4 w-4" />
            </button>
          </header>

          {errorMsg && (
            <div className="border-b border-[#9A3412]/15 bg-[#FFF0EB] px-4 py-2 text-xs font-medium text-[#9A3412]">
              {errorMsg}
            </div>
          )}

          {view === 'LIST' && (
            <div className="flex flex-1 flex-col overflow-hidden">
              <div className="border-b border-[#12303A]/10 p-3">
                <button
                  type="button"
                  onClick={() => {
                    setErrorMsg(null)
                    setView('CREATE')
                  }}
                  className="btn-press inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[var(--color-primary-hover)]"
                >
                  <MessageCirclePlus className="h-4 w-4" />
                  Gửi yêu cầu hỗ trợ mới
                </button>
              </div>

              <div className="flex-1 space-y-2 overflow-y-auto p-3">
                {ticketsQuery.isLoading ? (
                  <p className="py-10 text-center text-xs text-[var(--color-ink-muted)]">
                    Đang tải yêu cầu hỗ trợ...
                  </p>
                ) : ticketsQuery.isError ? (
                  <p className="rounded-xl bg-[#FFF0EB] p-3 text-xs text-[#9A3412]">
                    {getApiErrorMessage(ticketsQuery.error, 'Không thể tải danh sách yêu cầu.')}
                  </p>
                ) : tickets.length === 0 ? (
                  <p className="py-10 text-center text-xs text-[var(--color-ink-muted)]">
                    Bạn chưa có yêu cầu hỗ trợ nào. Hãy bấm nút phía trên để bắt đầu!
                  </p>
                ) : (
                  tickets.map((ticket) => (
                    <button
                      key={ticket.id}
                      type="button"
                      onClick={() => openTicket(ticket.id)}
                      className="w-full rounded-2xl border border-[#12303A]/10 p-3 text-left transition hover:border-[var(--color-primary)] hover:bg-[var(--color-surface-alt)]"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="inline-flex items-center gap-1.5 text-[11px] font-bold text-[var(--color-primary)]">
                          {ticket.unreadByCustomer && (
                            <span
                              aria-label="Có phản hồi mới"
                              className="inline-block h-2 w-2 rounded-full bg-[#E11D48]"
                            />
                          )}
                          {ticket.code}
                        </span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${
                            SUPPORT_STATUS_BADGE_CLASSES[ticket.status]
                          }`}
                        >
                          {SUPPORT_STATUS_LABELS[ticket.status]}
                        </span>
                      </div>
                      <p className="mt-1 truncate text-xs font-bold text-[var(--color-ink)]">
                        {ticket.subject}
                      </p>
                      {ticket.lastMessagePreview && (
                        <p className="mt-0.5 line-clamp-2 text-[11px] text-[var(--color-ink-muted)]">
                          {ticket.lastMessagePreview}
                        </p>
                      )}
                    </button>
                  ))
                )}
              </div>
            </div>
          )}

          {view === 'CREATE' && (
            <form onSubmit={handleCreateSubmit} className="flex flex-1 flex-col gap-3 p-4">
              <div>
                <label
                  htmlFor="support-subject"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Tiêu đề
                </label>
                <input
                  id="support-subject"
                  type="text"
                  required
                  value={subject}
                  onChange={(e) => setSubject(e.target.value)}
                  placeholder="VD: Hỏi về đơn hàng hoặc lịch Spa"
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div className="flex flex-1 flex-col">
                <label
                  htmlFor="support-message"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Nội dung phản ánh
                </label>
                <textarea
                  id="support-message"
                  required
                  value={initialMessage}
                  onChange={(e) => setInitialMessage(e.target.value)}
                  placeholder="Mô tả chi tiết vấn đề bạn cần Mochi Pet hỗ trợ..."
                  className="flex-1 resize-none rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <button
                type="submit"
                disabled={createMutation.isPending}
                className="btn-press inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
              >
                <Send className="h-4 w-4" />
                {createMutation.isPending ? 'Đang gửi...' : 'Gửi yêu cầu'}
              </button>
            </form>
          )}

          {view === 'THREAD' && (
            <div className="flex flex-1 flex-col overflow-hidden">
              {detailQuery.isLoading ? (
                <div className="flex flex-1 items-center justify-center text-xs text-[var(--color-ink-muted)]">
                  Đang tải cuộc trò chuyện...
                </div>
              ) : detailQuery.isError || !activeTicket ? (
                <div className="p-4 text-xs text-[#9A3412]">
                  {getApiErrorMessage(detailQuery.error, 'Không thể tải hội thoại hỗ trợ.')}
                </div>
              ) : (
                <>
                  <div className="flex items-center justify-between gap-2 border-b border-[#12303A]/10 bg-[#FAFCFC] px-4 py-2.5">
                    <p className="truncate text-xs font-bold text-[var(--color-ink)]">
                      {activeTicket.subject}
                    </p>
                    <span
                      className={`shrink-0 rounded-full px-2 py-0.5 text-[10px] font-semibold ${
                        SUPPORT_STATUS_BADGE_CLASSES[activeTicket.status]
                      }`}
                    >
                      {SUPPORT_STATUS_LABELS[activeTicket.status]}
                    </span>
                  </div>

                  <div className="flex-1 space-y-2.5 overflow-y-auto p-3">
                    {activeMessages.map((msg) => {
                      const isMine = msg.senderRole === 'CUSTOMER'
                      return (
                        <div
                          key={msg.id}
                          className={`flex flex-col ${isMine ? 'items-end' : 'items-start'}`}
                        >
                          <div
                            className={`max-w-[85%] rounded-2xl px-3 py-2 text-xs ${
                              isMine
                                ? 'bg-[var(--color-primary)] text-white'
                                : 'bg-[var(--color-surface-alt)] text-[var(--color-ink)]'
                            }`}
                          >
                            <p className="mb-0.5 text-[10px] font-semibold opacity-80">
                              {isMine ? 'Bạn' : `${msg.senderName} (CSKH)`}
                            </p>
                            <p className="whitespace-pre-wrap">{msg.content}</p>
                          </div>
                          <span className="mt-0.5 text-[10px] text-[var(--color-ink-muted)]">
                            {formatDateTimeVi(msg.createdAt)}
                          </span>
                        </div>
                      )
                    })}
                  </div>

                  {activeTicket.status === 'CLOSED' ? (
                    <div className="border-t border-[#12303A]/10 bg-[#F3F6F7] px-4 py-3 text-center text-xs text-[var(--color-ink-muted)]">
                      Yêu cầu hỗ trợ này đã đóng. Bạn có thể tạo yêu cầu mới nếu cần thêm trợ giúp.
                    </div>
                  ) : (
                    <form
                      onSubmit={handleReplySubmit}
                      className="flex items-center gap-2 border-t border-[#12303A]/10 p-3"
                    >
                      <input
                        type="text"
                        value={replyContent}
                        onChange={(e) => setReplyContent(e.target.value)}
                        placeholder="Nhập tin nhắn..."
                        aria-label="Tin nhắn hỗ trợ"
                        className="flex-1 rounded-xl border border-[#12303A]/15 px-3 py-2 text-xs outline-none focus:border-[var(--color-primary)]"
                      />
                      <button
                        type="submit"
                        disabled={sendMessageMutation.isPending}
                        aria-label="Gửi tin nhắn"
                        className="btn-press flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[var(--color-primary)] text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
                      >
                        <Send className="h-4 w-4" />
                      </button>
                    </form>
                  )}
                </>
              )}
            </div>
          )}
        </div>
      )}
    </>
  )
}
