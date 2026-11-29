export type ParsedDecimal = { ok: true; value: string } | { ok: false; reason: string }

/**
 * O que a pessoa digita (vírgula decimal, até 9 inteiros) vira o texto com ponto que a API espera.
 * Ponto e milhar são recusados, nunca adivinhados (Review Focus 1 do plano).
 */
export function parseDecimal(input: string, maxDecimals: number): ParsedDecimal {
  if (input === "") return { ok: false, reason: "informe o valor" }
  if (!new RegExp(`^\\d{1,9}(,\\d{1,${maxDecimals}})?$`).test(input))
    return {
      ok: false,
      reason: `use só números e vírgula, com até 9 inteiros e ${maxDecimals} decimais`,
    }

  const value = input.replace(",", ".")

  if (Number(value) <= 0)
    return { ok: false, reason: "o valor precisa ser maior que zero" }

  return { ok: true, value }
}

/** O valor da API na tela: vírgula decimal, sem milhar e sem zeros à direita. */
export function formatDecimal(value: string | number): string {
  const text = String(value)
  const trimmed = text.includes(".") ? text.replace(/0+$/, "").replace(/\.$/, "") : text

  return trimmed.replace(".", ",")
}

/** O preço da API no campo: vírgula decimal e sempre duas casas ("280,00"), como nos mockups. */
export const formatPrice = (value: string | number) =>
  Number(value).toFixed(2).replace(".", ",")
