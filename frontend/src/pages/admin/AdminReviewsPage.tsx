import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, CheckCircle2, MessageSquareReply, Star } from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { catalogApi } from '../../lib/catalogApi'
import { formatDateTimeVi } from '../../types/commerce'

export function AdminReviewsPage() {
  const queryClient = useQueryClient()
  const [unrepliedOnly, setUnrepliedOnly] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [replyDraft, setReplyDraft] = useState('')
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const reviewsQuery = useQuery({
    queryKey: ['admin', 'reviews', { unrepliedOnly }],
    queryFn: () => catalogApi.listAdminReviews(unrepliedOnly),
  })

  const replyMutation = useMutation({
    mutationFn: ({ reviewId, reply }: { reviewId: number; reply: string }) =>
      catalogApi.replyToProductReview(reviewId, { reply }),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'reviews'] })
      void queryClient.invalidateQueries({
        queryKey: ['catalog', 'product', updated.productSlug, 'reviews'],
      })
      setEditingId(null)
      setReplyDraft('')
      setActionErr(null)
      setActionMsg(`Đã phản hồi đánh giá cho sản phẩm "${updated.productName}".`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể gửi phản hồi đánh giá.'))
    },
  })

  const reviews = reviewsQuery.data ?? []

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:flex-row sm:items-center sm:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[var(--color-primary)]">
            <MessageSquareReply className="h-3.5 w-3.5" />
            Quản trị đánh giá
          </span>
          <h1 className="mt-2 font-serif text-2xl font-bold text-[#12303A] sm:text-3xl">
            Đánh giá &amp; Phản hồi khách hàng
          </h1>
          <p className="mt-1 text-sm text-[#46616A]">
            Theo dõi các đánh giá sao sản phẩm và phản hồi trực tiếp tới khách hàng.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setUnrepliedOnly(false)}
            className={`rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
              !unrepliedOnly
                ? 'bg-[var(--color-primary)] text-white'
                : 'border border-[#12303A]/15 bg-white text-[#12303A]'
            }`}
          >
            Tất cả
          </button>
          <button
            type="button"
            onClick={() => setUnrepliedOnly(true)}
            className={`rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
              unrepliedOnly
                ? 'bg-[var(--color-primary)] text-white'
                : 'border border-[#12303A]/15 bg-white text-[#12303A]'
            }`}
          >
            Chưa phản hồi
          </button>
        </div>
      </div>

      {actionMsg && (
        <div
          role="status"
          className="flex items-center gap-2.5 rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-900"
        >
          <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
          <span>{actionMsg}</span>
        </div>
      )}

      {actionErr && (
        <div
          role="alert"
          className="flex items-center gap-2.5 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-900"
        >
          <AlertTriangle className="h-4 w-4 shrink-0 text-red-600" />
          <span>{actionErr}</span>
        </div>
      )}

      {reviewsQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center text-sm text-[#4A636C]">
          Đang tải danh sách đánh giá...
        </div>
      ) : reviews.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-white p-10 text-center text-sm text-[#4A636C]">
          {unrepliedOnly
            ? 'Tất cả đánh giá hiện tại đều đã được phản hồi.'
            : 'Chưa có đánh giá nào từ khách hàng.'}
        </div>
      ) : (
        <div className="space-y-4">
          {reviews.map((rev) => (
            <article
              key={rev.id}
              className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-3"
            >
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <Link
                    to={`/products/${rev.productSlug}`}
                    className="text-sm font-bold text-[var(--color-primary)] hover:underline"
                  >
                    {rev.productName}
                  </Link>
                  <div className="mt-1 flex flex-wrap items-center gap-2 text-xs">
                    <span className="font-semibold text-[#12303A]">{rev.customerName}</span>
                    <span className="inline-flex items-center gap-0.5 font-bold text-[#B45309]">
                      <Star className="h-3.5 w-3.5 fill-[#F59E0B] text-[#F59E0B]" />
                      <span>{rev.rating}.0</span>
                    </span>
                    {rev.verifiedPurchase && (
                      <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-bold text-emerald-800">
                        Đã mua tại Mochi Pet
                      </span>
                    )}
                  </div>
                </div>
                <span className="text-xs text-[#4A636C]">
                  {formatDateTimeVi(rev.updatedAt)}
                </span>
              </div>

              {rev.comment && (
                <p className="text-sm text-[#46616A]">{rev.comment}</p>
              )}

              {rev.adminReply && (
                <div className="rounded-2xl border border-[var(--color-primary)]/20 bg-[var(--color-surface-alt)] p-3 text-xs">
                  <span className="font-bold text-[var(--color-primary)]">
                    Phản hồi ({rev.adminReplyAuthorName ?? 'Quản trị viên'}):{' '}
                  </span>
                  <span className="text-[#12303A]">{rev.adminReply}</span>
                </div>
              )}

              {editingId === rev.id ? (
                <div className="space-y-2 rounded-2xl border border-[#12303A]/15 bg-[#FAFCFC] p-3">
                  <textarea
                    rows={2}
                    maxLength={1000}
                    value={replyDraft}
                    onChange={(e) => setReplyDraft(e.target.value)}
                    placeholder="Nhập nội dung phản hồi tới khách hàng..."
                    className="w-full rounded-xl border border-[#12303A]/15 bg-white px-3 py-2 text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                  />
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      disabled={replyMutation.isPending}
                      onClick={() => {
                        if (!replyDraft.trim()) {
                          setActionErr('Vui lòng nhập nội dung phản hồi.')
                          return
                        }
                        replyMutation.mutate({ reviewId: rev.id, reply: replyDraft.trim() })
                      }}
                      className="inline-flex h-9 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
                    >
                      {replyMutation.isPending ? 'Đang gửi...' : 'Gửi phản hồi'}
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setEditingId(null)
                        setReplyDraft('')
                      }}
                      className="inline-flex h-9 items-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#4A636C]"
                    >
                      Hủy
                    </button>
                  </div>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    setEditingId(rev.id)
                    setReplyDraft(rev.adminReply ?? '')
                    setActionErr(null)
                    setActionMsg(null)
                  }}
                  className="inline-flex h-9 items-center rounded-xl border border-[var(--color-primary)]/30 bg-white px-3.5 text-xs font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface-alt)]"
                >
                  {rev.adminReply ? 'Sửa phản hồi' : 'Phản hồi đánh giá'}
                </button>
              )}
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
