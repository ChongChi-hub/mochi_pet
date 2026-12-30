import { useCallback, useEffect, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { wishlistApi } from '../lib/wishlistApi'
import { useAuthStore } from '../stores/authStore'

const GUEST_WISHLIST_KEY = 'mochipet_guest_wishlist_v1'

function readGuestWishlistIds(): number[] {
  if (typeof window === 'undefined') return []
  try {
    const raw = window.localStorage.getItem(GUEST_WISHLIST_KEY)
    if (!raw) return []
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed.filter((id) => typeof id === 'number') : []
  } catch {
    return []
  }
}

function writeGuestWishlistIds(ids: number[]) {
  if (typeof window === 'undefined') return
  try {
    window.localStorage.setItem(GUEST_WISHLIST_KEY, JSON.stringify(ids))
  } catch {
    // Ignore storage errors
  }
}

/**
 * Shared Wishlist state hook:
 * - Persists to PostgreSQL via `/api/v1/wishlist` for authenticated CUSTOMERs.
 * - Falls back cleanly to `localStorage` for guests so anyone can bookmark products.
 */
export function useWishlist() {
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const isCustomer = Boolean(accessToken && user?.role === 'CUSTOMER')

  const [guestIds, setGuestIds] = useState<number[]>(readGuestWishlistIds)

  useEffect(() => {
    const onStorage = (e: StorageEvent) => {
      if (e.key === GUEST_WISHLIST_KEY) {
        setGuestIds(readGuestWishlistIds())
      }
    }
    window.addEventListener('storage', onStorage)
    return () => window.removeEventListener('storage', onStorage)
  }, [])

  const idsQuery = useQuery({
    queryKey: ['wishlist', 'ids', user?.id ?? 'guest'],
    queryFn: wishlistApi.listWishlistIds,
    enabled: isCustomer,
    retry: false,
  })

  const toggleMutation = useMutation({
    mutationFn: (productId: number) => wishlistApi.toggleProduct(productId),
    onSuccess: (res) => {
      queryClient.setQueryData(['wishlist', 'ids', user?.id ?? 'guest'], res.productIds)
      void queryClient.invalidateQueries({ queryKey: ['wishlist', 'items'] })
    },
  })

  const wishlistIds = isCustomer ? (idsQuery.data ?? []) : guestIds

  const isWishlisted = useCallback(
    (productId: number) => wishlistIds.includes(productId),
    [wishlistIds],
  )

  const toggleWishlist = useCallback(
    (productId: number) => {
      if (isCustomer) {
        toggleMutation.mutate(productId)
        return
      }
      setGuestIds((prev) => {
        const exists = prev.includes(productId)
        const next = exists ? prev.filter((id) => id !== productId) : [productId, ...prev]
        writeGuestWishlistIds(next)
        return next
      })
    },
    [isCustomer, toggleMutation],
  )

  return {
    wishlistIds,
    wishlistCount: wishlistIds.length,
    isWishlisted,
    toggleWishlist,
    isPending: toggleMutation.isPending,
    isCustomer,
  }
}
