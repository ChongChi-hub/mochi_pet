import { formatVnd } from '../types/catalog'
import {
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_LABELS,
  type OrderDetailResponse,
} from '../types/commerce'
import { MEMBERSHIP_TIER_LABELS } from '../types/auth'

export interface InvoiceCashDetails {
  cashReceived?: number | null
  changeAmount?: number | null
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function formatInvoiceDateTime(iso: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return iso
  return new Intl.DateTimeFormat('vi-VN', {
    timeZone: 'Asia/Ho_Chi_Minh',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

/**
 * Generates an A5 / thermal-ready HTML receipt document with Vietnamese formatting for printing.
 */
export function buildReceiptHtml(
  order: OrderDetailResponse,
  cashDetails?: InvoiceCashDetails,
): string {
  const branchText = order.branchName || 'Cửa hàng chính Mochi Pet'
  const channelText =
    order.orderChannel === 'POS' ? 'Bán hàng tại quầy (POS)' : 'Đơn hàng trực tuyến'
  const itemsRows = order.items
    .map(
      (item, idx) => `
      <tr>
        <td style="padding:6px 4px;border-bottom:1px solid #e5e7eb;text-align:center;">${idx + 1}</td>
        <td style="padding:6px 4px;border-bottom:1px solid #e5e7eb;">
          <div style="font-weight:600;color:#111827;">${escapeHtml(item.productName)}</div>
          <div style="font-size:11px;color:#4b5563;">${escapeHtml(item.variantName)} (${escapeHtml(item.sku)})</div>
        </td>
        <td style="padding:6px 4px;border-bottom:1px solid #e5e7eb;text-align:right;">${item.quantity}</td>
        <td style="padding:6px 4px;border-bottom:1px solid #e5e7eb;text-align:right;">${escapeHtml(formatVnd(item.unitPrice))}</td>
        <td style="padding:6px 4px;border-bottom:1px solid #e5e7eb;text-align:right;font-weight:600;">${escapeHtml(formatVnd(item.lineTotal))}</td>
      </tr>`,
    )
    .join('')

  const memberDiscountRow =
    (order.memberDiscount ?? 0) > 0
      ? `<div class="sum-row"><span>Ưu đãi thành viên${order.memberTier ? ` (${escapeHtml(MEMBERSHIP_TIER_LABELS[order.memberTier])})` : ''}</span><span>-${escapeHtml(formatVnd(order.memberDiscount ?? 0))}</span></div>`
      : ''

  const voucherRow =
    order.discount > 0
      ? `<div class="sum-row"><span>Giảm giá đơn hàng${order.voucherCode ? ` (${escapeHtml(order.voucherCode)})` : ''}</span><span>-${escapeHtml(formatVnd(order.discount))}</span></div>`
      : ''

  const shippingRow =
    order.shippingFee > 0
      ? `<div class="sum-row"><span>Phí vận chuyển</span><span>${escapeHtml(formatVnd(order.shippingFee))}</span></div>`
      : ''

  const shippingDiscountRow =
    (order.shippingDiscount ?? 0) > 0
      ? `<div class="sum-row"><span>Giảm phí vận chuyển</span><span>-${escapeHtml(formatVnd(order.shippingDiscount ?? 0))}</span></div>`
      : ''

  const cashRows =
    order.paymentMethod === 'CASH' &&
    cashDetails?.cashReceived != null &&
    cashDetails.cashReceived > 0
      ? `
        <div class="sum-row"><span>Tiền khách đưa</span><span>${escapeHtml(formatVnd(cashDetails.cashReceived))}</span></div>
        <div class="sum-row"><span>Tiền thối lại</span><span>${escapeHtml(formatVnd(Math.max(0, cashDetails.changeAmount ?? 0)))}</span></div>`
      : ''

  return `<!doctype html>
<html lang="vi">
  <head>
    <meta charset="UTF-8" />
    <title>Hóa đơn ${escapeHtml(order.code)} - Mochi Pet</title>
    <style>
      @page { size: auto; margin: 12mm; }
      body { font-family: 'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; color: #111827; margin: 0; padding: 16px; background: #fff; }
      .receipt { max-width: 680px; margin: 0 auto; border: 1px solid #d1d5db; border-radius: 12px; padding: 24px; }
      .header { text-align: center; border-bottom: 2px dashed #d1d5db; padding-bottom: 14px; margin-bottom: 16px; }
      .brand { font-size: 20px; font-weight: 800; color: #0B6B6A; margin: 0; }
      .sub { font-size: 12px; color: #4b5563; margin: 4px 0 0; }
      .meta { display: grid; grid-template-columns: 1fr 1fr; gap: 6px 16px; font-size: 12px; margin-bottom: 16px; }
      table { width: 100%; border-collapse: collapse; font-size: 12px; margin-bottom: 16px; }
      th { background: #f3f4f6; padding: 8px 4px; text-align: left; font-weight: 700; border-bottom: 1px solid #d1d5db; }
      .sum { border-top: 2px dashed #d1d5db; padding-top: 12px; font-size: 13px; }
      .sum-row { display: flex; justify-content: space-between; margin-bottom: 6px; color: #374151; }
      .total-row { display: flex; justify-content: space-between; margin-top: 8px; padding-top: 8px; border-top: 1px solid #d1d5db; font-size: 16px; font-weight: 800; color: #0B6B6A; }
      .footer { margin-top: 18px; text-align: center; font-size: 11px; color: #6b7280; border-top: 1px solid #e5e7eb; padding-top: 12px; }
      @media print {
        body { padding: 0; }
        .receipt { border: none; padding: 0; max-width: 100%; }
      }
    </style>
  </head>
  <body>
    <div class="receipt">
      <div class="header">
        <h1 class="brand">MOCHI PET SHOP &amp; SPA</h1>
        <p class="sub">${escapeHtml(branchText)} · ${escapeHtml(channelText)}</p>
        <p class="sub" style="font-weight:700;color:#111827;margin-top:8px;">HÓA ĐƠN BÁN HÀNG</p>
      </div>
      <div class="meta">
        <div><strong>Mã hóa đơn:</strong> ${escapeHtml(order.code)}</div>
        <div><strong>Ngày tạo:</strong> ${escapeHtml(formatInvoiceDateTime(order.createdAt))}</div>
        <div><strong>Khách hàng:</strong> ${escapeHtml(order.receiverName)}</div>
        <div><strong>SĐT:</strong> ${escapeHtml(order.receiverPhone)}</div>
        <div><strong>Thanh toán:</strong> ${escapeHtml(PAYMENT_METHOD_LABELS[order.paymentMethod])}</div>
        <div><strong>Trạng thái:</strong> ${escapeHtml(ORDER_STATUS_LABELS[order.status])} (${escapeHtml(PAYMENT_STATUS_LABELS[order.paymentStatus])})</div>
      </div>
      <table>
        <thead>
          <tr>
            <th style="text-align:center;width:36px;">STT</th>
            <th>Sản phẩm</th>
            <th style="text-align:right;width:44px;">SL</th>
            <th style="text-align:right;width:100px;">Đơn giá</th>
            <th style="text-align:right;width:110px;">Thành tiền</th>
          </tr>
        </thead>
        <tbody>${itemsRows}</tbody>
      </table>
      <div class="sum">
        <div class="sum-row"><span>Tạm tính</span><span>${escapeHtml(formatVnd(order.subtotal))}</span></div>
        ${shippingRow}
        ${memberDiscountRow}
        ${voucherRow}
        ${shippingDiscountRow}
        <div class="total-row"><span>TỔNG THANH TOÁN</span><span>${escapeHtml(formatVnd(order.total))}</span></div>
        ${cashRows}
      </div>
      <div class="footer">
        <p style="margin:0;">Cảm ơn quý khách đã tin tưởng mua sắm tại Mochi Pet!</p>
        ${order.latestPaymentTxnRef ? `<p style="margin:4px 0 0;">Mã tham chiếu GD: ${escapeHtml(order.latestPaymentTxnRef)}</p>` : ''}
      </div>
    </div>
  </body>
</html>`
}

/**
 * Opens an isolated print iframe with the formatted receipt and invokes browser print.
 */
export function printOrderInvoice(
  order: OrderDetailResponse,
  cashDetails?: InvoiceCashDetails,
): void {
  if (typeof document === 'undefined') return

  const html = buildReceiptHtml(order, cashDetails)
  const iframe = document.createElement('iframe')
  iframe.setAttribute('aria-hidden', 'true')
  iframe.style.position = 'fixed'
  iframe.style.right = '0'
  iframe.style.bottom = '0'
  iframe.style.width = '0'
  iframe.style.height = '0'
  iframe.style.border = '0'
  document.body.appendChild(iframe)

  const doc = iframe.contentDocument ?? iframe.contentWindow?.document
  if (!doc || !iframe.contentWindow) {
    iframe.remove()
    return
  }

  doc.open()
  doc.write(html)
  doc.close()

  const cleanup = () => {
    window.setTimeout(() => {
      iframe.remove()
    }, 300)
  }

  const win = iframe.contentWindow
  win.onafterprint = cleanup
  window.setTimeout(() => {
    win.focus()
    win.print()
    cleanup()
  }, 120)
}

function asciiBytes(str: string): Uint8Array {
  const bytes = new Uint8Array(str.length)
  for (let i = 0; i < str.length; i++) {
    bytes[i] = str.charCodeAt(i) & 0xff
  }
  return bytes
}

function concatUint8Arrays(chunks: Uint8Array[]): Uint8Array {
  const totalLen = chunks.reduce((sum, c) => sum + c.length, 0)
  const out = new Uint8Array(totalLen)
  let offset = 0
  for (const chunk of chunks) {
    out.set(chunk, offset)
    offset += chunk.length
  }
  return out
}

/**
 * Packages a JPEG raster image into a standards-compliant single-page PDF 1.4 binary.
 */
export function buildPdfFromJpegBytes(
  jpegBytes: Uint8Array,
  pixelWidth: number,
  pixelHeight: number,
): Uint8Array {
  const pageWidthPt = 420
  const pageHeightPt = Math.max(260, Math.round((pixelHeight / pixelWidth) * pageWidthPt))

  const parts: Uint8Array[] = []
  const offsets: number[] = []
  let cursor = 0

  const pushBytes = (bytes: Uint8Array) => {
    parts.push(bytes)
    cursor += bytes.length
  }
  const pushStr = (s: string) => pushBytes(asciiBytes(s))
  const startObject = (objNum: number) => {
    offsets[objNum] = cursor
    pushStr(`${objNum} 0 obj\n`)
  }

  pushStr('%PDF-1.4\n')

  startObject(1)
  pushStr('<< /Type /Catalog /Pages 2 0 R >>\nendobj\n')

  startObject(2)
  pushStr('<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n')

  startObject(3)
  pushStr(
    `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageWidthPt} ${pageHeightPt}] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n`,
  )

  startObject(4)
  pushStr(
    `<< /Type /XObject /Subtype /Image /Width ${pixelWidth} /Height ${pixelHeight} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.length} >>\nstream\n`,
  )
  pushBytes(jpegBytes)
  pushStr('\nendstream\nendobj\n')

  const drawStream = `q\n${pageWidthPt} 0 0 ${pageHeightPt} 0 0 cm\n/Im0 Do\nQ\n`
  startObject(5)
  pushStr(`<< /Length ${drawStream.length} >>\nstream\n${drawStream}endstream\nendobj\n`)

  const xrefOffset = cursor
  pushStr('xref\n0 6\n0000000000 65535 f \n')
  for (let i = 1; i <= 5; i++) {
    pushStr(`${String(offsets[i]).padStart(10, '0')} 00000 n \n`)
  }
  pushStr(`trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`)

  return concatUint8Arrays(parts)
}

function wrapCanvasText(
  ctx: CanvasRenderingContext2D,
  text: string,
  maxWidth: number,
): string[] {
  const words = text.split(/\s+/).filter(Boolean)
  if (words.length === 0) return ['']
  const lines: string[] = []
  let current = words[0]
  for (let i = 1; i < words.length; i++) {
    const candidate = `${current} ${words[i]}`
    if (ctx.measureText(candidate).width <= maxWidth) {
      current = candidate
    } else {
      lines.push(current)
      current = words[i]
    }
  }
  lines.push(current)
  return lines
}

function renderReceiptToJpegBytes(
  order: OrderDetailResponse,
  cashDetails?: InvoiceCashDetails,
): { bytes: Uint8Array; width: number; height: number } | null {
  const canvas = document.createElement('canvas')
  const width = 1000
  const paddingX = 64
  const contentWidth = width - paddingX * 2
  const tempCtx = canvas.getContext('2d')
  if (!tempCtx) return null

  tempCtx.font = '600 22px "Be Vietnam Pro", system-ui, sans-serif'
  const preparedItems = order.items.map((item) => {
    const titleLines = wrapCanvasText(tempCtx, `${item.productName} (${item.variantName})`, 460)
    return { item, titleLines }
  })

  const extraLinesCount =
    ((order.memberDiscount ?? 0) > 0 ? 1 : 0) +
    (order.discount > 0 ? 1 : 0) +
    (order.shippingFee > 0 ? 1 : 0) +
    ((order.shippingDiscount ?? 0) > 0 ? 1 : 0) +
    (order.paymentMethod === 'CASH' && (cashDetails?.cashReceived ?? 0) > 0 ? 2 : 0)

  const itemsBlockHeight = preparedItems.reduce(
    (sum, entry) => sum + 36 + entry.titleLines.length * 28,
    0,
  )
  const height = Math.max(760, 440 + itemsBlockHeight + extraLinesCount * 36)

  canvas.width = width
  canvas.height = height
  const ctx = canvas.getContext('2d')
  if (!ctx) return null

  ctx.fillStyle = '#FFFFFF'
  ctx.fillRect(0, 0, width, height)

  let y = 64
  ctx.textAlign = 'center'
  ctx.fillStyle = '#0B6B6A'
  ctx.font = 'bold 34px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.fillText('MOCHI PET SHOP & SPA', width / 2, y)

  y += 34
  ctx.fillStyle = '#4A636C'
  ctx.font = '500 20px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.fillText(
    `${order.branchName || 'Cửa hàng chính Mochi Pet'} · ${order.orderChannel === 'POS' ? 'Bán tại quầy' : 'Online'}`,
    width / 2,
    y,
  )

  y += 40
  ctx.fillStyle = '#12303A'
  ctx.font = 'bold 26px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.fillText('HÓA ĐƠN BÁN HÀNG', width / 2, y)

  y += 24
  ctx.strokeStyle = '#CBD5E1'
  ctx.setLineDash([8, 6])
  ctx.beginPath()
  ctx.moveTo(paddingX, y)
  ctx.lineTo(width - paddingX, y)
  ctx.stroke()
  ctx.setLineDash([])

  y += 38
  ctx.textAlign = 'left'
  ctx.font = '600 20px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.fillStyle = '#12303A'
  ctx.fillText(`Mã hóa đơn: ${order.code}`, paddingX, y)
  ctx.textAlign = 'right'
  ctx.fillText(`Ngày: ${formatInvoiceDateTime(order.createdAt)}`, width - paddingX, y)

  y += 32
  ctx.textAlign = 'left'
  ctx.fillText(`Khách hàng: ${order.receiverName} (${order.receiverPhone})`, paddingX, y)
  ctx.textAlign = 'right'
  ctx.fillText(PAYMENT_METHOD_LABELS[order.paymentMethod], width - paddingX, y)

  y += 32
  ctx.fillStyle = '#E2E8F0'
  ctx.fillRect(paddingX, y, contentWidth, 42)
  ctx.fillStyle = '#12303A'
  ctx.font = 'bold 19px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.textAlign = 'left'
  ctx.fillText('Sản phẩm', paddingX + 12, y + 28)
  ctx.textAlign = 'right'
  ctx.fillText('SL', paddingX + 590, y + 28)
  ctx.fillText('Đơn giá', paddingX + 730, y + 28)
  ctx.fillText('Thành tiền', width - paddingX - 12, y + 28)

  y += 66
  for (const { item, titleLines } of preparedItems) {
    ctx.font = '600 21px "Be Vietnam Pro", system-ui, sans-serif'
    ctx.fillStyle = '#12303A'
    titleLines.forEach((line, idx) => {
      ctx.textAlign = 'left'
      ctx.fillText(line, paddingX + 12, y + idx * 28)
    })

    ctx.textAlign = 'right'
    ctx.fillText(String(item.quantity), paddingX + 590, y)
    ctx.fillText(formatVnd(item.unitPrice), paddingX + 730, y)
    ctx.font = 'bold 21px "Be Vietnam Pro", system-ui, sans-serif'
    ctx.fillText(formatVnd(item.lineTotal), width - paddingX - 12, y)

    y += titleLines.length * 28 + 10
    ctx.font = '400 17px "Be Vietnam Pro", system-ui, sans-serif'
    ctx.fillStyle = '#64748B'
    ctx.textAlign = 'left'
    ctx.fillText(`SKU: ${item.sku}`, paddingX + 12, y)
    y += 22

    ctx.strokeStyle = '#E2E8F0'
    ctx.beginPath()
    ctx.moveTo(paddingX, y)
    ctx.lineTo(width - paddingX, y)
    ctx.stroke()
    y += 28
  }

  y += 10
  const drawSummaryLine = (label: string, val: string, bold = false, color = '#12303A') => {
    ctx.font = `${bold ? 'bold 26px' : '600 20px'} "Be Vietnam Pro", system-ui, sans-serif`
    ctx.fillStyle = color
    ctx.textAlign = 'left'
    ctx.fillText(label, paddingX, y)
    ctx.textAlign = 'right'
    ctx.fillText(val, width - paddingX, y)
    y += bold ? 42 : 34
  }

  drawSummaryLine('Tạm tính', formatVnd(order.subtotal))
  if (order.shippingFee > 0) drawSummaryLine('Phí vận chuyển', formatVnd(order.shippingFee))
  if ((order.memberDiscount ?? 0) > 0) {
    drawSummaryLine(
      'Ưu đãi thành viên',
      `-${formatVnd(order.memberDiscount ?? 0)}`,
      false,
      '#0B6B6A',
    )
  }
  if (order.discount > 0) {
    drawSummaryLine('Giảm giá đơn hàng', `-${formatVnd(order.discount)}`, false, '#0B6B6A')
  }
  if ((order.shippingDiscount ?? 0) > 0) {
    drawSummaryLine(
      'Giảm phí vận chuyển',
      `-${formatVnd(order.shippingDiscount ?? 0)}`,
      false,
      '#0B6B6A',
    )
  }

  ctx.strokeStyle = '#94A3B8'
  ctx.beginPath()
  ctx.moveTo(paddingX, y - 16)
  ctx.lineTo(width - paddingX, y - 16)
  ctx.stroke()

  drawSummaryLine('TỔNG THANH TOÁN', formatVnd(order.total), true, '#0B6B6A')

  if (
    order.paymentMethod === 'CASH' &&
    cashDetails?.cashReceived != null &&
    cashDetails.cashReceived > 0
  ) {
    drawSummaryLine('Tiền khách đưa', formatVnd(cashDetails.cashReceived))
    drawSummaryLine('Tiền thối lại', formatVnd(Math.max(0, cashDetails.changeAmount ?? 0)))
  }

  y += 20
  ctx.textAlign = 'center'
  ctx.fillStyle = '#64748B'
  ctx.font = '500 18px "Be Vietnam Pro", system-ui, sans-serif'
  ctx.fillText('Cảm ơn quý khách đã tin tưởng mua sắm tại Mochi Pet!', width / 2, y)

  const dataUrl = canvas.toDataURL('image/jpeg', 0.94)
  const base64 = dataUrl.split(',')[1]
  if (!base64) return null
  const binStr = atob(base64)
  const bytes = new Uint8Array(binStr.length)
  for (let i = 0; i < binStr.length; i++) {
    bytes[i] = binStr.charCodeAt(i)
  }
  return { bytes, width, height }
}

/**
 * Generates a downloadable Vietnamese PDF invoice (`hoa-don-<CODE>.pdf`).
 */
export function downloadOrderInvoicePdf(
  order: OrderDetailResponse,
  cashDetails?: InvoiceCashDetails,
): boolean {
  if (typeof document === 'undefined') return false

  const rendered = renderReceiptToJpegBytes(order, cashDetails)
  if (!rendered) {
    return false
  }

  const pdfBytes = buildPdfFromJpegBytes(rendered.bytes, rendered.width, rendered.height)
  const blobBuffer = new ArrayBuffer(pdfBytes.byteLength)
  new Uint8Array(blobBuffer).set(pdfBytes)
  const blob = new Blob([blobBuffer], { type: 'application/pdf' })
  const url = URL.createObjectURL(blob)

  const link = document.createElement('a')
  link.href = url
  link.download = `hoa-don-${order.code}.pdf`
  document.body.appendChild(link)
  link.click()
  link.remove()

  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  return true
}
