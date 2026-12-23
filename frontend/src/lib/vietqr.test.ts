import { describe, expect, it } from 'vitest'
import { buildVietQrImageUrl, stripVietnameseForVietQr, VIETQR_BANKS } from './vietqr'

describe('vietqr helper', () => {
  it('provides curated Vietnamese banks with 6-digit NAPAS BIN codes', () => {
    expect(VIETQR_BANKS.length).toBeGreaterThanOrEqual(21)
    for (const bank of VIETQR_BANKS) {
      expect(bank.code).toMatch(/^\d{6}$/)
      expect(bank.shortName.length).toBeGreaterThan(0)
      expect(bank.name.length).toBeGreaterThan(0)
    }

    const vcb = VIETQR_BANKS.find((b) => b.shortName === 'Vietcombank')
    const mb = VIETQR_BANKS.find((b) => b.shortName === 'MB Bank')
    const cake = VIETQR_BANKS.find((b) => b.shortName === 'CAKE')
    expect(vcb?.code).toBe('970436')
    expect(mb?.code).toBe('970422')
    expect(cake?.code).toBe('546034')
  })

  it('strips Vietnamese diacritics and converts đ/Đ to d/D', () => {
    expect(stripVietnameseForVietQr('Nguyễn Văn Đạt')).toBe('Nguyen Van Dat')
    expect(stripVietnameseForVietQr('Đặng Thị Ánh Hồng')).toBe('Dang Thi Anh Hong')
    expect(stripVietnameseForVietQr('Hoàn tiền đơn hàng #MP-01')).toBe('Hoan tien don hang #MP-01')
  })

  it('builds encoded compact2 VietQR image URL with clamped integer amount', () => {
    const url = buildVietQrImageUrl({
      bankCode: '970436',
      accountNumber: '0123456789',
      accountName: 'Nguyễn Văn Đạt',
      amount: 560000.4,
      addInfo: 'HOAN TIEN MP20261219REF02',
    })

    expect(url).toBe(
      'https://img.vietqr.io/image/970436-0123456789-compact2.png?amount=560000&addInfo=HOAN%20TIEN%20MP20261219REF02&accountName=Nguyen%20Van%20Dat',
    )

    const zeroAmountUrl = buildVietQrImageUrl({
      bankCode: '970422',
      accountNumber: '99998888',
      accountName: 'Trần Bình',
      amount: -500,
      addInfo: 'HOAN TIEN ĐẶC BIỆT',
    })
    expect(zeroAmountUrl).toContain('amount=0')
    expect(zeroAmountUrl).toContain('addInfo=HOAN%20TIEN%20DAC%20BIET')
    expect(zeroAmountUrl).toContain('accountName=Tran%20Binh')
  })
})
