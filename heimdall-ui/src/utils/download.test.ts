import { describe, expect, it } from 'vitest'
import { timestampedName, toCsv } from './download'

describe('toCsv', () => {
  it('joins headers and rows', () => {
    expect(toCsv(['a', 'b'], [[1, 'x'], [2, 'y']])).toBe('a,b\n1,x\n2,y')
  })

  it('quotes separators, quotes and line breaks (RFC 4180)', () => {
    expect(toCsv(['v'], [['a,b'], ['say "hi"'], ['two\nlines']]))
      .toBe('v\n"a,b"\n"say ""hi"""\n"two\nlines"')
  })

  it('writes empty cells for null and undefined, keeps booleans and zero', () => {
    expect(toCsv(['a', 'b', 'c', 'd'], [[null, undefined, false, 0]])).toBe('a,b,c,d\n,,false,0')
  })
})

describe('timestampedName', () => {
  it('pads every part of the local date', () => {
    expect(timestampedName('heimdall-metrics', new Date(2026, 0, 2, 3, 4, 5)))
      .toBe('heimdall-metrics-20260102-030405')
  })
})
