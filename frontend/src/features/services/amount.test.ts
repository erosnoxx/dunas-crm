import { describe, expect, it } from "vitest"

import { formatDecimal, formatPrice, parseDecimal } from "./amount"

describe("parseDecimal", () => {
  it.each([
    ["350,5", 2, "350.5"],
    ["150", 2, "150"],
    ["0,01", 2, "0.01"],
    ["12000", 3, "12000"],
    ["0,125", 3, "0.125"],
    ["999999999,999", 3, "999999999.999"],
  ])("aceita %s com %i casas e devolve %s com ponto", (input, maxDecimals, value) => {
    expect(parseDecimal(input, maxDecimals)).toEqual({ ok: true, value })
  })

  it.each([
    ["12.000", 3],
    ["12,0000", 3],
    ["1,234", 2],
    ["1,", 2],
    [",5", 2],
    ["-1", 2],
    ["1e3", 2],
    ["1 000", 2],
    ["1000000000", 3],
  ])("recusa %j (%i casas) pedindo só números e vírgula", (input, maxDecimals) => {
    const result = parseDecimal(input, maxDecimals)

    expect(result.ok).toBe(false)
    expect(!result.ok && result.reason).toMatch(/só números e vírgula/)
  })

  it("recusa vazio e zero com razões próprias", () => {
    expect(parseDecimal("", 2)).toEqual({ ok: false, reason: "informe o valor" })
    expect(parseDecimal("0", 2)).toEqual({
      ok: false,
      reason: "o valor precisa ser maior que zero",
    })
    expect(parseDecimal("0,000", 3)).toEqual({
      ok: false,
      reason: "o valor precisa ser maior que zero",
    })
  })
})

describe("formatDecimal", () => {
  it.each([
    ["350.50", "350,5"],
    ["12000.000", "12000"],
    [150, "150"],
    ["0.125", "0,125"],
  ])("mostra %s como %s", (value, text) => {
    expect(formatDecimal(value)).toBe(text)
  })
})

describe("formatPrice", () => {
  it.each([
    ["280", "280,00"],
    ["350.5", "350,50"],
    [150, "150,00"],
  ])("mostra %s como %s", (value, text) => {
    expect(formatPrice(value)).toBe(text)
  })
})
