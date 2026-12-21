import { describe, expect, it } from 'vitest'
import { formatDateTimeVi } from './commerce'

describe('formatDateTimeVi', () => {
  it('formats ISO timestamps in Asia/Ho_Chi_Minh timezone (UTC+7)', () => {
    const formatted = formatDateTimeVi('2026-12-20T02:30:00Z')
    expect(formatted).toContain('09:30')
    expect(formatted).toContain('20/12/26')
  })
})
