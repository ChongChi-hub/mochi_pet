import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type {
  UploadContentType,
  UploadFolder,
  UploadSignRequest,
  UploadSignResponse,
} from '../types/pet'

export type { UploadFolder }

const ALLOWED_IMAGE_TYPES = new Set<UploadContentType>([
  'image/jpeg',
  'image/png',
  'image/webp',
])

export const MAX_UPLOAD_SIZE_BYTES = 5 * 1024 * 1024

interface CloudinaryUploadResult {
  secure_url?: string
  error?: { message?: string }
}

/**
 * Validates image MIME type and size locally before requesting a signed upload token.
 */
export function validateImageFile(file: File): UploadContentType {
  const mime = file.type.toLowerCase() as UploadContentType
  if (!ALLOWED_IMAGE_TYPES.has(mime)) {
    throw new Error('Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WebP.')
  }
  if (file.size <= 0 || file.size > MAX_UPLOAD_SIZE_BYTES) {
    throw new Error('Dung lượng ảnh phải lớn hơn 0 và không vượt quá 5MB.')
  }
  return mime
}

/**
 * Direct Cloudinary signed upload client backed by `/api/v1/uploads/sign`.
 */
export const uploadApi = {
  async signUpload(payload: UploadSignRequest): Promise<UploadSignResponse> {
    const res = await api.post<ApiResponse<UploadSignResponse>>('/uploads/sign', payload)
    return res.data.data
  },

  async uploadImage(file: File, folder: UploadFolder): Promise<string> {
    const contentType = validateImageFile(file)
    const signed = await uploadApi.signUpload({
      folder,
      contentType,
      fileSizeBytes: file.size,
    })

    const formData = new FormData()
    formData.append('file', file)
    formData.append('api_key', signed.apiKey)
    formData.append('timestamp', String(signed.timestamp))
    formData.append('signature', signed.signature)
    formData.append('folder', signed.folder)

    const response = await fetch(signed.uploadUrl, {
      method: 'POST',
      body: formData,
    })

    let body: CloudinaryUploadResult | null = null
    try {
      body = (await response.json()) as CloudinaryUploadResult
    } catch {
      body = null
    }

    if (!response.ok || !body?.secure_url) {
      const reason = body?.error?.message
      throw new Error(
        reason
          ? `Tải ảnh lên Cloudinary thất bại (${reason}). Bạn có thể dùng ô nhập URL HTTPS trực tiếp bên dưới.`
          : 'Tải ảnh lên Cloudinary thất bại. Nếu đang dùng cấu hình demo-cloud, vui lòng nhập URL HTTPS trực tiếp.',
      )
    }

    return body.secure_url
  },
}
