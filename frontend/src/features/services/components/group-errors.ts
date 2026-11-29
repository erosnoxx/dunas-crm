import type { GroupErrors } from "./price-group"

type Node = { message?: string; [key: string]: unknown } | undefined

const message = (node: Node) =>
  typeof node?.message === "string" ? node.message : undefined

/**
 * Os erros do React Hook Form do campo `groups` (`errors.groups`) no formato do `PriceGroup`:
 * o erro do próprio grupo (sem faixa), o de cada campo da faixa e o do preço da faixa aberta.
 */
export function groupErrors(errors: unknown): (GroupErrors | undefined)[] | undefined {
  if (!Array.isArray(errors)) return undefined

  return errors.map((group: Node) => {
    if (!group) return undefined
    const bands = group.bands as Node | Node[]

    return {
      group: Array.isArray(bands) ? undefined : message(bands),
      bands: Array.isArray(bands)
        ? bands.map((band) =>
            band
              ? {
                  upperLimit: message(band.upperLimit as Node),
                  price: message(band.price as Node),
                }
              : undefined,
          )
        : undefined,
      openBandPrice: message(group.openBandPrice as Node),
    }
  })
}
