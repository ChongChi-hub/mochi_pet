export interface VietQrBank {
  code: string
  shortName: string
  name: string
}

/**
 * Curated list of major Vietnamese banks with exact 6-digit NAPAS BIN codes supported by VietQR.
 */
export const VIETQR_BANKS: readonly VietQrBank[] = [
  { code: '970436', shortName: 'Vietcombank', name: 'Ngân hàng TMCP Ngoại thương Việt Nam' },
  { code: '970407', shortName: 'Techcombank', name: 'Ngân hàng TMCP Kỹ thương Việt Nam' },
  { code: '970422', shortName: 'MB Bank', name: 'Ngân hàng TMCP Quân đội' },
  { code: '970415', shortName: 'VietinBank', name: 'Ngân hàng TMCP Công thương Việt Nam' },
  { code: '970418', shortName: 'BIDV', name: 'Ngân hàng TMCP Đầu tư và Phát triển Việt Nam' },
  { code: '970416', shortName: 'ACB', name: 'Ngân hàng TMCP Á Châu' },
  { code: '970432', shortName: 'VPBank', name: 'Ngân hàng TMCP Việt Nam Thịnh Vượng' },
  { code: '970423', shortName: 'TPBank', name: 'Ngân hàng TMCP Tiên Phong' },
  { code: '970403', shortName: 'Sacombank', name: 'Ngân hàng TMCP Sài Gòn Thương Tín' },
  { code: '970441', shortName: 'VIB', name: 'Ngân hàng TMCP Quốc tế Việt Nam' },
  { code: '970443', shortName: 'SHB', name: 'Ngân hàng TMCP Sài Gòn - Hà Nội' },
  { code: '970426', shortName: 'MSB', name: 'Ngân hàng TMCP Hàng Hải Việt Nam' },
  { code: '970437', shortName: 'HDBank', name: 'Ngân hàng TMCP Phát triển TP. Hồ Chí Minh' },
  { code: '970448', shortName: 'OCB', name: 'Ngân hàng TMCP Phương Đông' },
  { code: '970431', shortName: 'Eximbank', name: 'Ngân hàng TMCP Xuất Nhập khẩu Việt Nam' },
  { code: '970449', shortName: 'LPBank', name: 'Ngân hàng TMCP Lộc Phát Việt Nam' },
  { code: '970440', shortName: 'SeABank', name: 'Ngân hàng TMCP Đông Nam Á' },
  { code: '970405', shortName: 'Agribank', name: 'Ngân hàng Nông nghiệp và Phát triển Nông thôn Việt Nam' },
  { code: '546034', shortName: 'CAKE', name: 'Ngân hàng số CAKE by VPBank' },
  { code: '963388', shortName: 'Timo', name: 'Ngân hàng số Timo by BVBank' },
  { code: '970424', shortName: 'Shinhan Bank', name: 'Ngân hàng TNHH MTV Shinhan Việt Nam' },
] as const

/**
 * Strips Vietnamese diacritics and maps đ/Đ -> d/D for VietQR query parameters.
 */
export function stripVietnameseForVietQr(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .trim()
}

export interface BuildVietQrImageUrlParams {
  bankCode: string
  accountNumber: string
  accountName: string
  amount: number
  addInfo: string
}

/**
 * Generates an img.vietqr.io compact2 QR image URL for manual refund transfers.
 */
export function buildVietQrImageUrl({
  bankCode,
  accountNumber,
  accountName,
  amount,
  addInfo,
}: BuildVietQrImageUrlParams): string {
  const cleanAddInfo = stripVietnameseForVietQr(addInfo)
  const cleanAccountName = stripVietnameseForVietQr(accountName)
  const normalizedAmount = Number.isFinite(amount) ? Math.max(0, Math.round(amount)) : 0

  return `https://img.vietqr.io/image/${encodeURIComponent(bankCode.trim())}-${encodeURIComponent(accountNumber.trim())}-compact2.png?amount=${normalizedAmount}&addInfo=${encodeURIComponent(cleanAddInfo)}&accountName=${encodeURIComponent(cleanAccountName)}`
}
