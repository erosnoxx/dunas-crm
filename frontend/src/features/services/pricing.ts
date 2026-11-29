/** O "acima de X" da faixa: o limite da anterior, como o usuário o digitou; nulo na primeira ou sem limite. */
export function fromAbove(bands: { upperLimit: string }[], index: number): string | null {
  if (index === 0) return null

  return bands[index - 1]?.upperLimit || null
}

const toNumber = (text: string) =>
  /^\d+(,\d+)?$/.test(text) ? Number(text.replace(",", ".")) : null

/**
 * As posições (de 0) cujo limite não é maior que o da faixa anterior. Limite vazio ou
 * inválido não entra: é erro do próprio campo. A comparação é sempre com a faixa de antes.
 */
export function validateBands(rows: { upperLimit: string }[]): number[] {
  const wrong: number[] = []

  rows.forEach((row, index) => {
    const current = toNumber(row.upperLimit)
    const previous = index === 0 ? null : toNumber(rows[index - 1].upperLimit)

    if (current !== null && previous !== null && current <= previous) wrong.push(index)
  })

  return wrong
}
