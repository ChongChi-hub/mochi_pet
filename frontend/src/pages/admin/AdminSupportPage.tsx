import { useEffect, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CheckCircle2,
  Lock,
  MessageSquareHeart,
  RotateCcw,
  Search,
  Send,
} from 'lucide-react'
import { useWebSocketSubscription } from '../../contexts/WebSocketContext'
import { getApiErrorMessage } from '../../lib/api'
import { supportApi } from '../../lib/supportApi'
import { formatDateTimeVi } from '../../types/commerce'
import {
  SUPPORT_STATUS_BADGE_CLASSES,
  SUPPORT_STATUS_LABELS,
  type SupportMessageResponse,
  type SupportTicketStatus,
} from '../../types/support'

export function AdminSupportPage() {
  const queryClient = useQueryClient()

  const [searchInput, setSearchInput] = useState('')
  const [statusFilter, setStatusFilter] = useState<SupportTicketStatus | ''>('')
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [selectedTicketId, setSelectedTicketId] = useState<number | null>(null)
  const [replyText, setReplyText] = useState('')
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)

  const ticketsQuery = useQuery({
    queryKey: [
      'admin',
      'support',
      'tickets',
      { status: statusFilter, unreadOnly, q: searchInput.trim() },
    ],
    queryFn: () =>
      supportApi.listAdminTickets({
        status: statusFilter,
        unreadOnly,
        q: searchInput.trim(),
        page: 0,
        size: 30,
      }),
  })

  const tickets = ticketsQuery.data?.items ?? []

  useEffect(() => {
    if (tickets.length === 0) {
      return
    }
    if (selectedTicketId === null) {
      setSelectedTicketId(tickets[0].id)
    }
  }, [selectedTicketId, tickets])

  const detailQuery = useQuery({
    queryKey: ['admin', 'support', 'ticket', selectedTicketId],
    queryFn: () => supportApi.getAdminTicket(selectedTicketId as number),
    enabled: selectedTicketId !== null,
  })

  useEffect(() => {
    if (detailQuery.data) {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
    }
  }, [detailQuery.data, queryClient])

  useWebSocketSubscription<SupportMessageResponse>(
    '/topic/staff/support',
    (incoming) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      if (selectedTicketId !== null && incoming.ticketId === selectedTicketId) {
        void queryClient.invalidateQueries({
          queryKey: ['admin', 'support', 'ticket', selectedTicketId],
        })
      }
    },
    true,
  )

  const replyMutation = useMutation({
    mutationFn: ({ ticketId, content }: { ticketId: number; content: string }) =>
      supportApi.replyAdminTicket(ticketId, content),
    onSuccess: (updatedDetail) => {
      queryClient.setQueryData(
        ['admin', 'support', 'ticket', updatedDetail.ticket.id],
        updatedDetail,
      )
      void queryClient.invalidateQueries({ queryKey: ['admin', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setReplyText('')
      setActionErr(null)
      setActionMsg('Đã gửi phản hồi tới khách hàng.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể gửi phản hồi.'))
    },
  })

  const statusMutation = useMutation({
    mutationFn: ({ ticketId, status }: { ticketId: number; status: SupportTicketStatus }) =>
      supportApi.updateAdminTicketStatus(ticketId, status),
    onSuccess: (updatedDetail) => {
      queryClient.setQueryData(
        ['admin', 'support', 'ticket', updatedDetail.ticket.id],
        updatedDetail,
      )
      void queryClient.invalidateQueries({ queryKey: ['admin', 'support', 'tickets'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(
        updatedDetail.ticket.status === 'CLOSED'
          ? 'Đã đóng yêu cầu hỗ trợ.'
          : 'Đã mở lại yêu cầu hỗ trợ.',
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật trạng thái yêu cầu.'))
    },
  })

  function handleSendReply(e: FormEvent) {
    e.preventDefault()
    if (!selectedTicketId) {
      return
    }
    const content = replyText.trim()
    if (!content) {
      setActionErr('Vui lòng nhập nội dung phản hồi.')
      return
    }
    replyMutation.mutate({ ticketId: selectedTicketId, content })
  }

  const activeTicket = detailQuery.data?.ticket ?? null
  const activeMessages = detailQuery.data?.messages ?? []

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-6">
        <p className="text-xs font-bold tracking-[0.14em] text-[var(--color-primary)] uppercase">
          Chăm sóc khách hàng (CSKH)
        </p>
        <h1 className="mt-1 font-display text-2xl font-bold text-[var(--color-ink)] sm:text-3xl">
          Hộp thư hỗ trợ khách hàng
        </h1>
        <p className="mt-1 text-sm text-[var(--color-ink-muted)]">
          Theo dõi phản ánh, trả lời trực tiếp và cập nhật trạng thái xử lý theo thời gian thực.
        </p>
      </div>

      {actionMsg && (
        <div
          role="status"
          className="mb-4 flex items-center gap-2 rounded-2xl border border-[#047857]/20 bg-[#ECFDF5] px-4 py-3 text-sm font-medium text-[#047857]"
        >
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          <span>{actionMsg}</span>
        </div>
      )}

      {actionErr && (
        <div
          role="alert"
          className="mb-4 flex items-center gap-2 rounded-2xl border border-[#9A3412]/20 bg-[#FFF0EB] px-4 py-3 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" />
          <span>{actionErr}</span>
        </div>
      )}

      <div className="grid gap-5 lg:grid-cols-12">
        <aside className="rounded-3xl border border-[#12303A]/10 bg-white p-4 shadow-sm lg:col-span-5">
          <div className="space-y-3 border-b border-[#12303A]/10 pb-4">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[var(--color-ink-muted)]" />
              <input
                type="text"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Tìm mã phiếu, tiêu đề, khách hàng..."
                aria-label="Tìm kiếm yêu cầu hỗ trợ"
                className="w-full rounded-xl border border-[#12303A]/15 py-2 pr-3 pl-9 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <select
                value={statusFilter}
                onChange={(e) =>
                  setStatusFilter(e.target.value as SupportTicketStatus | '')
                }
                aria-label="Lọc theo trạng thái"
                className="rounded-xl border border-[#12303A]/15 bg-white px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] outline-none focus:border-[var(--color-primary)]"
              >
                <option value="">Tất cả trạng thái</option>
                <option value="OPEN">Chờ phản hồi</option>
                <option value="ANSWERED">Đã trả lời</option>
                <option value="CLOSED">Đã đóng</option>
              </select>

              <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)]">
                <input
                  type="checkbox"
                  checked={unreadOnly}
                  onChange={(e) => setUnreadOnly(e.target.checked)}
                  className="h-3.5 w-3.5 rounded text-[var(--color-primary)]"
                />
                Chưa đọc
              </label>
            </div>
          </div>

          <div className="mt-3 max-h-[540px] space-y-2 overflow-y-auto pr-1">
            {ticketsQuery.isLoading ? (
              <p className="py-8 text-center text-sm text-[var(--color-ink-muted)]">
                Đang tải danh sách yêu cầu...
              </p>
            ) : ticketsQuery.isError ? (
              <p className="rounded-2xl bg-[#FFF0EB] p-4 text-xs text-[#9A3412]">
                {getApiErrorMessage(ticketsQuery.error, 'Không thể tải danh sách yêu cầu.')}
              </p>
            ) : tickets.length === 0 ? (
              <p className="py-8 text-center text-sm text-[var(--color-ink-muted)]">
                Không có yêu cầu hỗ trợ nào phù hợp.
              </p>
            ) : (
              tickets.map((ticket) => {
                const isSelected = selectedTicketId === ticket.id
                return (
                  <button
                    key={ticket.id}
                    type="button"
                    onClick={() => {
                      setSelectedTicketId(ticket.id)
                      setActionErr(null)
                      setActionMsg(null)
                    }}
                    className={`w-full rounded-2xl border p-3.5 text-left transition ${
                      isSelected
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                        : 'border-[#12303A]/10 bg-white hover:bg-[#FAFCFC]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex min-w-0 items-center gap-2">
                        {ticket.unreadByAdmin && (
                          <span
                            data-testid={`unread-dot-${ticket.id}`}
                            aria-label="Chưa đọc"
                            className="inline-block h-2.5 w-2.5 shrink-0 rounded-full bg-[#E11D48]"
                          />
                        )}
                        <span className="truncate text-xs font-bold text-[var(--color-primary)]">
                          {ticket.code}
                        </span>
                      </div>
                      <span
                        className={`shrink-0 rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                          SUPPORT_STATUS_BADGE_CLASSES[ticket.status]
                        }`}
                      >
                        {SUPPORT_STATUS_LABELS[ticket.status]}
                      </span>
                    </div>

                    <p className="mt-1 truncate text-sm font-bold text-[var(--color-ink)]">
                      {ticket.subject}
                    </p>
                    <p className="mt-0.5 truncate text-xs text-[var(--color-ink-muted)]">
                      {ticket.customerName} ({ticket.customerEmail})
                    </p>
                    {ticket.lastMessagePreview && (
                      <p className="mt-1.5 line-clamp-2 text-xs text-[var(--color-ink-muted)]">
                        {ticket.lastMessagePreview}
                      </p>
                    )}
                  </button>
                )
              })
            )}
          </div>
        </aside>

        <section className="flex min-h-[540px] flex-col rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-sm lg:col-span-7">
          {selectedTicketId === null ? (
            <div className="flex flex-1 flex-col items-center justify-center text-center text-sm text-[var(--color-ink-muted)]">
              <MessageSquareHeart className="mb-2 h-10 w-10 text-[var(--color-primary)]/50" />
              Chọn một yêu cầu bên trái để xem cuộc trò chuyện.
            </div>
          ) : detailQuery.isLoading ? (
            <div className="flex flex-1 items-center justify-center text-sm text-[var(--color-ink-muted)]">
              Đang tải hội thoại...
            </div>
          ) : detailQuery.isError || !activeTicket ? (
            <div className="rounded-2xl bg-[#FFF0EB] p-4 text-sm text-[#9A3412]">
              {getApiErrorMessage(detailQuery.error, 'Không thể tải chi tiết yêu cầu hỗ trợ.')}
            </div>
          ) : (
            <>
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#12303A]/10 pb-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-bold text-[var(--color-primary)]">
                      {activeTicket.code}
                    </span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        SUPPORT_STATUS_BADGE_CLASSES[activeTicket.status]
                      }`}
                    >
                      {SUPPORT_STATUS_LABELS[activeTicket.status]}
                    </span>
                  </div>
                  <h2 className="mt-1 font-display text-lg font-bold text-[var(--color-ink)]">
                    {activeTicket.subject}
                  </h2>
                  <p className="text-xs text-[var(--color-ink-muted)]">
                    Khách hàng: {activeTicket.customerName} &bull; {activeTicket.customerEmail}
                  </p>
                </div>

                {activeTicket.status === 'CLOSED' ? (
                  <button
                    type="button"
                    onClick={() =>
                      statusMutation.mutate({
                        ticketId: activeTicket.id,
                        status: 'OPEN',
                      })
                    }
                    disabled={statusMutation.isPending}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)] disabled:opacity-50"
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    Mở lại
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() =>
                      statusMutation.mutate({
                        ticketId: activeTicket.id,
                        status: 'CLOSED',
                      })
                    }
                    disabled={statusMutation.isPending}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-[#9A3412]/25 px-3 py-1.5 text-xs font-semibold text-[#9A3412] hover:bg-[#FFF0EB] disabled:opacity-50"
                  >
                    <Lock className="h-3.5 w-3.5" />
                    Đóng yêu cầu
                  </button>
                )}
              </div>

              <div className="my-4 flex-1 space-y-3 overflow-y-auto pr-1">
                {activeMessages.map((msg) => {
                  const isStaff = msg.senderRole !== 'CUSTOMER'
                  return (
                    <div
                      key={msg.id}
                      className={`flex flex-col ${isStaff ? 'items-end' : 'items-start'}`}
                    >
                      <div
                        className={`max-w-[85%] rounded-2xl px-4 py-2.5 text-sm ${
                          isStaff
                            ? 'bg-[#12303A] text-white'
                            : 'bg-[var(--color-surface-alt)] text-[var(--color-ink)]'
                        }`}
                      >
                        <p className="mb-1 text-[11px] font-semibold opacity-75">
                          {msg.senderName} ({isStaff ? 'CSKH' : 'Khách hàng'})
                        </p>
                        <p className="whitespace-pre-wrap">{msg.content}</p>
                      </div>
                      <span className="mt-1 text-[11px] text-[var(--color-ink-muted)]">
                        {formatDateTimeVi(msg.createdAt)}
                      </span>
                    </div>
                  )
                })}
              </div>

              <form
                onSubmit={handleSendReply}
                className="flex flex-col gap-2 border-t border-[#12303A]/10 pt-4 sm:flex-row"
              >
                <input
                  type="text"
                  value={replyText}
                  onChange={(e) => setReplyText(e.target.value)}
                  placeholder="Nhập phản hồi cho khách hàng..."
                  aria-label="Nội dung phản hồi"
                  className="flex-1 rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm outline-none focus:border-[var(--color-primary)]"
                />
                <button
                  type="submit"
                  disabled={replyMutation.isPending}
                  className="btn-press inline-flex items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
                >
                  <Send className="h-4 w-4" />
                  {replyMutation.isPending ? 'Đang gửi...' : 'Gửi phản hồi'}
                </button>
              </form>
            </>
          )}
        </section>
      </div>
    </div>
  )
}
