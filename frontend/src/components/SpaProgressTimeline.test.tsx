import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import type { BookingProgress } from '../types/booking'
import { isSafeProgressMediaUrl, SpaProgressTimeline } from './SpaProgressTimeline'

describe('SpaProgressTimeline', () => {
  afterEach(() => {
    cleanup()
  })

  it('validates safe media URLs and blocks javascript:/protocol-relative URLs', () => {
    expect(isSafeProgressMediaUrl('https://res.cloudinary.com/demo/image/upload/a.jpg')).toBe(true)
    expect(isSafeProgressMediaUrl('http://localhost:8080/uploads/a.jpg')).toBe(true)
    expect(isSafeProgressMediaUrl('/uploads/a.jpg')).toBe(true)
    expect(isSafeProgressMediaUrl('javascript:alert(1)')).toBe(false)
    expect(isSafeProgressMediaUrl('//evil.example/a.png')).toBe(false)
    expect(isSafeProgressMediaUrl('')).toBe(false)
    expect(isSafeProgressMediaUrl(null)).toBe(false)
  })

  it('renders 5 milestones, blocks unsafe photo URL, and renders safe clickable photo', () => {
    const steps: BookingProgress[] = [
      {
        id: 1,
        bookingCode: 'BK-001',
        step: 'CHECKED_IN',
        note: 'Đã nhận bé',
        mediaUrl: 'javascript:alert(1)',
        updatedById: 2,
        updatedByName: 'Lễ tân An',
        createdAt: '2026-12-20T02:00:00Z',
      },
      {
        id: 2,
        bookingCode: 'BK-001',
        step: 'BATHING',
        note: 'Tắm sạch sẽ',
        mediaUrl: 'https://res.cloudinary.com/demo/image/upload/bath.jpg',
        updatedById: 3,
        updatedByName: 'Groomer Bảo',
        createdAt: '2026-12-20T02:15:00Z',
      },
    ]

    render(<SpaProgressTimeline steps={steps} realtimeConnected />)

    expect(screen.getByText('Trực tiếp')).toBeTruthy()
    expect(screen.getByText('Đã check-in')).toBeTruthy()
    expect(screen.getByText('Tắm & Vệ sinh')).toBeTruthy()
    expect(screen.getByText('Sấy khô & Tạo phồng')).toBeTruthy()
    expect(screen.getByText('Cắt tỉa & Chăm sóc')).toBeTruthy()
    expect(screen.getByText('Hoàn tất Spa')).toBeTruthy()

    const images = screen.getAllByRole('img')
    expect(images).toHaveLength(1)
    expect((images[0] as HTMLImageElement).src).toBe(
      'https://res.cloudinary.com/demo/image/upload/bath.jpg',
    )
    const link = screen.getByRole('link', { name: /Xem ảnh kích thước đầy đủ/i })
    expect(link.getAttribute('href')).toBe('https://res.cloudinary.com/demo/image/upload/bath.jpg')
  })
})
