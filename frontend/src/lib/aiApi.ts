import { api } from './api'
import type { ApiResponse } from '../types/auth'

export interface AssistantTurnPayload {
  role: 'user' | 'assistant'
  content: string
}

export interface AssistantActionLink {
  label: string
  path: string
}

export interface AssistantChatResponse {
  reply: string
  mode: 'GEMINI' | 'FALLBACK'
  model: string
  suggestedLinks: AssistantActionLink[]
}

export interface AssistantStatusResponse {
  geminiConfigured: boolean
  model: string
}

/**
 * Client API for Mochi Pet's grounded Gemini AI Assistant.
 */
export const aiApi = {
  async getStatus(): Promise<AssistantStatusResponse> {
    const res = await api.get<ApiResponse<AssistantStatusResponse>>('/ai/status')
    return res.data.data
  },

  async chat(
    message: string,
    history: AssistantTurnPayload[] = [],
  ): Promise<AssistantChatResponse> {
    const res = await api.post<ApiResponse<AssistantChatResponse>>('/ai/chat', {
      message,
      history,
    })
    return res.data.data
  },
}
