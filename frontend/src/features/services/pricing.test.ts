import { describe, expect, it } from "vitest"

import { fromAbove, validateBands } from "./pricing"

describe("fromAbove", () => {
  const bands = [{ upperLimit: "12" }, { upperLimit: "18" }, { upperLimit: "24" }]

  it("a primeira faixa não tem 'acima de'", () => {
    expect(fromAbove(bands, 0)).toBeNull()
  })

  it("a faixa seguinte parte do limite da anterior", () => {
    expect(fromAbove(bands, 1)).toBe("12")
    expect(fromAbove(bands, 2)).toBe("18")
  })

  it("sem limite digitado na anterior não há 'acima de'", () => {
    expect(fromAbove([{ upperLimit: "" }, { upperLimit: "9" }], 1)).toBeNull()
  })
})

describe("validateBands", () => {
  it("limites crescentes não acusam ninguém", () => {
    expect(validateBands([{ upperLimit: "12" }, { upperLimit: "18,5" }])).toEqual([])
  })

  it("limite igual ao anterior acusa a posição da segunda faixa", () => {
    expect(validateBands([{ upperLimit: "12" }, { upperLimit: "12" }])).toEqual([1])
  })

  it("limite menor que o anterior acusa a posição dele", () => {
    expect(validateBands([{ upperLimit: "18" }, { upperLimit: "12" }])).toEqual([1])
  })

  it("compara sempre com a faixa de antes: o 7 vem depois do 5 e passa", () => {
    expect(
      validateBands([{ upperLimit: "10" }, { upperLimit: "5" }, { upperLimit: "7" }]),
    ).toEqual([1])
  })

  it("limite vazio ou inválido fica para o erro do campo", () => {
    expect(
      validateBands([{ upperLimit: "12" }, { upperLimit: "" }, { upperLimit: "x" }]),
    ).toEqual([])
  })
})
