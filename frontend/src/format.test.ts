import { describe, expect, it } from 'vitest'
import { maxRedeemablePoints, money, parseExpiry } from './format'

describe('format helpers', () => {
  it('formats money in USD', () => {
    expect(money(11.99)).toBe('$11.99')
  })

  it('caps redeemable points at 50% of subtotal and at the balance', () => {
    expect(maxRedeemablePoints(16.99, 100)).toBe(84)
    expect(maxRedeemablePoints(100, 30)).toBe(30)
  })

  it('parses card expiry', () => {
    expect(parseExpiry('12/30')).toEqual({ month: 12, year: 2030 })
    expect(parseExpiry('1 / 2031')).toEqual({ month: 1, year: 2031 })
    expect(parseExpiry('13/30')).toBeNull()
    expect(parseExpiry('abc')).toBeNull()
  })
})
