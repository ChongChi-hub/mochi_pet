import { describe, expect, it, vi } from 'vitest'
import type { OrderDetailResponse } from '../types/commerce'
import { buildPdfFromJpegBytes, buildReceiptHtml, printOrderInvoice } from './invoicePdf'

const SAMPLE_ORDER: OrderDetailResponse = {
  id: 901,
  code: 'ORD-20261226-POS1',
  status: 'COMPLETED',
  paymentMethod: 'CASH',
  paymentStatus: 'PAID',
  subtotal: 360000,
  shippingFee: 0,
  discount: 20000,
  memberDiscount: 10000,
  memberTier: 'SILVER',
  voucherCode: 'MOCHI20K',
  total: 330000,
  receiverName: 'Nguyễn Minh An',
  receiverPhone: '0901234567',
  shippingAddress: 'Mua trực tiếp tại quầy Mochi Pet',
  branchName: 'Mochi Pet Quận 1',
  orderChannel: 'POS',
  note: null,
  canCancel: false,
  latestPaymentId: 77,
  latestPaymentTxnRef: 'POS-901',
  latestPaymentStatus: 'SUCCESS',
  items: [
    {
      id: 1,
      variantId: 501,
      productName: 'Hạt Royal Canin Poodle',
      variantName: 'Túi 1.5kg',
      sku: 'RC-POODLE-15',
      unitPrice: 180000,
      quantity: 2,
      lineTotal: 360000,
    },
  ],
  createdAt: '2026-12-26T08:30:00Z',
  updatedAt: '2026-12-26T08:30:00Z',
}

describe('invoicePdf', () => {
  it('builds escaped printable HTML receipt with customer, items, discounts, and cash change', () => {
    const html = buildReceiptHtml(SAMPLE_ORDER, {
      cashReceived: 400000,
      changeAmount: 70000,
    })

    expect(html).toContain('MOCHI PET SHOP &amp; SPA')
    expect(html).toContain('Mochi Pet Quận 1')
    expect(html).toContain('ORD-20261226-POS1')
    expect(html).toContain('Nguyễn Minh An')
    expect(html).toContain('Hạt Royal Canin Poodle')
    expect(html).toContain('MOCHI20K')
    expect(html).toContain('Tiền khách đưa')
    expect(html).toContain('Tiền thối lại')
  })

  it('builds valid PDF 1.4 header, DCTDecode image stream, and %%EOF trailer', () => {
    const fakeJpeg = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0xff, 0xd9])
    const pdf = buildPdfFromJpegBytes(fakeJpeg, 1000, 800)
    const text = new TextDecoder('latin1').decode(pdf)

    expect(text.startsWith('%PDF-1.4\n')).toBe(true)
    expect(text).toContain('/Subtype /Image')
    expect(text).toContain('/Filter /DCTDecode')
    expect(text).toContain('/Width 1000 /Height 800')
    expect(text.trimEnd().endsWith('%%EOF')).toBe(true)
  })

  it('creates hidden print iframe and triggers print on contentWindow', () => {
    vi.useFakeTimers()
    const printSpy = vi.fn()
    const focusSpy = vi.fn()
    const originalCreateElement = document.createElement.bind(document)
    vi.spyOn(document, 'createElement').mockImplementation((tagName: string) => {
      const el = originalCreateElement(tagName)
      if (tagName.toLowerCase() === 'iframe') {
        Object.defineProperty(el, 'contentWindow', {
          value: {
            document: { open: vi.fn(), write: vi.fn(), close: vi.fn() },
            focus: focusSpy,
            print: printSpy,
            onafterprint: null,
          },
        })
      }
      return el
    })

    printOrderInvoice(SAMPLE_ORDER)
    vi.advanceTimersByTime(150)

    expect(focusSpy).toHaveBeenCalledTimes(1)
    expect(printSpy).toHaveBeenCalledTimes(1)
    vi.useRealTimers()
    vi.restoreAllMocks()
  })
})
