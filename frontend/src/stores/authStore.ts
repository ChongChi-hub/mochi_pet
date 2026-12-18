import { create } from 'zustand'
import { createJSONStorage, persist, type StateStorage } from 'zustand/middleware'
import type { AuthResponse, UserSummary } from '../types/auth'

const memoryStorageMap = new Map<string, string>()

const safeStorage: StateStorage = {
  getItem: (name) => {
    if (typeof window !== 'undefined' && typeof window.localStorage?.getItem === 'function') {
      return window.localStorage.getItem(name)
    }
    return memoryStorageMap.get(name) ?? null
  },
  setItem: (name, value) => {
    if (typeof window !== 'undefined' && typeof window.localStorage?.setItem === 'function') {
      window.localStorage.setItem(name, value)
      return
    }
    memoryStorageMap.set(name, value)
  },
  removeItem: (name) => {
    if (typeof window !== 'undefined' && typeof window.localStorage?.removeItem === 'function') {
      window.localStorage.removeItem(name)
      return
    }
    memoryStorageMap.delete(name)
  },
}

interface AuthState {
  accessToken: string | null
  refreshToken: string | null
  user: UserSummary | null
  setAuth: (payload: AuthResponse) => void
  setUser: (user: UserSummary) => void
  clearAuth: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      refreshToken: null,
      user: null,
      setAuth: (payload) =>
        set({
          accessToken: payload.accessToken,
          refreshToken: payload.refreshToken,
          user: payload.user,
        }),
      setUser: (user) => set({ user }),
      clearAuth: () =>
        set({
          accessToken: null,
          refreshToken: null,
          user: null,
        }),
    }),
    {
      name: 'petcare-auth',
      storage: createJSONStorage(() => safeStorage),
    },
  ),
)
